package es.pedrazamiguez.splittrip.features.group.presentation.viewmodel.handler

import es.pedrazamiguez.splittrip.core.common.presentation.UiText
import es.pedrazamiguez.splittrip.domain.enums.GroupContext
import es.pedrazamiguez.splittrip.features.group.presentation.viewmodel.action.CreateEditGroupUiAction
import es.pedrazamiguez.splittrip.features.group.presentation.viewmodel.event.CreateEditGroupUiEvent
import es.pedrazamiguez.splittrip.features.group.presentation.viewmodel.state.CreateEditGroupFormSnapshot
import es.pedrazamiguez.splittrip.features.group.presentation.viewmodel.state.CreateEditGroupStep
import es.pedrazamiguez.splittrip.features.group.presentation.viewmodel.state.CreateEditGroupUiState
import kotlinx.collections.immutable.persistentListOf
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

@OptIn(ExperimentalCoroutinesApi::class)
class CreateEditGroupNavigationEventHandlerImplTest {

    private val testDispatcher = StandardTestDispatcher()

    private lateinit var stateFlow: MutableStateFlow<CreateEditGroupUiState>
    private lateinit var actionsFlow: MutableSharedFlow<CreateEditGroupUiAction>
    private lateinit var handler: CreateEditGroupNavigationEventHandlerImpl

