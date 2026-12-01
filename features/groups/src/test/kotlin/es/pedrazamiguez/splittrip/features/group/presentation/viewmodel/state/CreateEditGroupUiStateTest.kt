package es.pedrazamiguez.splittrip.features.group.presentation.viewmodel.state

import es.pedrazamiguez.splittrip.core.designsystem.presentation.model.CurrencyUiModel
import es.pedrazamiguez.splittrip.domain.enums.GroupContext
import es.pedrazamiguez.splittrip.domain.model.User
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

class CreateEditGroupUiStateTest {

    private val currencyUiModel = CurrencyUiModel("EUR", "EUR - €", 2, "Euro")

    @Nested
    inner class Steps {

        @Test
        fun `steps in create mode without pending users do not contain unregistered names step`() {
            val state = CreateEditGroupUiState(
                isEditMode = false,
                selectedMembers = listOf(User(userId = "1", email = "test@test.com", isPending = false))
                    .toImmutableList()
            )
            assertFalse(state.steps.contains(CreateEditGroupStep.UNREGISTERED_NAMES))
            assertTrue(state.steps.contains(CreateEditGroupStep.MEMBERS))
        }

        @Test
        fun `steps in create mode with pending users contain unregistered names step`() {
            val state = CreateEditGroupUiState(
                isEditMode = false,
                selectedMembers = listOf(User(userId = "1", email = "test@test.com", isPending = true))
                    .toImmutableList()
            )
            assertTrue(state.steps.contains(CreateEditGroupStep.UNREGISTERED_NAMES))
            assertTrue(state.steps.contains(CreateEditGroupStep.MEMBERS))
        }

        @Test
        fun `steps in edit mode include context and members but exclude unregistered names`() {
            val state = CreateEditGroupUiState(isEditMode = true)
            assertTrue(state.steps.contains(CreateEditGroupStep.CONTEXT))
            assertTrue(state.steps.contains(CreateEditGroupStep.MEMBERS))
            assertFalse(state.steps.contains(CreateEditGroupStep.UNREGISTERED_NAMES))
            assertTrue(state.steps.contains(CreateEditGroupStep.INFO))
            assertTrue(state.steps.contains(CreateEditGroupStep.REVIEW))
        }

        @Test
        fun `create mode without pending members has 7 steps`() {
            val state = CreateEditGroupUiState(isEditMode = false)
            assertEquals(7, state.steps.size)
            assertEquals(CreateEditGroupStep.CONTEXT, state.steps[1])
            assertEquals(CreateEditGroupStep.BUDGET, state.steps[3])
            assertFalse(state.steps.contains(CreateEditGroupStep.UNREGISTERED_NAMES))
        }

        @Test
        fun `create mode with pending members has all 8 steps`() {
            val state = CreateEditGroupUiState(
                isEditMode = false,
                selectedMembers = listOf(User(userId = "p1", email = "p@test.com", isPending = true))
                    .toImmutableList()
            )
            assertEquals(8, state.steps.size)
            assertEquals(CreateEditGroupStep.entries.size, state.steps.size)
        }

        @Test
        fun `edit mode without pending has exactly 7 steps`() {
            val state = CreateEditGroupUiState(isEditMode = true)
            assertEquals(7, state.steps.size)
            assertEquals(CreateEditGroupStep.BUDGET, state.steps[3])
        }
    }

    @Nested
    inner class StepIndex {

        @Test
        fun `currentStepIndex returns correct index for current step`() {
            val contextState = CreateEditGroupUiState(
                isEditMode = false,
                currentStep = CreateEditGroupStep.CONTEXT
            )
            assertEquals(1, contextState.currentStepIndex)

            val currencyState = CreateEditGroupUiState(
                isEditMode = false,
                currentStep = CreateEditGroupStep.CURRENCY
            )
            assertEquals(2, currencyState.currentStepIndex)
        }

        @Test
        fun `currentStepIndex coerces to 0 when step not in steps list`() {
            val state = CreateEditGroupUiState(
                isEditMode = true,
                // UNREGISTERED_NAMES is not in edit-mode steps without pending users
                currentStep = CreateEditGroupStep.UNREGISTERED_NAMES
            )
            assertEquals(0, state.currentStepIndex)
        }
    }

    @Nested
    inner class CanGoNext {

        @Test
        fun `canGoNext is true when not on last step`() {
            val state = CreateEditGroupUiState(
                isEditMode = false,
                currentStep = CreateEditGroupStep.INFO
            )
            assertTrue(state.canGoNext)
        }

        @Test
        fun `canGoNext is false when on last step`() {
            val state = CreateEditGroupUiState(
                isEditMode = false,
                currentStep = CreateEditGroupStep.REVIEW
            )
            assertFalse(state.canGoNext)
        }

        @Test
        fun `canGoNext is false when isCreationBlocked is true`() {
            val state = CreateEditGroupUiState(
                isEditMode = false,
                currentStep = CreateEditGroupStep.INFO,
                isCreationBlocked = true
            )
            assertFalse(state.canGoNext)
        }
    }

