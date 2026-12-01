package es.pedrazamiguez.splittrip.screens

import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasImeAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.text.input.ImeAction
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import es.pedrazamiguez.splittrip.core.designsystem.R as DesignSystemR
import es.pedrazamiguez.splittrip.core.designsystem.foundation.SplitTripTheme
import es.pedrazamiguez.splittrip.features.expense.R
import es.pedrazamiguez.splittrip.features.expense.presentation.component.step.expense.TitleStep
import es.pedrazamiguez.splittrip.features.expense.presentation.viewmodel.event.AddExpenseUiEvent
import es.pedrazamiguez.splittrip.features.expense.presentation.viewmodel.state.AddExpenseUiState
import org.junit.Assert
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class TitleStepTest {

    @get:Rule(order = 1)
    val composeRule = createComposeRule()

    private val context get() = InstrumentationRegistry.getInstrumentation().targetContext

    @Test
    fun givenBlankExpenseTitleInitially_thenRequiredLabelAndHelperAreDisplayed() {
        composeRule.setContent {
            SplitTripTheme {
                TitleStep(
                    uiState = AddExpenseUiState(expenseTitle = "", isTitleValid = true),
                    onEvent = {}
                )
            }
        }

        val titleLabel = "${context.getString(R.string.add_expense_what_for)} *"
        val requiredHelper = context.getString(DesignSystemR.string.field_required_helper)
        val titleRequiredError = context.getString(R.string.expense_field_title_required)

        composeRule.onNodeWithText(titleLabel).assertIsDisplayed()
        composeRule.onNodeWithText(requiredHelper).assertIsDisplayed()
        composeRule.onNodeWithText(titleRequiredError).assertDoesNotExist()
    }

    @Test
    fun givenInvalidExpenseTitle_thenInlineValidationErrorIsDisplayed() {
        composeRule.setContent {
            SplitTripTheme {
                TitleStep(
                    uiState = AddExpenseUiState(expenseTitle = "", isTitleValid = false),
                    onEvent = {}
                )
            }
        }

        val requiredHelper = context.getString(DesignSystemR.string.field_required_helper)
        val titleRequiredError = context.getString(R.string.expense_field_title_required)

        composeRule.onNodeWithText(titleRequiredError).assertIsDisplayed()
        composeRule.onNodeWithText(requiredHelper).assertDoesNotExist()
    }

    @Test
    fun givenBlankExpenseTitle_whenImeDone_thenDoesNotInvokeOnImeNextAndEmitsNextStep() {
        var imeNextCalled = false
        val events = mutableListOf<AddExpenseUiEvent>()

        composeRule.setContent {
            SplitTripTheme {
                TitleStep(
                    uiState = AddExpenseUiState(expenseTitle = "", isTitleValid = true),
                    onEvent = { events.add(it) },
                    onImeNext = { imeNextCalled = true }
                )
            }
        }

        val titleLabel = context.getString(R.string.add_expense_what_for)

        composeRule.onNodeWithContentDescription(titleLabel)
            .assert(hasImeAction(ImeAction.Done))
            .performImeAction()

        Assert.assertFalse(imeNextCalled)
        Assert.assertEquals(listOf(AddExpenseUiEvent.NextStep), events)
    }

    @Test
    fun givenValidExpenseTitle_whenImeDone_thenInvokesOnImeNext() {
        var imeNextCalled = false

        composeRule.setContent {
            SplitTripTheme {
                TitleStep(
                    uiState = AddExpenseUiState(expenseTitle = "Dinner", isTitleValid = true),
                    onEvent = {},
                    onImeNext = { imeNextCalled = true }
                )
            }
        }

        val titleLabel = context.getString(R.string.add_expense_what_for)

        composeRule.onNodeWithContentDescription(titleLabel)
            .performImeAction()

        Assert.assertTrue(imeNextCalled)
    }
}
