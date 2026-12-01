package es.pedrazamiguez.splittrip.domain.usecase.expense.impl

import es.pedrazamiguez.splittrip.domain.enums.GroupStatus
import es.pedrazamiguez.splittrip.domain.enums.RecurrenceFrequency
import es.pedrazamiguez.splittrip.domain.exception.GroupArchivedException
import es.pedrazamiguez.splittrip.domain.model.Expense
import es.pedrazamiguez.splittrip.domain.model.Group
import es.pedrazamiguez.splittrip.domain.repository.ExpenseRepository
import es.pedrazamiguez.splittrip.domain.repository.GroupRepository
import es.pedrazamiguez.splittrip.domain.service.GroupMembershipService
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import io.mockk.slot
import java.time.LocalDateTime
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test

class StopExpenseRecurrenceUseCaseImplTest {

    private lateinit var groupRepository: GroupRepository
    private lateinit var expenseRepository: ExpenseRepository
    private lateinit var groupMembershipService: GroupMembershipService
    private lateinit var useCase: StopExpenseRecurrenceUseCaseImpl

    private val fixedNow = LocalDateTime.of(2026, 11, 20, 14, 0)

    @BeforeEach
    fun setUp() {
        groupRepository = mockk()
        expenseRepository = mockk()
        groupMembershipService = mockk()

        coEvery { groupMembershipService.requireMembership(any()) } returns Unit
        coEvery { expenseRepository.addExpense(any(), any()) } returns Unit

        useCase = StopExpenseRecurrenceUseCaseImpl(
            groupRepository = groupRepository,
            expenseRepository = expenseRepository,
            groupMembershipService = groupMembershipService,
            nowProvider = { fixedNow }
        )
    }

    @Test
    fun `sets recurrenceFrequency to NONE on active recurring expense`() = runTest {
        val expense = Expense(
            id = "e1",
            groupId = "g1",
            recurrenceFrequency = RecurrenceFrequency.MONTHLY
        )
        coEvery { groupRepository.getGroupById("g1") } returns Group(id = "g1", status = GroupStatus.ACTIVE)
        coEvery { expenseRepository.getExpenseById("e1") } returns expense

        val savedSlot = slot<Expense>()
        coEvery { expenseRepository.addExpense("g1", capture(savedSlot)) } returns Unit

        val result = useCase("g1", "e1")

        assertTrue(result.isSuccess)
        assertEquals(RecurrenceFrequency.NONE, savedSlot.captured.recurrenceFrequency)
        assertEquals(fixedNow, savedSlot.captured.lastUpdatedAt)
    }

    @Test
    fun `stops recurrence on parent template when invoked with a materialized child occurrence ID`() = runTest {
        val child = Expense(
            id = "child-1",
            groupId = "g1",
            recurrenceFrequency = RecurrenceFrequency.NONE,
            recurringSourceExpenseId = "tmpl-1"
        )
        val template = Expense(
            id = "tmpl-1",
            groupId = "g1",
            recurrenceFrequency = RecurrenceFrequency.WEEKLY
        )
        coEvery { groupRepository.getGroupById("g1") } returns Group(id = "g1", status = GroupStatus.ACTIVE)
        coEvery { expenseRepository.getExpenseById("child-1") } returns child
        coEvery { expenseRepository.getExpenseById("tmpl-1") } returns template

        val savedSlot = slot<Expense>()
        coEvery { expenseRepository.addExpense("g1", capture(savedSlot)) } returns Unit

        val result = useCase("g1", "child-1")

        assertTrue(result.isSuccess)
        coVerify(exactly = 1) { expenseRepository.addExpense("g1", any()) }
        assertEquals("tmpl-1", savedSlot.captured.id)
        assertEquals(RecurrenceFrequency.NONE, savedSlot.captured.recurrenceFrequency)
        assertEquals(fixedNow, savedSlot.captured.lastUpdatedAt)
    }

    @Test
    fun `fails with GroupArchivedException when group is archived`() = runTest {
        coEvery { groupRepository.getGroupById("g1") } returns Group(id = "g1", status = GroupStatus.ARCHIVED)

        val result = useCase("g1", "e1")

        assertTrue(result.isFailure)
        assertTrue(result.exceptionOrNull() is GroupArchivedException)
    }

    @Test
    fun `fails when groupId or expenseId is blank or expense does not exist`() = runTest {
        assertTrue(useCase("", "e1").isFailure)
        assertTrue(useCase("g1", "").isFailure)

        coEvery { groupRepository.getGroupById("g1") } returns Group(id = "g1", status = GroupStatus.ACTIVE)
        coEvery { expenseRepository.getExpenseById("missing") } returns null
        assertTrue(useCase("g1", "missing").isFailure)
    }
}
