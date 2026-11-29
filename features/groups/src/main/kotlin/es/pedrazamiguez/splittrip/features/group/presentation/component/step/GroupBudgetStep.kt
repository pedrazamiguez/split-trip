package es.pedrazamiguez.splittrip.features.group.presentation.component.step

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import es.pedrazamiguez.splittrip.core.designsystem.presentation.component.rememberLocale
import es.pedrazamiguez.splittrip.core.designsystem.presentation.component.wizard.WizardStepLayout
import es.pedrazamiguez.splittrip.core.designsystem.presentation.formatter.resolveDisplaySymbol
import es.pedrazamiguez.splittrip.features.group.presentation.viewmodel.event.CreateEditGroupUiEvent
import es.pedrazamiguez.splittrip.features.group.presentation.viewmodel.state.CreateEditGroupUiState

/**
 * Optional step: group budget target and cycle configuration.
 */
@Composable
fun GroupBudgetStep(
    uiState: CreateEditGroupUiState,
    onEvent: (CreateEditGroupUiEvent) -> Unit,
    modifier: Modifier = Modifier
) {
    val locale = rememberLocale()
    WizardStepLayout(modifier = modifier) {
        GroupBudgetSection(
            budgetAmountInput = uiState.budgetAmountInput,
            budgetCycle = uiState.budgetCycle,
            isBudgetAmountValid = uiState.isBudgetAmountValid,
            currencySymbol = uiState.selectedCurrency?.resolveDisplaySymbol(locale),
            onBudgetAmountChanged = { onEvent(CreateEditGroupUiEvent.BudgetAmountChanged(it)) },
            onBudgetCycleSelected = { onEvent(CreateEditGroupUiEvent.BudgetCycleSelected(it)) }
        )
    }
}
