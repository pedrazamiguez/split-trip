package es.pedrazamiguez.splittrip.features.expense.presentation.component.form.payment

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import es.pedrazamiguez.splittrip.core.designsystem.foundation.spacing
import es.pedrazamiguez.splittrip.core.designsystem.presentation.component.text.SectionHeadingText
import es.pedrazamiguez.splittrip.domain.enums.RecurrenceFrequency
import es.pedrazamiguez.splittrip.features.expense.R
import es.pedrazamiguez.splittrip.features.expense.presentation.component.form.chips.CondensedChips
import es.pedrazamiguez.splittrip.features.expense.presentation.extensions.toOptionStringRes
import kotlinx.collections.immutable.ImmutableList

/**
 * Optional recurring schedule selection using condensed Horizon chips.
 */
@Composable
internal fun RecurrenceSection(
    availableFrequencies: ImmutableList<RecurrenceFrequency>,
    selectedFrequency: RecurrenceFrequency,
    onFrequencySelected: (RecurrenceFrequency) -> Unit,
    modifier: Modifier = Modifier
) {
    val focusManager = LocalFocusManager.current
    val labelsByFrequency = availableFrequencies.associateWith { stringResource(it.toOptionStringRes()) }

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.Medium)
    ) {
        SectionHeadingText(text = stringResource(R.string.add_expense_recurrence_title))

        CondensedChips(
            items = availableFrequencies,
            selectedId = selectedFrequency.name,
            onItemSelected = { frequencyName ->
                val resolved = RecurrenceFrequency.fromStringOrDefault(frequencyName)
                onFrequencySelected(resolved)
                focusManager.clearFocus()
            },
            itemId = { it.name },
            itemLabel = { labelsByFrequency[it].orEmpty() },
            visibleCount = 3,
            overflowTitle = stringResource(R.string.add_expense_recurrence_more_title)
        )

        if (selectedFrequency.isRecurring) {
            Text(
                text = stringResource(R.string.add_expense_recurrence_supporting),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
