package es.pedrazamiguez.splittrip.domain.usecase.expense.impl

import es.pedrazamiguez.splittrip.domain.enums.GroupStatus
import es.pedrazamiguez.splittrip.domain.enums.PayerType
import es.pedrazamiguez.splittrip.domain.enums.PaymentMethod
import es.pedrazamiguez.splittrip.domain.enums.PaymentStatus
import es.pedrazamiguez.splittrip.domain.enums.RecurrenceFrequency
import es.pedrazamiguez.splittrip.domain.model.Contribution
import es.pedrazamiguez.splittrip.domain.model.Expense
import es.pedrazamiguez.splittrip.domain.model.Group
import es.pedrazamiguez.splittrip.domain.repository.ContributionRepository
import es.pedrazamiguez.splittrip.domain.repository.ExpenseRepository
import es.pedrazamiguez.splittrip.domain.repository.GroupRepository
import es.pedrazamiguez.splittrip.domain.service.AuthenticationService
import es.pedrazamiguez.splittrip.domain.service.GroupMembershipService
import es.pedrazamiguez.splittrip.domain.service.addon.AddOnResolverFactory
import es.pedrazamiguez.splittrip.domain.service.impl.AddOnCalculationServiceImpl
import es.pedrazamiguez.splittrip.domain.usecase.expense.MaterializeRecurringExpensesUseCase
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
import java.time.LocalDate
import java.time.LocalDateTime
import java.util.UUID
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test

class MaterializeRecurringExpensesUseCaseImplTest {

    private lateinit var groupRepository: GroupRepository
    private lateinit var expenseRepository: ExpenseRepository
    private lateinit var contributionRepository: ContributionRepository
    private lateinit var groupMembershipService: GroupMembershipService
    private lateinit var authenticationService: AuthenticationService
    private lateinit var useCase: MaterializeRecurringExpensesUseCase

    private val fixedNow = LocalDateTime.of(2026, 11, 20, 10, 0)

    @BeforeEach
    fun setUp() {
        groupRepository = mockk()
        expenseRepository = mockk()
        contributionRepository = mockk()
        groupMembershipService = mockk()
        authenticationService = mockk()

        coEvery { groupMembershipService.requireMembership(any()) } returns Unit
        every { authenticationService.currentUserId() } returns "u1"
        coEvery { expenseRepository.addExpense(any(), any()) } returns Unit
        coEvery { contributionRepository.addContribution(any(), any()) } returns Unit
        coEvery { contributionRepository.findByLinkedExpenseId(any(), any()) } returns null

        useCase = MaterializeRecurringExpensesUseCaseImpl(
            groupRepository = groupRepository,
            expenseRepository = expenseRepository,
            contributionRepository = contributionRepository,
            groupMembershipService = groupMembershipService,
            addOnCalculationService = AddOnCalculationServiceImpl(AddOnResolverFactory()),
            authenticationService = authenticationService,
            nowProvider = { fixedNow }
        )
    }

    @Test
    fun `returns 0 when groupId is blank or group is missing or archived`() = runTest {
        assertEquals(0, useCase("").getOrThrow())

        coEvery { groupRepository.getGroupByIdLocal("missing") } returns null
        coEvery { groupRepository.getGroupById("missing") } returns null
        assertEquals(0, useCase("missing").getOrThrow())

        coEvery { groupRepository.getGroupByIdLocal("archived") } returns Group(
            id = "archived",
            status = GroupStatus.ARCHIVED
        )
        assertEquals(0, useCase("archived").getOrThrow())
    }

