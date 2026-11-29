package es.pedrazamiguez.splittrip.features.expense.presentation.extensions

import es.pedrazamiguez.splittrip.domain.enums.RecurrenceFrequency
import es.pedrazamiguez.splittrip.features.expense.R
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class RecurrenceFrequencyExtensionsTest {

    @Test
    fun `toOptionStringRes maps all frequencies`() {
        assertEquals(R.string.expense_recurrence_option_none, RecurrenceFrequency.NONE.toOptionStringRes())
        assertEquals(R.string.expense_recurrence_option_weekly, RecurrenceFrequency.WEEKLY.toOptionStringRes())
        assertEquals(R.string.expense_recurrence_option_monthly, RecurrenceFrequency.MONTHLY.toOptionStringRes())
    }

    @Test
    fun `toBadgeStringRes maps all frequencies`() {
        assertEquals(R.string.expense_recurrence_option_none, RecurrenceFrequency.NONE.toBadgeStringRes())
        assertEquals(R.string.expense_recurrence_badge_weekly, RecurrenceFrequency.WEEKLY.toBadgeStringRes())
        assertEquals(R.string.expense_recurrence_badge_monthly, RecurrenceFrequency.MONTHLY.toBadgeStringRes())
    }

    @Test
    fun `toDetailStringRes maps all frequencies`() {
        assertEquals(R.string.expense_recurrence_option_none, RecurrenceFrequency.NONE.toDetailStringRes())
        assertEquals(R.string.expense_recurrence_detail_weekly, RecurrenceFrequency.WEEKLY.toDetailStringRes())
        assertEquals(R.string.expense_recurrence_detail_monthly, RecurrenceFrequency.MONTHLY.toDetailStringRes())
    }
}
