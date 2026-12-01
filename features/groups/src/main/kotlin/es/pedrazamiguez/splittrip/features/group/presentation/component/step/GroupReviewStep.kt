package es.pedrazamiguez.splittrip.features.group.presentation.component.step

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import es.pedrazamiguez.splittrip.core.designsystem.presentation.component.layout.SectionCard
import es.pedrazamiguez.splittrip.core.designsystem.presentation.component.rememberLocale
import es.pedrazamiguez.splittrip.core.designsystem.presentation.component.wizard.WizardReviewRow
import es.pedrazamiguez.splittrip.core.designsystem.presentation.component.wizard.WizardStepLayout
import es.pedrazamiguez.splittrip.core.designsystem.presentation.extensions.toStringRes
import es.pedrazamiguez.splittrip.core.designsystem.presentation.formatter.formatAmountWithCurrency
import es.pedrazamiguez.splittrip.domain.enums.BudgetCycle
import es.pedrazamiguez.splittrip.features.group.R
import es.pedrazamiguez.splittrip.features.group.presentation.viewmodel.state.CreateEditGroupUiState

/**
 * Step 4: Read-only summary of all entered data — final confirmation before creation.
 */
@Composable
fun GroupReviewStep(
    uiState: CreateEditGroupUiState,
    modifier: Modifier = Modifier
) {
    val none = stringResource(R.string.group_review_none)
    val locale = rememberLocale()
    val budgetCurrencyCode = uiState.selectedCurrency?.code

    WizardStepLayout(modifier = modifier) {
        uiState.localGroupImagePath?.let { path ->
            GroupReviewCoverImage(imagePath = path, groupName = uiState.groupName)
        }
        SectionCard(title = stringResource(R.string.group_review_title)) {
            WizardReviewRow(
                label = stringResource(R.string.group_review_name),
                value = uiState.groupName.ifBlank {
                    none
                }
            )
            uiState.groupDescription.takeIf { it.isNotBlank() }?.let { description ->
                WizardReviewRow(label = stringResource(R.string.group_review_description), value = description)
            }
            WizardReviewRow(
                label = stringResource(R.string.group_review_context),
                value = stringResource(uiState.groupContext.toStringRes())
            )
            WizardReviewRow(
                label = stringResource(R.string.group_review_currency),
                value = uiState.selectedCurrency?.displayText ?: none
            )
            uiState.extraCurrencies.takeIf { it.isNotEmpty() }?.let { extras ->
                WizardReviewRow(
                    label = stringResource(R.string.group_review_extra_currencies),
                    value = extras.joinToString { it.code }
                )
            }
            if (uiState.budgetAmountInput.isNotBlank() && budgetCurrencyCode != null) {
                val formatted = formatAmountWithCurrency(uiState.budgetAmountInput, budgetCurrencyCode, locale)
                WizardReviewRow(
                    label = stringResource(R.string.group_review_budget),
                    value = stringResource(resolveBudgetDisplayRes(uiState.budgetCycle), formatted)
                )
            }
            uiState.selectedMembers.takeIf { it.isNotEmpty() }?.let { members ->
                WizardReviewRow(
                    label = stringResource(R.string.group_review_members),
                    value = members.joinToString { it.displayName ?: it.email }
                )
            }
        }
    }
}

@StringRes
private fun resolveBudgetDisplayRes(budgetCycle: BudgetCycle): Int = when (budgetCycle) {
    BudgetCycle.TOTAL_TRIP -> R.string.group_budget_display_total
    BudgetCycle.MONTHLY -> R.string.group_budget_display_monthly
}
