package es.pedrazamiguez.splittrip.domain.usecase.expense.impl

import es.pedrazamiguez.splittrip.domain.enums.GroupStatus
import es.pedrazamiguez.splittrip.domain.enums.RecurrenceFrequency
import es.pedrazamiguez.splittrip.domain.exception.GroupArchivedException
import es.pedrazamiguez.splittrip.domain.repository.ExpenseRepository
import es.pedrazamiguez.splittrip.domain.repository.GroupRepository
import es.pedrazamiguez.splittrip.domain.service.GroupMembershipService
import es.pedrazamiguez.splittrip.domain.usecase.expense.StopExpenseRecurrenceUseCase
import java.time.LocalDateTime
import kotlin.coroutines.cancellation.CancellationException

class StopExpenseRecurrenceUseCaseImpl(
    private val groupRepository: GroupRepository,
    private val expenseRepository: ExpenseRepository,
    private val groupMembershipService: GroupMembershipService,
    private val nowProvider: () -> LocalDateTime = { LocalDateTime.now() }
) : StopExpenseRecurrenceUseCase {

    override suspend operator fun invoke(groupId: String, expenseId: String): Result<Unit> = runCatching {
        require(groupId.isNotBlank()) { "Group ID must not be blank" }
        require(expenseId.isNotBlank()) { "Expense ID must not be blank" }

        val group = groupRepository.getGroupById(groupId)
            ?: throw IllegalArgumentException("Group not found with id: $groupId")
        if (group.status == GroupStatus.ARCHIVED) {
            throw GroupArchivedException(groupId)
        }

        groupMembershipService.requireMembership(groupId)

        val expense = expenseRepository.getExpenseById(expenseId)
            ?: throw IllegalArgumentException("Expense not found with id: $expenseId")

        if (expense.recurrenceFrequency.isRecurring) {
            expenseRepository.addExpense(
                groupId,
                expense.copy(
                    recurrenceFrequency = RecurrenceFrequency.NONE,
                    lastUpdatedAt = nowProvider()
                )
            )
        }

        val sourceId = expense.recurringSourceExpenseId
        if (!sourceId.isNullOrBlank()) {
            val sourceExpense = expenseRepository.getExpenseById(sourceId)
            if (sourceExpense != null && sourceExpense.recurrenceFrequency.isRecurring) {
                expenseRepository.addExpense(
                    groupId,
                    sourceExpense.copy(
                        recurrenceFrequency = RecurrenceFrequency.NONE,
                        lastUpdatedAt = nowProvider()
                    )
                )
            }
        }
    }.onFailure { throwable ->
        if (throwable is CancellationException) throw throwable
    }
}
