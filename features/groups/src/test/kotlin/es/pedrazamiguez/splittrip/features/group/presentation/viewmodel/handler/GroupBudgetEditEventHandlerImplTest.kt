package es.pedrazamiguez.splittrip.features.group.presentation.viewmodel.handler

import es.pedrazamiguez.splittrip.core.common.presentation.UiText
import es.pedrazamiguez.splittrip.domain.enums.BudgetCycle
import es.pedrazamiguez.splittrip.domain.enums.GroupStatus
import es.pedrazamiguez.splittrip.domain.model.Group
import es.pedrazamiguez.splittrip.domain.usecase.group.GetGroupByIdUseCase
import es.pedrazamiguez.splittrip.domain.usecase.group.UpdateGroupUseCase
import es.pedrazamiguez.splittrip.features.group.R
import es.pedrazamiguez.splittrip.features.group.presentation.mapper.GroupUiMapper
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
import java.math.BigDecimal
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test

@OptIn(ExperimentalCoroutinesApi::class)
class GroupBudgetEditEventHandlerImplTest {

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var getGroupByIdUseCase: GetGroupByIdUseCase
    private lateinit var updateGroupUseCase: UpdateGroupUseCase
    private lateinit var groupUiMapper: GroupUiMapper
    private lateinit var handler: GroupBudgetEditEventHandlerImpl
    private val successMessages = mutableListOf<UiText>()
    private val errorMessages = mutableListOf<UiText>()

    private val activeGroup = Group(
        id = "group-1",
        name = "Shared Flat",
        currency = "EUR",
        status = GroupStatus.ACTIVE,
        budgetAmount = BigDecimal("1200.00"),
        budgetCycle = BudgetCycle.MONTHLY
    )

