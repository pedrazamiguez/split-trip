package es.pedrazamiguez.splittrip.core.designsystem.preview.layout

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import es.pedrazamiguez.splittrip.core.designsystem.presentation.component.chip.PassportTagStyle
import es.pedrazamiguez.splittrip.core.designsystem.presentation.component.layout.BudgetPacingCard
import es.pedrazamiguez.splittrip.core.designsystem.presentation.model.BudgetPacingUiModel
import es.pedrazamiguez.splittrip.core.designsystem.preview.PreviewComplete
import es.pedrazamiguez.splittrip.core.designsystem.preview.PreviewThemeWrapper
import es.pedrazamiguez.splittrip.domain.enums.BudgetCycle
import es.pedrazamiguez.splittrip.domain.enums.BudgetPacingStatus

@PreviewComplete
@Composable
private fun BudgetPacingCardStatesPreview() {
    PreviewThemeWrapper {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            BudgetPacingCard(
                budgetPacing = BudgetPacingUiModel(
                    budgetCycle = BudgetCycle.TOTAL_TRIP,
                    status = BudgetPacingStatus.ON_TRACK,
                    cycleTitle = "Total budget",
                    statusBadgeText = "On track",
                    statusTagStyle = PassportTagStyle.SUCCESS,
                    formattedConsumedOfTarget = "450,00 € of 1.000,00 €",
                    formattedPercentage = "45%",
                    supportingStatusText = "550,00 € remaining",
                    progress = 0.45f
                )
            )
            BudgetPacingCard(
                budgetPacing = BudgetPacingUiModel(
                    budgetCycle = BudgetCycle.MONTHLY,
                    status = BudgetPacingStatus.APPROACHING_LIMIT,
                    cycleTitle = "Monthly budget (November 2026)",
                    statusBadgeText = "Approaching limit",
                    statusTagStyle = PassportTagStyle.WARNING,
                    formattedConsumedOfTarget = "850,00 € of 1.000,00 €",
                    formattedPercentage = "85%",
                    supportingStatusText = "150,00 € remaining",
                    progress = 0.85f
                )
            )
            BudgetPacingCard(
                budgetPacing = BudgetPacingUiModel(
                    budgetCycle = BudgetCycle.MONTHLY,
                    status = BudgetPacingStatus.OVER_BUDGET,
                    cycleTitle = "Monthly budget (November 2026)",
                    statusBadgeText = "Over budget",
                    statusTagStyle = PassportTagStyle.ERROR,
                    formattedConsumedOfTarget = "1.120,00 € of 1.000,00 €",
                    formattedPercentage = "112%",
                    supportingStatusText = "Over by 120,00 €",
                    progress = 1f
                )
            )
            BudgetPacingCard(
                budgetPacing = BudgetPacingUiModel(
                    budgetCycle = BudgetCycle.TOTAL_TRIP,
                    status = BudgetPacingStatus.APPROACHING_LIMIT,
                    cycleTitle = "Total budget",
                    statusBadgeText = "Approaching limit",
                    statusTagStyle = PassportTagStyle.WARNING,
                    formattedConsumedOfTarget = "850,00 € of 1.000,00 €",
                    formattedPercentage = "85%",
                    supportingStatusText = "150,00 € remaining",
                    progress = 0.85f
                ),
                compact = true
            )
        }
    }
}
