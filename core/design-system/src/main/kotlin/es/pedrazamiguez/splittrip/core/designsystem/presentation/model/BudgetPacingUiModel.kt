package es.pedrazamiguez.splittrip.core.designsystem.presentation.model

import androidx.compose.runtime.Immutable
import es.pedrazamiguez.splittrip.core.designsystem.presentation.component.chip.PassportTagStyle
import es.pedrazamiguez.splittrip.domain.enums.BudgetCycle
import es.pedrazamiguez.splittrip.domain.enums.BudgetPacingStatus

@Immutable
data class BudgetPacingUiModel(
    val budgetCycle: BudgetCycle = BudgetCycle.TOTAL_TRIP,
    val status: BudgetPacingStatus = BudgetPacingStatus.ON_TRACK,
    val cycleTitle: String = "",
    val statusBadgeText: String = "",
    val statusTagStyle: PassportTagStyle = PassportTagStyle.SUCCESS,
    val formattedConsumedAmount: String = "",
    val formattedTargetAmount: String = "",
    val formattedConsumedOfTarget: String = "",
    val formattedPercentage: String = "",
    val supportingStatusText: String = "",
    val progress: Float = 0f
)