    @Test
    fun `materializes due WEEKLY occurrences up to today with deterministic UUIDs`() =
        runTest {
            val anchor = LocalDateTime.of(2026, 11, 1, 9, 30)
            val today = LocalDate.of(2026, 11, 20)
            val template = Expense(
                id = "tmpl-1",
                groupId = "g1",
                title = "Weekly cleaning",
                groupAmount = 2500L,
                groupCurrency = "EUR",
                payerType = PayerType.GROUP,
                paymentMethod = PaymentMethod.OTHER,
                paymentStatus = PaymentStatus.FINISHED,
                operationDate = anchor,
                createdBy = "u1",
                recurrenceFrequency = RecurrenceFrequency.WEEKLY
            )
            coEvery { groupRepository.getGroupByIdLocal("g1") } returns Group(id = "g1", status = GroupStatus.ACTIVE)
            every { expenseRepository.getGroupExpensesFlow("g1") } returns flowOf(listOf(template))

            val savedExpenses = mutableListOf<Expense>()
            coEvery { expenseRepository.addExpense("g1", capture(savedExpenses)) } returns Unit

            val count = useCase("g1", today).getOrThrow()

            assertEquals(2, count)
            assertEquals(3, savedExpenses.size)

            val firstOccurrence = savedExpenses[0]
            val secondOccurrence = savedExpenses[1]
            val updatedTemplate = savedExpenses[2]

            assertEquals(
                UUID.nameUUIDFromBytes("recurring_expense:tmpl-1:2026-11-08".toByteArray(Charsets.UTF_8)).toString(),
                firstOccurrence.id
            )
            assertEquals(LocalDateTime.of(2026, 11, 8, 9, 30), firstOccurrence.operationDate)
            assertEquals(RecurrenceFrequency.NONE, firstOccurrence.recurrenceFrequency)
            assertEquals("tmpl-1", firstOccurrence.recurringSourceExpenseId)

            assertEquals(
                UUID.nameUUIDFromBytes("recurring_expense:tmpl-1:2026-11-15".toByteArray(Charsets.UTF_8)).toString(),
                secondOccurrence.id
            )
            assertEquals(LocalDateTime.of(2026, 11, 15, 9, 30), secondOccurrence.operationDate)

            assertEquals("tmpl-1", updatedTemplate.id)
            assertEquals(LocalDateTime.of(2026, 11, 15, 9, 30), updatedTemplate.lastMaterializedAt)
        }

    @Test
    fun `materializes due MONTHLY occurrences with month-end clamping and skips future dates`() = runTest {
        val anchor = LocalDateTime.of(2026, 1, 31, 18, 0)
        val today = LocalDate.of(2026, 4, 15)
        val template = Expense(
            id = "tmpl-rent",
            groupId = "g1",
            title = "Rent",
            groupAmount = 100000L,
            payerType = PayerType.GROUP,
            operationDate = anchor,
            recurrenceFrequency = RecurrenceFrequency.MONTHLY
        )
        coEvery { groupRepository.getGroupByIdLocal("g1") } returns Group(id = "g1", status = GroupStatus.ACTIVE)
        every { expenseRepository.getGroupExpensesFlow("g1") } returns flowOf(listOf(template))

        val savedExpenses = mutableListOf<Expense>()
        coEvery { expenseRepository.addExpense("g1", capture(savedExpenses)) } returns Unit

        val count = useCase("g1", today).getOrThrow()

        assertEquals(2, count)
        assertEquals(LocalDateTime.of(2026, 2, 28, 18, 0), savedExpenses[0].operationDate)
        assertEquals(LocalDateTime.of(2026, 3, 31, 18, 0), savedExpenses[1].operationDate)
        assertEquals(LocalDateTime.of(2026, 3, 31, 18, 0), savedExpenses[2].lastMaterializedAt)
    }

    @Test
    fun `continues materializing weekly occurrences beyond week 52 after multi-year history`() = runTest {
        val anchor = LocalDateTime.of(2025, 1, 1, 8, 0)
        val lastMaterialized = LocalDateTime.of(2026, 11, 4, 8, 0)
        val today = LocalDate.of(2026, 11, 20)
        val template = Expense(
            id = "tmpl-long",
            groupId = "g1",
            groupAmount = 500L,
            operationDate = anchor,
            lastMaterializedAt = lastMaterialized,
            recurrenceFrequency = RecurrenceFrequency.WEEKLY
        )
        coEvery { groupRepository.getGroupByIdLocal("g1") } returns Group(id = "g1", status = GroupStatus.ACTIVE)
        every { expenseRepository.getGroupExpensesFlow("g1") } returns flowOf(listOf(template))

        val savedExpenses = mutableListOf<Expense>()
        coEvery { expenseRepository.addExpense("g1", capture(savedExpenses)) } returns Unit

        val count = useCase("g1", today).getOrThrow()

        assertEquals(2, count)
        assertEquals(LocalDateTime.of(2026, 11, 11, 8, 0), savedExpenses[0].operationDate)
        assertEquals(LocalDateTime.of(2026, 11, 18, 8, 0), savedExpenses[1].operationDate)
    }

