package es.pedrazamiguez.splittrip.features.expense.presentation.viewmodel.event

sealed interface ExpenseDetailUiEvent {
    /** User confirmed the destructive delete dialog in the TopBar. */
    data object DeleteConfirmed : ExpenseDetailUiEvent

    /** User requested a retry of the background receipt download. */
    data object RetryReceiptDownload : ExpenseDetailUiEvent

    /** User confirmed the cancel reservation dialog in the TopBar. */
    data object CancelConfirmed : ExpenseDetailUiEvent

    /** User confirmed the actual payment amount for a scheduled foreign expense. */
    data class ConfirmPayment(val actualGroupAmountCents: Long) : ExpenseDetailUiEvent

    /** User requested to stop future recurring occurrences of this expense. */
    data object StopRecurrenceClicked : ExpenseDetailUiEvent
}
