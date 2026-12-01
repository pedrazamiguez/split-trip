package es.pedrazamiguez.splittrip.screens

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import es.pedrazamiguez.splittrip.core.designsystem.foundation.SplitTripTheme
import es.pedrazamiguez.splittrip.domain.enums.PaymentStatus
import es.pedrazamiguez.splittrip.features.expense.R
import es.pedrazamiguez.splittrip.features.expense.presentation.component.form.chips.PaymentStatusChips
import es.pedrazamiguez.splittrip.features.expense.presentation.component.step.expense.PaymentStatusStep
import es.pedrazamiguez.splittrip.features.expense.presentation.extensions.toIconVector
import es.pedrazamiguez.splittrip.features.expense.presentation.extensions.toStringRes
import es.pedrazamiguez.splittrip.features.expense.presentation.model.PaymentStatusUiModel
import es.pedrazamiguez.splittrip.features.expense.presentation.viewmodel.event.AddExpenseUiEvent
import es.pedrazamiguez.splittrip.features.expense.presentation.viewmodel.state.AddExpenseUiState
import es.pedrazamiguez.splittrip.helpers.ScreenshotRule
import kotlinx.collections.immutable.persistentListOf
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * UI smoke and interaction tests for [PaymentStatusStep] and [PaymentStatusChips].
 */
@RunWith(AndroidJUnit4::class)
class PaymentStatusStepTest {

    @get:Rule(order = 1)
    val composeRule = createComposeRule()

    @get:Rule(order = 2)
    val screenshotRule = ScreenshotRule()

    private val context: Context
        get() = InstrumentationRegistry.getInstrumentation().targetContext

    private fun statusModel(status: PaymentStatus): PaymentStatusUiModel = PaymentStatusUiModel(
        id = status.name,
        displayText = context.getString(status.toStringRes()),
        icon = status.toIconVector()
    )

    @Test
    fun rendersAvailablePaymentStatusChips_withSelectedState() {
        val finished = statusModel(PaymentStatus.FINISHED)
        val scheduled = statusModel(PaymentStatus.SCHEDULED)
        val refundable = statusModel(PaymentStatus.REFUNDABLE)
        val heading = context.getString(R.string.add_expense_payment_status_title)

        composeRule.setContent {
            SplitTripTheme {
                PaymentStatusStep(
                    uiState = AddExpenseUiState(
                        availablePaymentStatuses = persistentListOf(finished, scheduled, refundable),
                        selectedPaymentStatus = finished
                    ),
                    onEvent = {}
                )
            }
        }

        composeRule.waitForIdle()

        composeRule.onNodeWithText(heading).assertIsDisplayed()
        composeRule.onNodeWithText(finished.displayText).assertIsDisplayed().assertIsSelected()
        composeRule.onNodeWithText(scheduled.displayText).assertIsDisplayed().assertIsNotSelected()
        composeRule.onNodeWithText(refundable.displayText).assertIsDisplayed().assertIsNotSelected()
    }

    @Test
    fun selectingPaymentStatusChip_emitsPaymentStatusSelectedEvent() {
        val finished = statusModel(PaymentStatus.FINISHED)
        val scheduled = statusModel(PaymentStatus.SCHEDULED)
        val refundable = statusModel(PaymentStatus.REFUNDABLE)
        val events = mutableListOf<AddExpenseUiEvent>()

        composeRule.setContent {
            SplitTripTheme {
                PaymentStatusStep(
                    uiState = AddExpenseUiState(
                        availablePaymentStatuses = persistentListOf(finished, scheduled, refundable),
                        selectedPaymentStatus = finished
                    ),
                    onEvent = events::add
                )
            }
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithText(scheduled.displayText).performClick()

        assertEquals(
            listOf(AddExpenseUiEvent.PaymentStatusSelected(PaymentStatus.SCHEDULED.name)),
            events
        )
    }

    @Test
    fun overflowMenu_displaysExtraStatusAndEmitsSelectedEvent() {
        val finished = statusModel(PaymentStatus.FINISHED)
        val scheduled = statusModel(PaymentStatus.SCHEDULED)
        val refundable = statusModel(PaymentStatus.REFUNDABLE)
        val cancelled = statusModel(PaymentStatus.CANCELLED)
        val pending = statusModel(PaymentStatus.PENDING)
        val moreLabel = context.getString(R.string.add_expense_chips_more)
        val events = mutableListOf<AddExpenseUiEvent>()

        composeRule.setContent {
            SplitTripTheme {
                PaymentStatusStep(
                    uiState = AddExpenseUiState(
                        availablePaymentStatuses = persistentListOf(
                            finished,
                            scheduled,
                            refundable,
                            cancelled,
                            pending
                        ),
                        selectedPaymentStatus = finished
                    ),
                    onEvent = events::add
                )
            }
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithText(moreLabel).performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText(pending.displayText).assertIsDisplayed().performClick()
        composeRule.waitForIdle()

        assertEquals(
            listOf(AddExpenseUiEvent.PaymentStatusSelected(PaymentStatus.PENDING.name)),
            events
        )
    }

    @Test
    fun paymentStatusChips_rendersSelectedAndUnselectedChips_andEmitsSelectedId() {
        val finished = statusModel(PaymentStatus.FINISHED)
        val scheduled = statusModel(PaymentStatus.SCHEDULED)
        val refundable = statusModel(PaymentStatus.REFUNDABLE)
        val selectedIds = mutableListOf<String>()

        composeRule.setContent {
            SplitTripTheme {
                PaymentStatusChips(
                    paymentStatuses = listOf(finished, scheduled, refundable),
                    selectedPaymentStatus = finished,
                    onPaymentStatusSelected = selectedIds::add
                )
            }
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithText(finished.displayText).assertIsDisplayed().assertIsSelected()
        composeRule.onNodeWithText(scheduled.displayText).assertIsDisplayed().assertIsNotSelected()
        composeRule.onNodeWithText(refundable.displayText).assertIsDisplayed().assertIsNotSelected()

        composeRule.onNodeWithText(refundable.displayText).performClick()

        assertEquals(listOf(PaymentStatus.REFUNDABLE.name), selectedIds)
    }
}
