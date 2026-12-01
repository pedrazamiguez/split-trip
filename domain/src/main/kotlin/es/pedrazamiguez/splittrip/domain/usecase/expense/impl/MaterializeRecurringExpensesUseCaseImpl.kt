package es.pedrazamiguez.splittrip.domain.usecase.expense.impl

import es.pedrazamiguez.splittrip.domain.enums.GroupStatus
import es.pedrazamiguez.splittrip.domain.enums.PayerType
import es.pedrazamiguez.splittrip.domain.enums.PaymentMethod
import es.pedrazamiguez.splittrip.domain.enums.PaymentStatus
import es.pedrazamiguez.splittrip.domain.enums.RecurrenceFrequency
import es.pedrazamiguez.splittrip.domain.enums.SyncStatus
import es.pedrazamiguez.splittrip.domain.model.Contribution
import es.pedrazamiguez.splittrip.domain.model.Expense
import es.pedrazamiguez.splittrip.domain.repository.ContributionRepository
import es.pedrazamiguez.splittrip.domain.repository.ExpenseRepository
import es.pedrazamiguez.splittrip.domain.repository.GroupRepository
import es.pedrazamiguez.splittrip.domain.service.AddOnCalculationService
import es.pedrazamiguez.splittrip.domain.service.AuthenticationService
import es.pedrazamiguez.splittrip.domain.service.GroupMembershipService
import es.pedrazamiguez.splittrip.domain.usecase.expense.MaterializeRecurringExpensesUseCase
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.temporal.ChronoUnit
import java.util.UUID
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.flow.first

