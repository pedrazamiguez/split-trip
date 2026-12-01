package es.pedrazamiguez.splittrip.features.expense.presentation.preview

import androidx.compose.runtime.Composable
import es.pedrazamiguez.splittrip.core.designsystem.preview.PreviewThemeWrapper
import es.pedrazamiguez.splittrip.core.designsystem.preview.PreviewThemes
import es.pedrazamiguez.splittrip.domain.enums.RecurrenceFrequency
import es.pedrazamiguez.splittrip.features.expense.presentation.component.form.payment.RecurrenceSection
import kotlinx.collections.immutable.persistentListOf

@PreviewThemes
@Composable
private fun RecurrenceSectionPreview() {
    val options = persistentListOf(
        RecurrenceFrequency.NONE,
        RecurrenceFrequency.WEEKLY,
        RecurrenceFrequency.MONTHLY
    )
    PreviewThemeWrapper {
        RecurrenceSection(
            availableFrequencies = options,
            selectedFrequency = RecurrenceFrequency.MONTHLY,
            onFrequencySelected = {}
        )
    }
}
