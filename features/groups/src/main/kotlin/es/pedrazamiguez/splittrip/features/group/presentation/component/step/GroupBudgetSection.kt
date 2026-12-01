package es.pedrazamiguez.splittrip.features.group.presentation.component.step

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import es.pedrazamiguez.splittrip.core.designsystem.foundation.spacing
import es.pedrazamiguez.splittrip.core.designsystem.presentation.component.input.SegmentedPillSelector
import es.pedrazamiguez.splittrip.core.designsystem.presentation.component.input.StyledOutlinedTextField
import es.pedrazamiguez.splittrip.core.designsystem.presentation.component.text.SectionHeadingText
import es.pedrazamiguez.splittrip.domain.enums.BudgetCycle
import es.pedrazamiguez.splittrip.features.group.R
import kotlinx.collections.immutable.toImmutableList

@Suppress("LongParameterList")
@Composable
fun GroupBudgetSection(
    budgetAmountInput: String,
    budgetCycle: BudgetCycle,
    isBudgetAmountValid: Boolean,
    currencySymbol: String?,
    onBudgetAmountChanged: (String) -> Unit,
    onBudgetCycleSelected: (BudgetCycle) -> Unit,
    modifier: Modifier = Modifier
) {
    val totalLabel = stringResource(R.string.group_budget_cycle_total)
    val monthlyLabel = stringResource(R.string.group_budget_cycle_monthly)

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.Small)
    ) {
        SectionHeadingText(text = stringResource(R.string.group_budget_section_title))

        StyledOutlinedTextField(
            value = budgetAmountInput,
            onValueChange = onBudgetAmountChanged,
            label = stringResource(R.string.group_budget_amount_label),
            placeholder = stringResource(R.string.group_budget_amount_placeholder),
            supportingText = if (!isBudgetAmountValid) {
                stringResource(R.string.group_budget_amount_error)
            } else {
                stringResource(R.string.group_budget_amount_helper)
            },
            isError = !isBudgetAmountValid,
            keyboardType = KeyboardType.Decimal,
            suffix = currencySymbol?.takeIf { it.isNotBlank() }?.let { symbol ->
                {
                    Text(
                        text = symbol,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            modifier = Modifier.fillMaxWidth()
        )

        SegmentedPillSelector(
            options = BudgetCycle.entries.toImmutableList(),
            selectedOption = budgetCycle,
            onOptionSelected = onBudgetCycleSelected,
            optionLabel = { cycle ->
                when (cycle) {
                    BudgetCycle.TOTAL_TRIP -> totalLabel
                    BudgetCycle.MONTHLY -> monthlyLabel
                }
            },
            modifier = Modifier.fillMaxWidth()
        )
    }
}