    @BeforeEach
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        stateFlow = MutableStateFlow(CreateEditGroupUiState())
        actionsFlow = MutableSharedFlow(replay = 1)
        handler = CreateEditGroupNavigationEventHandlerImpl()
    }

    @AfterEach
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Nested
    inner class NextStep {

        @Test
        fun `NextStep advances to CONTEXT step from INFO`() = runTest(testDispatcher) {
            handler.bind(stateFlow, actionsFlow, this)
            stateFlow.value = CreateEditGroupUiState(
                currentStep = CreateEditGroupStep.INFO,
                groupName = "Summer Trip"
            )

            handler.handleNavigation(CreateEditGroupUiEvent.NextStep)
            advanceUntilIdle()

            assertEquals(CreateEditGroupStep.CONTEXT, stateFlow.value.currentStep)
        }

        @Test
        fun `NextStep clears error when navigating`() = runTest(testDispatcher) {
            handler.bind(stateFlow, actionsFlow, this)
            stateFlow.value = CreateEditGroupUiState(
                currentStep = CreateEditGroupStep.INFO,
                groupName = "Summer Trip",
                error = UiText.DynamicString("Some error")
            )

            handler.handleNavigation(CreateEditGroupUiEvent.NextStep)

            assertEquals(CreateEditGroupStep.CONTEXT, stateFlow.value.currentStep)
            assertEquals(null, stateFlow.value.error)
        }

        @Test
        fun `NextStep stays on INFO and marks isNameValid false when groupName is blank`() = runTest(testDispatcher) {
            handler.bind(stateFlow, actionsFlow, this)
            stateFlow.value = CreateEditGroupUiState(
                currentStep = CreateEditGroupStep.INFO,
                groupName = "",
                isNameValid = true
            )

            handler.handleNavigation(CreateEditGroupUiEvent.NextStep)

            assertEquals(CreateEditGroupStep.INFO, stateFlow.value.currentStep)
            assertFalse(stateFlow.value.isNameValid)
        }

        @Test
        fun `NextStep stays on INFO and marks isNameValid false when groupName is whitespace only`() =
            runTest(testDispatcher) {
                handler.bind(stateFlow, actionsFlow, this)
                stateFlow.value = CreateEditGroupUiState(
                    currentStep = CreateEditGroupStep.INFO,
                    groupName = "   ",
                    isNameValid = true
                )

                handler.handleNavigation(CreateEditGroupUiEvent.NextStep)

                assertEquals(CreateEditGroupStep.INFO, stateFlow.value.currentStep)
                assertFalse(stateFlow.value.isNameValid)
            }

        @Test
        fun `NextStep does not advance or mutate isNameValid when isCreationBlocked is true`() =
            runTest(testDispatcher) {
                handler.bind(stateFlow, actionsFlow, this)
                stateFlow.value = CreateEditGroupUiState(
                    currentStep = CreateEditGroupStep.INFO,
                    groupName = "",
                    isNameValid = true,
                    isCreationBlocked = true
                )

                handler.handleNavigation(CreateEditGroupUiEvent.NextStep)

                assertEquals(CreateEditGroupStep.INFO, stateFlow.value.currentStep)
                assertTrue(stateFlow.value.isNameValid)
            }

        @Test
        fun `NextStep does not advance from CURRENCY when selectedCurrency is null`() = runTest(testDispatcher) {
            handler.bind(stateFlow, actionsFlow, this)
            stateFlow.value = CreateEditGroupUiState(
                currentStep = CreateEditGroupStep.CURRENCY,
                groupName = "Summer Trip",
                selectedCurrency = null
            )

            handler.handleNavigation(CreateEditGroupUiEvent.NextStep)

            assertEquals(CreateEditGroupStep.CURRENCY, stateFlow.value.currentStep)
        }

        @Test
        fun `NextStep does not advance from BUDGET when isBudgetAmountValid is false`() = runTest(testDispatcher) {
            handler.bind(stateFlow, actionsFlow, this)
            stateFlow.value = CreateEditGroupUiState(
                currentStep = CreateEditGroupStep.BUDGET,
                groupName = "Summer Trip",
                isBudgetAmountValid = false
            )

            handler.handleNavigation(CreateEditGroupUiEvent.NextStep)

            assertEquals(CreateEditGroupStep.BUDGET, stateFlow.value.currentStep)
        }

        @Test
        fun `NextStep is a no-op on last step`() = runTest(testDispatcher) {
            handler.bind(stateFlow, actionsFlow, this)
            stateFlow.value = CreateEditGroupUiState(currentStep = CreateEditGroupStep.REVIEW)

            handler.handleNavigation(CreateEditGroupUiEvent.NextStep)

            assertEquals(CreateEditGroupStep.REVIEW, stateFlow.value.currentStep)
        }
    }

    @Nested
    inner class PreviousStep {

        @Test
        fun `PreviousStep from CURRENCY goes back to CONTEXT`() = runTest(testDispatcher) {
            handler.bind(stateFlow, actionsFlow, this)
            stateFlow.value = CreateEditGroupUiState(currentStep = CreateEditGroupStep.CURRENCY)

            handler.handleNavigation(CreateEditGroupUiEvent.PreviousStep)
            advanceUntilIdle()

            assertEquals(CreateEditGroupStep.CONTEXT, stateFlow.value.currentStep)
        }

        @Test
        fun `PreviousStep from CONTEXT goes back to INFO`() = runTest(testDispatcher) {
            handler.bind(stateFlow, actionsFlow, this)
            stateFlow.value = CreateEditGroupUiState(currentStep = CreateEditGroupStep.CONTEXT)

            handler.handleNavigation(CreateEditGroupUiEvent.PreviousStep)
            advanceUntilIdle()

            assertEquals(CreateEditGroupStep.INFO, stateFlow.value.currentStep)
        }

        @Test
        fun `PreviousStep from INFO when clean emits NavigateBack action`() = runTest(testDispatcher) {
            val actions = mutableListOf<CreateEditGroupUiAction>()
            val collectJob = launch { actionsFlow.collect { actions.add(it) } }

            handler.bind(stateFlow, actionsFlow, this)
            stateFlow.value = CreateEditGroupUiState(
                currentStep = CreateEditGroupStep.INFO
            )

            handler.handleNavigation(CreateEditGroupUiEvent.PreviousStep)
            advanceUntilIdle()

            assertTrue(actions.any { it is CreateEditGroupUiAction.NavigateBack })
            collectJob.cancel()
        }

        @Test
        fun `PreviousStep from INFO when dirty emits RequestExitConfirmation action`() = runTest(testDispatcher) {
            val actions = mutableListOf<CreateEditGroupUiAction>()
            val collectJob = launch { actionsFlow.collect { actions.add(it) } }

            handler.bind(stateFlow, actionsFlow, this)
            stateFlow.value = CreateEditGroupUiState(
                currentStep = CreateEditGroupStep.INFO,
                groupName = "Changed",
                initialFormSnapshot = CreateEditGroupFormSnapshot(
                    groupName = "Original",
                    groupDescription = "",
                    groupContext = GroupContext.TRAVEL,
                    selectedCurrency = null,
                    extraCurrencies = persistentListOf(),
                    selectedMembers = persistentListOf(),
                    localGroupImagePath = null
                )
            )

            handler.handleNavigation(CreateEditGroupUiEvent.PreviousStep)
            advanceUntilIdle()

            assertTrue(actions.any { it is CreateEditGroupUiAction.RequestExitConfirmation })
            collectJob.cancel()
        }
    }

    @Nested
    inner class CloseWizard {

        @Test
        fun `CloseWizard when clean emits NavigateBack action`() = runTest(testDispatcher) {
            val actions = mutableListOf<CreateEditGroupUiAction>()
            val collectJob = launch { actionsFlow.collect { actions.add(it) } }

            handler.bind(stateFlow, actionsFlow, this)
            stateFlow.value = CreateEditGroupUiState(
                currentStep = CreateEditGroupStep.CURRENCY
            )

            handler.handleNavigation(CreateEditGroupUiEvent.CloseWizard)
            advanceUntilIdle()

            assertTrue(actions.any { it is CreateEditGroupUiAction.NavigateBack })
            collectJob.cancel()
        }

        @Test
        fun `CloseWizard when dirty emits RequestExitConfirmation action`() = runTest(testDispatcher) {
            val actions = mutableListOf<CreateEditGroupUiAction>()
            val collectJob = launch { actionsFlow.collect { actions.add(it) } }

            handler.bind(stateFlow, actionsFlow, this)
            stateFlow.value = CreateEditGroupUiState(
                currentStep = CreateEditGroupStep.CURRENCY,
                groupName = "Changed",
                initialFormSnapshot = CreateEditGroupFormSnapshot(
                    groupName = "Original",
                    groupDescription = "",
                    groupContext = GroupContext.TRAVEL,
                    selectedCurrency = null,
                    extraCurrencies = persistentListOf(),
                    selectedMembers = persistentListOf(),
                    localGroupImagePath = null
                )
            )

            handler.handleNavigation(CreateEditGroupUiEvent.CloseWizard)
            advanceUntilIdle()

            assertTrue(actions.any { it is CreateEditGroupUiAction.RequestExitConfirmation })
            collectJob.cancel()
        }
    }

    @Nested
    inner class JumpToStep {

        @Test
        fun `JumpToStep navigates to the specified index`() = runTest(testDispatcher) {
            handler.bind(stateFlow, actionsFlow, this)
            stateFlow.value = CreateEditGroupUiState(currentStep = CreateEditGroupStep.REVIEW)

            // Jump to index 0 (INFO)
            handler.handleNavigation(CreateEditGroupUiEvent.JumpToStep(0))

            assertEquals(CreateEditGroupStep.INFO, stateFlow.value.currentStep)
        }

        @Test
        fun `JumpToStep is a no-op for out-of-bounds index`() = runTest(testDispatcher) {
            handler.bind(stateFlow, actionsFlow, this)
            stateFlow.value = CreateEditGroupUiState(currentStep = CreateEditGroupStep.INFO)

            handler.handleNavigation(CreateEditGroupUiEvent.JumpToStep(999))

            assertEquals(CreateEditGroupStep.INFO, stateFlow.value.currentStep)
        }

        @Test
        fun `JumpToStep allows forward jump when isEditMode is true`() = runTest(testDispatcher) {
            handler.bind(stateFlow, actionsFlow, this)
            stateFlow.value = CreateEditGroupUiState(
                currentStep = CreateEditGroupStep.INFO,
                isEditMode = true,
                groupId = "group-123"
            )

            // Jump from INFO (index 0) to REVIEW (last index)
            handler.handleNavigation(CreateEditGroupUiEvent.JumpToStep(stateFlow.value.steps.lastIndex))

            assertEquals(CreateEditGroupStep.REVIEW, stateFlow.value.currentStep)
        }

        @Test
        fun `JumpToStep rejects forward jump when isEditMode is false`() = runTest(testDispatcher) {
            handler.bind(stateFlow, actionsFlow, this)
            stateFlow.value = CreateEditGroupUiState(
                currentStep = CreateEditGroupStep.INFO,
                isEditMode = false,
                groupId = null
            )

            // Attempt forward jump from INFO (index 0) to REVIEW (index 4) in create mode
            handler.handleNavigation(CreateEditGroupUiEvent.JumpToStep(4))

            assertEquals(CreateEditGroupStep.INFO, stateFlow.value.currentStep)
        }
    }
}
