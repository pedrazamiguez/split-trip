package es.pedrazamiguez.splittrip.features.expense.presentation.extensions

import androidx.annotation.StringRes
import es.pedrazamiguez.splittrip.domain.enums.RecurrenceFrequency
import es.pedrazamiguez.splittrip.features.expense.R

@StringRes
fun RecurrenceFrequency.toOptionStringRes(): Int = when (this) {
    RecurrenceFrequency.NONE -> R.string.expense_recurrence_option_none
    RecurrenceFrequency.WEEKLY -> R.string.expense_recurrence_option_weekly
    RecurrenceFrequency.MONTHLY -> R.string.expense_recurrence_option_monthly
}

@StringRes
fun RecurrenceFrequency.toBadgeStringRes(): Int = when (this) {
    RecurrenceFrequency.NONE -> R.string.expense_recurrence_option_none
    RecurrenceFrequency.WEEKLY -> R.string.expense_recurrence_badge_weekly
    RecurrenceFrequency.MONTHLY -> R.string.expense_recurrence_badge_monthly
}

@StringRes
fun RecurrenceFrequency.toDetailStringRes(): Int = when (this) {
    RecurrenceFrequency.NONE -> R.string.expense_recurrence_option_none
    RecurrenceFrequency.WEEKLY -> R.string.expense_recurrence_detail_weekly
    RecurrenceFrequency.MONTHLY -> R.string.expense_recurrence_detail_monthly
}
