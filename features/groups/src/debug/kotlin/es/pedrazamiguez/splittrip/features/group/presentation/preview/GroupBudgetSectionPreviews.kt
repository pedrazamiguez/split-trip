package es.pedrazamiguez.splittrip.features.group.presentation.preview

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import es.pedrazamiguez.splittrip.core.designsystem.preview.PreviewComplete
import es.pedrazamiguez.splittrip.core.designsystem.preview.PreviewThemeWrapper
import es.pedrazamiguez.splittrip.domain.enums.BudgetCycle
import es.pedrazamiguez.splittrip.features.group.presentation.component.step.GroupBudgetSection

@PreviewComplete
@Composable
private fun GroupBudgetSectionStatesPreview() {
    PreviewThemeWrapper {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(24.dp)
        ) {
            GroupBudgetSection(
                budgetAmountInput = "",
                budgetCycle = BudgetCycle.TOTAL_TRIP,
                isBudgetAmountValid = true,
                currencyCode = "EUR",
                onBudgetAmountChanged = {},
                onBudgetCycleSelected = {}
            )
            GroupBudgetSection(
                budgetAmountInput = "1200.00",
                budgetCycle = BudgetCycle.MONTHLY,
                isBudgetAmountValid = true,
                currencyCode = "EUR",
                onBudgetAmountChanged = {},
                onBudgetCycleSelected = {}
            )
            GroupBudgetSection(
                budgetAmountInput = "0.001",
                budgetCycle = BudgetCycle.MONTHLY,
                isBudgetAmountValid = false,
                currencyCode = "EUR",
                onBudgetAmountChanged = {},
                onBudgetCycleSelected = {}
            )
        }
    }
}