@Suppress("LongParameterList")
class MaterializeRecurringExpensesUseCaseImpl(
    private val groupRepository: GroupRepository,
    private val expenseRepository: ExpenseRepository,
    private val contributionRepository: ContributionRepository,
    private val groupMembershipService: GroupMembershipService,
    private val addOnCalculationService: AddOnCalculationService,
    private val authenticationService: AuthenticationService,
    private val nowProvider: () -> LocalDateTime = { LocalDateTime.now() }
) : MaterializeRecurringExpensesUseCase {

    override suspend operator fun invoke(
        groupId: String,
        today: LocalDate
    ): Result<Int> = runCatching {
        if (groupId.isBlank()) return@runCatching 0

        val group = groupRepository.getGroupByIdLocal(groupId)
            ?: groupRepository.getGroupById(groupId)
        if (group == null || group.status == GroupStatus.ARCHIVED) {
            return@runCatching 0
        }

        groupMembershipService.requireMembership(groupId)
        val expenses = expenseRepository.getGroupExpensesFlow(groupId).first()
        val activeTemplates = expenses.filter { expense ->
            expense.recurrenceFrequency.isRecurring &&
                expense.paymentStatus != PaymentStatus.CANCELLED &&
                expense.paymentMethod != PaymentMethod.CASH
        }

        var materializedCount = 0
        for (template in activeTemplates) {
            materializedCount += materializeTemplate(
                groupId = groupId,
                template = template,
                existingExpenses = expenses,
                today = today
            )
        }
        materializedCount
    }.onFailure { throwable ->
        if (throwable is CancellationException) throw throwable
    }

    private suspend fun materializeTemplate(
        groupId: String,
        template: Expense,
        existingExpenses: List<Expense>,
        today: LocalDate
    ): Int {
        val anchorDateTime = resolveAnchorDateTime(template) ?: return 0
        val anchorDate = anchorDateTime.toLocalDate()
        val anchorTime = anchorDateTime.toLocalTime()
        if (anchorDate.isAfter(today)) return 0

        val lastMaterializedDate = template.lastMaterializedAt
            ?.toLocalDate()
            ?.takeIf { !it.isBefore(anchorDate) }
            ?: anchorDate

        val dueDates = computeDueDates(
            frequency = template.recurrenceFrequency,
            anchorDate = anchorDate,
            lastMaterializedDate = lastMaterializedDate,
            today = today
        )
        if (dueDates.isEmpty()) return 0

        val templateContribution = if (template.payerType == PayerType.USER) {
            contributionRepository.findByLinkedExpenseId(groupId, template.id)
        } else {
            null
        }

        var materializedCount = 0
        var latestProcessedDate: LocalDate? = null

        for (candidateDate in dueDates) {
            val wasCreated = persistOccurrence(
                groupId = groupId,
                template = template,
                existingExpenses = existingExpenses,
                candidateDate = candidateDate,
                anchorTime = anchorTime,
                templateContribution = templateContribution
            )
            if (wasCreated) {
                materializedCount++
            }
            latestProcessedDate = candidateDate
        }

        if (latestProcessedDate != null) {
            expenseRepository.addExpense(
                groupId,
                template.copy(
                    lastMaterializedAt = LocalDateTime.of(latestProcessedDate, anchorTime),
                    lastUpdatedAt = nowProvider()
                )
            )
        }

        return materializedCount
    }

    @Suppress("LongParameterList")
    private suspend fun persistOccurrence(
        groupId: String,
        template: Expense,
        existingExpenses: List<Expense>,
        candidateDate: LocalDate,
        anchorTime: LocalTime,
        templateContribution: Contribution?
    ): Boolean {
        val occurrenceId = deterministicUuid("recurring_expense:${template.id}:$candidateDate")
        val alreadyExists = existingExpenses.any { existing ->
            existing.id == occurrenceId ||
                (
                    existing.recurringSourceExpenseId == template.id &&
                        existing.effectiveDate?.toLocalDate() == candidateDate
                    )
        }
        if (alreadyExists) return false

        val materializedExpense = buildMaterializedExpense(
            groupId = groupId,
            template = template,
            occurrenceId = occurrenceId,
            candidateDate = candidateDate,
            anchorTime = anchorTime
        )
        expenseRepository.addExpense(groupId, materializedExpense)

        if (materializedExpense.payerType == PayerType.USER) {
            val pairedContribution = buildPairedContribution(
                groupId = groupId,
                templateId = template.id,
                candidateDate = candidateDate,
                anchorTime = anchorTime,
                materializedExpense = materializedExpense,
                templateContribution = templateContribution
            )
            contributionRepository.addContribution(groupId, pairedContribution)
        }

        return true
    }

    private fun resolveAnchorDateTime(template: Expense): LocalDateTime? =
        (if (template.paymentStatus == PaymentStatus.SCHEDULED) template.dueDate else null)
            ?: template.operationDate
            ?: template.createdAt

    private fun computeDueDates(
        frequency: RecurrenceFrequency,
        anchorDate: LocalDate,
        lastMaterializedDate: LocalDate,
        today: LocalDate
    ): List<LocalDate> {
        if (frequency == RecurrenceFrequency.NONE) return emptyList()

        val initialStep = when (frequency) {
            RecurrenceFrequency.WEEKLY -> ChronoUnit.WEEKS.between(anchorDate, lastMaterializedDate)
            RecurrenceFrequency.MONTHLY -> ChronoUnit.MONTHS.between(anchorDate, lastMaterializedDate)
            RecurrenceFrequency.NONE -> 0L
        }.coerceAtLeast(1L)

        val dueDates = mutableListOf<LocalDate>()
        var step = initialStep
        while (dueDates.size < MAX_OCCURRENCES_PER_PASS) {
            val candidateDate = when (frequency) {
                RecurrenceFrequency.WEEKLY -> anchorDate.plusWeeks(step)
                RecurrenceFrequency.MONTHLY -> anchorDate.plusMonths(step)
                RecurrenceFrequency.NONE -> return dueDates
            }
            if (candidateDate.isAfter(today)) break
            if (candidateDate.isAfter(lastMaterializedDate)) {
                dueDates.add(candidateDate)
            }
            step++
        }
        return dueDates
    }

    private fun buildMaterializedExpense(
        groupId: String,
        template: Expense,
        occurrenceId: String,
        candidateDate: LocalDate,
        anchorTime: LocalTime
    ): Expense {
        val now = nowProvider()
        return template.copy(
            id = occurrenceId,
            groupId = groupId,
            operationDate = LocalDateTime.of(candidateDate, anchorTime),
            createdAt = now,
            lastUpdatedAt = now,
            createdBy = template.createdBy.ifBlank { authenticationService.currentUserId().orEmpty() },
            paymentStatus = PaymentStatus.FINISHED,
            dueDate = null,
            refundedAt = null,
            receiptAttachment = null,
            cashTranches = emptyList(),
            recurrenceFrequency = RecurrenceFrequency.NONE,
            recurringSourceExpenseId = template.id,
            lastMaterializedAt = null,
            syncStatus = SyncStatus.PENDING_SYNC
        )
    }

    @Suppress("LongParameterList")
    private fun buildPairedContribution(
        groupId: String,
        templateId: String,
        candidateDate: LocalDate,
        anchorTime: LocalTime,
        materializedExpense: Expense,
        templateContribution: Contribution?
    ): Contribution {
        val resolvedScope: PayerType
        val resolvedSubunitId: String?
        when {
            templateContribution?.contributionScope == PayerType.SUBUNIT &&
                !templateContribution.subunitId.isNullOrBlank() -> {
                resolvedScope = PayerType.SUBUNIT
                resolvedSubunitId = templateContribution.subunitId
            }
            templateContribution?.contributionScope == PayerType.GROUP -> {
                resolvedScope = PayerType.GROUP
                resolvedSubunitId = null
            }
            else -> {
                resolvedScope = PayerType.USER
                resolvedSubunitId = null
            }
        }
        val now = nowProvider()
        return Contribution(
            id = deterministicUuid("recurring_contribution:$templateId:$candidateDate"),
            groupId = groupId,
            userId = materializedExpense.payerId ?: materializedExpense.createdBy,
            createdBy = authenticationService.currentUserId() ?: materializedExpense.createdBy,
            contributionScope = resolvedScope,
            subunitId = resolvedSubunitId,
            amount = addOnCalculationService.calculateEffectiveGroupAmount(
                materializedExpense.groupAmount,
                materializedExpense.addOns
            ),
            currency = materializedExpense.groupCurrency,
            linkedExpenseId = materializedExpense.id,
            contributionDate = LocalDateTime.of(candidateDate, anchorTime),
            createdAt = now,
            lastUpdatedAt = now,
            syncStatus = SyncStatus.PENDING_SYNC
        )
    }

    private fun deterministicUuid(seed: String): String =
        UUID.nameUUIDFromBytes(seed.toByteArray(Charsets.UTF_8)).toString()

    private companion object {
        private const val MAX_OCCURRENCES_PER_PASS = 52
    }
}