    @Test
    fun `is idempotent when occurrences for due dates already exist or lastMaterializedAt is up to date`() = runTest {
        val anchor = LocalDateTime.of(2026, 11, 1, 9, 0)
        val today = LocalDate.of(2026, 11, 10)
        val existingOccurrenceId =
            UUID.nameUUIDFromBytes("recurring_expense:tmpl-1:2026-11-08".toByteArray(Charsets.UTF_8)).toString()
        val template = Expense(
            id = "tmpl-1",
            groupId = "g1",
            groupAmount = 1000L,
            operationDate = anchor,
            recurrenceFrequency = RecurrenceFrequency.WEEKLY
        )
        val existingOccurrence = Expense(
            id = existingOccurrenceId,
            groupId = "g1",
            groupAmount = 1000L,
            operationDate = LocalDateTime.of(2026, 11, 8, 9, 0),
            recurringSourceExpenseId = "tmpl-1"
        )
        coEvery { groupRepository.getGroupByIdLocal("g1") } returns Group(id = "g1", status = GroupStatus.ACTIVE)
        every { expenseRepository.getGroupExpensesFlow("g1") } returns flowOf(listOf(template, existingOccurrence))

        val savedSlot = slot<Expense>()
        coEvery { expenseRepository.addExpense("g1", capture(savedSlot)) } returns Unit

        val count = useCase("g1", today).getOrThrow()

        assertEquals(0, count)
        coVerify(exactly = 1) { expenseRepository.addExpense("g1", any()) }
        assertEquals("tmpl-1", savedSlot.captured.id)
        assertEquals(LocalDateTime.of(2026, 11, 8, 9, 0), savedSlot.captured.lastMaterializedAt)

        val upToDateTemplate = template.copy(lastMaterializedAt = LocalDateTime.of(2026, 11, 8, 9, 0))
        every { expenseRepository.getGroupExpensesFlow("g1") } returns flowOf(listOf(upToDateTemplate))
        assertEquals(0, useCase("g1", today).getOrThrow())
    }

    @Test
    fun `creates deterministic paired contribution for USER recurring templates`() =
        runTest {
            val anchor = LocalDateTime.of(2026, 11, 1, 12, 0)
            val today = LocalDate.of(2026, 11, 8)
            val template = Expense(
                id = "tmpl-user",
                groupId = "g1",
                groupAmount = 3000L,
                groupCurrency = "EUR",
                payerType = PayerType.USER,
                payerId = "u2",
                createdBy = "u1",
                operationDate = anchor,
                recurrenceFrequency = RecurrenceFrequency.WEEKLY
            )
            coEvery { groupRepository.getGroupByIdLocal("g1") } returns Group(id = "g1", status = GroupStatus.ACTIVE)
            every { expenseRepository.getGroupExpensesFlow("g1") } returns flowOf(listOf(template))
            coEvery { contributionRepository.findByLinkedExpenseId("g1", "tmpl-user") } returns Contribution(
                id = "c-tmpl",
                groupId = "g1",
                userId = "u2",
                contributionScope = PayerType.SUBUNIT,
                subunitId = "sub-1",
                amount = 3000L
            )
            val capturedContribution = slot<Contribution>()
            coEvery { contributionRepository.addContribution("g1", capture(capturedContribution)) } returns Unit

            val count = useCase("g1", today).getOrThrow()

            assertEquals(1, count)
            val expectedOccurrenceId =
                UUID.nameUUIDFromBytes("recurring_expense:tmpl-user:2026-11-08".toByteArray(Charsets.UTF_8)).toString()
            val expectedContributionId =
                UUID.nameUUIDFromBytes("recurring_contribution:tmpl-user:2026-11-08".toByteArray(Charsets.UTF_8))
                    .toString()

            assertEquals(expectedContributionId, capturedContribution.captured.id)
            assertEquals("u2", capturedContribution.captured.userId)
            assertEquals(PayerType.SUBUNIT, capturedContribution.captured.contributionScope)
            assertEquals("sub-1", capturedContribution.captured.subunitId)
            assertEquals(3000L, capturedContribution.captured.amount)
            assertEquals(expectedOccurrenceId, capturedContribution.captured.linkedExpenseId)
            assertEquals(LocalDateTime.of(2026, 11, 8, 12, 0), capturedContribution.captured.contributionDate)
        }