    @Nested
    inner class IsOnReviewStep {

        @Test
        fun `isOnReviewStep is true when on REVIEW step`() {
            val state = CreateEditGroupUiState(currentStep = CreateEditGroupStep.REVIEW)
            assertTrue(state.isOnReviewStep)
        }

        @Test
        fun `isOnReviewStep is false when not on REVIEW step`() {
            val state = CreateEditGroupUiState(currentStep = CreateEditGroupStep.INFO)
            assertFalse(state.isOnReviewStep)
        }
    }

    @Nested
    inner class IsCurrentStepValid {

        @Test
        fun `isCurrentStepValid is false when isCreationBlocked is true`() {
            val state = CreateEditGroupUiState(
                currentStep = CreateEditGroupStep.INFO,
                groupName = "My Trip",
                isNameValid = true,
                isCreationBlocked = true
            )
            assertFalse(state.isCurrentStepValid)
        }

        @Test
        fun `INFO step valid when name is not blank and isNameValid is true`() {
            val state = CreateEditGroupUiState(
                currentStep = CreateEditGroupStep.INFO,
                groupName = "My Trip",
                isNameValid = true
            )
            assertTrue(state.isCurrentStepValid)
        }

        @Test
        fun `INFO step invalid when name is blank`() {
            val state = CreateEditGroupUiState(
                currentStep = CreateEditGroupStep.INFO,
                groupName = "",
                isNameValid = true
            )
            assertFalse(state.isCurrentStepValid)
        }

        @Test
        fun `INFO step invalid when isNameValid is false`() {
            val state = CreateEditGroupUiState(
                currentStep = CreateEditGroupStep.INFO,
                groupName = "My Trip",
                isNameValid = false
            )
            assertFalse(state.isCurrentStepValid)
        }

        @Test
        fun `CONTEXT step is always valid`() {
            val state = CreateEditGroupUiState(currentStep = CreateEditGroupStep.CONTEXT)
            assertTrue(state.isCurrentStepValid)
        }

        @Test
        fun `CURRENCY step valid when currency is selected`() {
            val state = CreateEditGroupUiState(
                currentStep = CreateEditGroupStep.CURRENCY,
                selectedCurrency = currencyUiModel
            )
            assertTrue(state.isCurrentStepValid)
        }

        @Test
        fun `CURRENCY step invalid when no currency selected`() {
            val state = CreateEditGroupUiState(
                currentStep = CreateEditGroupStep.CURRENCY,
                selectedCurrency = null
            )
            assertFalse(state.isCurrentStepValid)
        }

        @Test
        fun `MEMBERS step is always valid`() {
            val state = CreateEditGroupUiState(currentStep = CreateEditGroupStep.MEMBERS)
            assertTrue(state.isCurrentStepValid)
        }

        @Test
        fun `UNREGISTERED_NAMES step is always valid`() {
            val state = CreateEditGroupUiState(currentStep = CreateEditGroupStep.UNREGISTERED_NAMES)
            assertTrue(state.isCurrentStepValid)
        }

        @Test
        fun `IMAGE step is always valid`() {
            val state = CreateEditGroupUiState(currentStep = CreateEditGroupStep.IMAGE)
            assertTrue(state.isCurrentStepValid)
        }

        @Test
        fun `REVIEW step valid when name and currency are set`() {
            val state = CreateEditGroupUiState(
                currentStep = CreateEditGroupStep.REVIEW,
                groupName = "My Trip",
                isNameValid = true,
                selectedCurrency = currencyUiModel,
                availableCurrencies = persistentListOf(currencyUiModel)
            )
            assertTrue(state.isCurrentStepValid)
        }

        @Test
        fun `REVIEW step invalid when no currency selected`() {
            val state = CreateEditGroupUiState(
                currentStep = CreateEditGroupStep.REVIEW,
                groupName = "My Trip",
                isNameValid = true,
                selectedCurrency = null
            )
            assertFalse(state.isCurrentStepValid)
        }
    }

    @Nested
    inner class ProPreviewDefaults {

        @Test
        fun `proPreviewPrompt defaults to null`() {
            val state = CreateEditGroupUiState()
            assertNull(state.proPreviewPrompt)
        }
    }

    @Nested
    inner class IsDirty {

        @Test
        fun `changing groupContext from initial snapshot marks isDirty true`() {
            val initialState = CreateEditGroupUiState(
                groupName = "Shared Flat",
                groupContext = GroupContext.TRAVEL
            ).let { it.copy(initialFormSnapshot = it.toFormSnapshot()) }

            assertFalse(initialState.isDirty)

            val updatedState = initialState.copy(groupContext = GroupContext.EVERYDAY)
            assertTrue(updatedState.isDirty)
        }
    }
}