    @BeforeEach
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        getGroupByIdUseCase = mockk()
        updateGroupUseCase = mockk()
        groupUiMapper = mockk()
        every { groupUiMapper.formatBudgetAmountForInput(any()) } answers {
            val amount = firstArg<BigDecimal?>()
            if (amount == null || amount <= BigDecimal.ZERO) "" else amount.stripTrailingZeros().toPlainString()
        }
        every { groupUiMapper.resolveCurrencySymbol("EUR") } returns "€"
        handler = GroupBudgetEditEventHandlerImpl(
            getGroupByIdUseCase = getGroupByIdUseCase,
            updateGroupUseCase = updateGroupUseCase,
            groupUiMapper = groupUiMapper
        )
        successMessages.clear()
        errorMessages.clear()
    }

    @AfterEach
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun bindTo(scope: TestScope) {
        handler.bind(
            scope = scope,
            onSaveSuccess = { successMessages.add(it) },
            onError = { errorMessages.add(it) }
        )
    }

    @Test
    fun `openForGroup loads existing budget into sheet state`() = runTest(testDispatcher) {
        coEvery { getGroupByIdUseCase("group-1") } returns activeGroup
        bindTo(this)

        handler.openForGroup("group-1")
        advanceUntilIdle()

        val state = handler.budgetEditState.value
        assertTrue(state.showSheet)
        assertEquals("group-1", state.groupId)
        assertEquals("EUR", state.currencyCode)
        assertEquals("€", state.currencySymbol)
        assertEquals("1200", state.budgetAmountInput)
        assertEquals(BudgetCycle.MONTHLY, state.budgetCycle)
        assertTrue(state.hasExistingBudget)
        assertTrue(state.isBudgetAmountValid)
    }

    @Test
    fun `openForGroup emits error for archived group`() = runTest(testDispatcher) {
        coEvery { getGroupByIdUseCase("group-1") } returns activeGroup.copy(status = GroupStatus.ARCHIVED)
        bindTo(this)

        handler.openForGroup("group-1")
        advanceUntilIdle()

        assertFalse(handler.budgetEditState.value.showSheet)
        assertEquals(1, errorMessages.size)
    }

    @Test
    fun `onAmountChanged validates decimal input`() = runTest(testDispatcher) {
        coEvery { getGroupByIdUseCase("group-1") } returns activeGroup
        bindTo(this)
        handler.openForGroup("group-1")
        advanceUntilIdle()

        handler.onAmountChanged("0")
        assertFalse(handler.budgetEditState.value.isBudgetAmountValid)

        handler.onAmountChanged("1500.50")
        assertTrue(handler.budgetEditState.value.isBudgetAmountValid)
    }

    @Test
    fun `onSave updates group budget and closes sheet`() = runTest(testDispatcher) {
        val groupSlot = slot<Group>()
        coEvery { getGroupByIdUseCase("group-1") } returns activeGroup
        coEvery { updateGroupUseCase(capture(groupSlot)) } returns Result.success(Unit)
        bindTo(this)

        handler.openForGroup("group-1")
        advanceUntilIdle()
        handler.onAmountChanged("1500.5")
        handler.onCycleSelected(BudgetCycle.TOTAL_TRIP)
        handler.onSave()
        advanceUntilIdle()

        coVerify(exactly = 1) { updateGroupUseCase(any()) }
        assertEquals(BigDecimal("1500.50"), groupSlot.captured.budgetAmount)
        assertEquals(BudgetCycle.TOTAL_TRIP, groupSlot.captured.budgetCycle)
        assertFalse(handler.budgetEditState.value.showSheet)
        assertEquals(
            listOf(UiText.StringResource(R.string.group_budget_updated_successfully)),
            successMessages
        )
    }

    @Test
    fun `onClearBudget persists null budgetAmount and closes sheet`() = runTest(testDispatcher) {
        val groupSlot = slot<Group>()
        coEvery { getGroupByIdUseCase("group-1") } returns activeGroup
        coEvery { updateGroupUseCase(capture(groupSlot)) } returns Result.success(Unit)
        bindTo(this)

        handler.openForGroup("group-1")
        advanceUntilIdle()
        handler.onClearBudget()
        advanceUntilIdle()

        assertNull(groupSlot.captured.budgetAmount)
        assertFalse(handler.budgetEditState.value.showSheet)
        assertEquals(1, successMessages.size)
    }

    @Test
    fun `onSave with invalid input marks isBudgetAmountValid false without saving`() = runTest(testDispatcher) {
        coEvery { getGroupByIdUseCase("group-1") } returns activeGroup
        bindTo(this)

        handler.openForGroup("group-1")
        advanceUntilIdle()
        handler.onAmountChanged("0")
        handler.onSave()
        advanceUntilIdle()

        assertFalse(handler.budgetEditState.value.isBudgetAmountValid)
        assertTrue(handler.budgetEditState.value.showSheet)
        coVerify(exactly = 0) { updateGroupUseCase(any()) }
    }

    @Test
    fun `onSave when updateGroupUseCase fails emits error and keeps sheet open`() = runTest(testDispatcher) {
        coEvery { getGroupByIdUseCase("group-1") } returns activeGroup
        coEvery { updateGroupUseCase(any()) } returns Result.failure(RuntimeException("fail"))
        bindTo(this)

        handler.openForGroup("group-1")
        advanceUntilIdle()
        handler.onAmountChanged("500")
        handler.onSave()
        advanceUntilIdle()

        assertTrue(handler.budgetEditState.value.showSheet)
        assertFalse(handler.budgetEditState.value.isSaving)
        assertEquals(listOf(UiText.StringResource(R.string.error_updating_group_budget)), errorMessages)
    }

    @Test
    fun `onDismiss resets sheet state`() = runTest(testDispatcher) {
        coEvery { getGroupByIdUseCase("group-1") } returns activeGroup
        bindTo(this)

        handler.openForGroup("group-1")
        advanceUntilIdle()
        assertTrue(handler.budgetEditState.value.showSheet)

        handler.onDismiss()
        assertFalse(handler.budgetEditState.value.showSheet)
        assertEquals("", handler.budgetEditState.value.groupId)
    }
}