    @Test
    fun `skips cancelled cash and future-anchored scheduled templates`() = runTest {
        val today = LocalDate.of(2026, 11, 20)
        val expenses = listOf(
            Expense(
                id = "cancelled",
                groupId = "g1",
                groupAmount = 1000L,
                paymentStatus = PaymentStatus.CANCELLED,
                operationDate = LocalDateTime.of(2026, 11, 1, 10, 0),
                recurrenceFrequency = RecurrenceFrequency.WEEKLY
            ),
            Expense(
                id = "cash",
                groupId = "g1",
                groupAmount = 1000L,
                paymentMethod = PaymentMethod.CASH,
                operationDate = LocalDateTime.of(2026, 11, 1, 10, 0),
                recurrenceFrequency = RecurrenceFrequency.WEEKLY
            ),
            Expense(
                id = "future-scheduled",
                groupId = "g1",
                groupAmount = 1000L,
                paymentStatus = PaymentStatus.SCHEDULED,
                dueDate = LocalDateTime.of(2026, 11, 25, 10, 0),
                operationDate = LocalDateTime.of(2026, 11, 1, 10, 0),
                recurrenceFrequency = RecurrenceFrequency.WEEKLY
            )
        )
        coEvery { groupRepository.getGroupByIdLocal("g1") } returns Group(id = "g1", status = GroupStatus.ACTIVE)
        every { expenseRepository.getGroupExpensesFlow("g1") } returns flowOf(expenses)

        val count = useCase("g1", today).getOrThrow()

        assertEquals(0, count)
        coVerify(exactly = 0) { expenseRepository.addExpense(any(), any()) }
        assertTrue(expenses.all { it.lastMaterializedAt == null })
        assertNull(expenses.first().recurringSourceExpenseId)
    }

    @Test
    fun `materializes recurring template paid by DIRECT_DEBIT`() = runTest {
        val anchor = LocalDateTime.of(2026, 10, 15, 9, 0)
        val today = LocalDate.of(2026, 11, 20)
        val template = Expense(
            id = "tmpl-dd",
            groupId = "g1",
            title = "Electricity bill",
            groupAmount = 6500L,
            groupCurrency = "EUR",
            payerType = PayerType.GROUP,
            paymentMethod = PaymentMethod.DIRECT_DEBIT,
            paymentStatus = PaymentStatus.FINISHED,
            operationDate = anchor,
            recurrenceFrequency = RecurrenceFrequency.MONTHLY
        )
        coEvery { groupRepository.getGroupByIdLocal("g1") } returns Group(id = "g1", status = GroupStatus.ACTIVE)
        every { expenseRepository.getGroupExpensesFlow("g1") } returns flowOf(listOf(template))

        val savedExpenses = mutableListOf<Expense>()
        coEvery { expenseRepository.addExpense("g1", capture(savedExpenses)) } returns Unit

        val count = useCase("g1", today).getOrThrow()

        assertEquals(1, count)
        val expectedOccurrenceId =
            UUID.nameUUIDFromBytes("recurring_expense:tmpl-dd:2026-11-15".toByteArray(Charsets.UTF_8)).toString()
        val materializedOccurrence = savedExpenses.firstOrNull { it.id == expectedOccurrenceId }
        assertEquals(PaymentMethod.DIRECT_DEBIT, materializedOccurrence?.paymentMethod)
    }
}
