package es.pedrazamiguez.splittrip.features.group.presentation.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import es.pedrazamiguez.splittrip.core.designsystem.foundation.spacing
import es.pedrazamiguez.splittrip.core.designsystem.presentation.component.form.GradientButton
import es.pedrazamiguez.splittrip.core.designsystem.presentation.component.sheet.HorizonModalBottomSheet
import es.pedrazamiguez.splittrip.core.designsystem.presentation.component.text.SecondaryBodyText
import es.pedrazamiguez.splittrip.core.designsystem.presentation.component.text.SectionHeadingText
import es.pedrazamiguez.splittrip.domain.enums.BudgetCycle
import es.pedrazamiguez.splittrip.features.group.R
import es.pedrazamiguez.splittrip.features.group.presentation.component.step.GroupBudgetSection
import es.pedrazamiguez.splittrip.features.group.presentation.model.GroupBudgetEditUiState

@Suppress("LongParameterList")
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GroupBudgetEditBottomSheet(
    state: GroupBudgetEditUiState,
    onAmountChanged: (String) -> Unit,
    onCycleSelected: (BudgetCycle) -> Unit,
    onSave: () -> Unit,
    onClearBudget: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (!state.showSheet) return

    HorizonModalBottomSheet(
        onDismissRequest = onDismiss,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = MaterialTheme.spacing.Large)
                .padding(
                    top = MaterialTheme.spacing.ExtraLarge,
                    bottom = MaterialTheme.spacing.ExtraLarge
                ),
            verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.Medium)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.ExtraSmall)) {
                SectionHeadingText(text = stringResource(R.string.group_budget_edit_title))
                if (state.groupName.isNotBlank()) {
                    SecondaryBodyText(text = state.groupName)
                }
            }

            GroupBudgetSection(
                budgetAmountInput = state.budgetAmountInput,
                budgetCycle = state.budgetCycle,
                isBudgetAmountValid = state.isBudgetAmountValid,
                currencySymbol = state.currencySymbol.ifBlank { state.currencyCode },
                onBudgetAmountChanged = onAmountChanged,
                onBudgetCycleSelected = onCycleSelected
            )

            GradientButton(
                text = stringResource(R.string.group_budget_edit_save),
                onClick = onSave,
                enabled = state.isBudgetAmountValid && !state.isSaving,
                isLoading = state.isSaving,
                modifier = Modifier.fillMaxWidth()
            )

            if (state.hasExistingBudget) {
                TextButton(
                    onClick = onClearBudget,
                    enabled = !state.isSaving,
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                ) {
                    Text(
                        text = stringResource(R.string.group_budget_edit_clear),
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        }
    }
}
