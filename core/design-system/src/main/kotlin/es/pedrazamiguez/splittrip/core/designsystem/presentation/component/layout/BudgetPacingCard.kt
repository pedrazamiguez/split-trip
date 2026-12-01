package es.pedrazamiguez.splittrip.core.designsystem.presentation.component.layout

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import es.pedrazamiguez.splittrip.core.designsystem.foundation.spacing
import es.pedrazamiguez.splittrip.core.designsystem.icon.TablerIcons
import es.pedrazamiguez.splittrip.core.designsystem.icon.outline.AlertTriangle
import es.pedrazamiguez.splittrip.core.designsystem.icon.outline.CircleCheck
import es.pedrazamiguez.splittrip.core.designsystem.presentation.component.chart.AnimatedProgressBar
import es.pedrazamiguez.splittrip.core.designsystem.presentation.component.chip.PassportTag
import es.pedrazamiguez.splittrip.core.designsystem.presentation.component.chip.PassportTagDefaults
import es.pedrazamiguez.splittrip.core.designsystem.presentation.component.chip.PassportTagStyle
import es.pedrazamiguez.splittrip.core.designsystem.presentation.model.BudgetPacingUiModel
import es.pedrazamiguez.splittrip.domain.enums.BudgetPacingStatus

private val COMPACT_BAR_HEIGHT = 6.dp
private val FULL_BAR_HEIGHT = 8.dp

private data class BudgetPacingLayoutSpec(
    val horizontalPadding: Dp,
    val verticalPadding: Dp,
    val itemSpacing: Dp,
    val barHeight: Dp,
    val supportingMaxLines: Int
)

@Composable
fun BudgetPacingCard(
    budgetPacing: BudgetPacingUiModel,
    modifier: Modifier = Modifier,
    compact: Boolean = false
) {
    val spec = resolveLayoutSpec(compact)
    val fillColor = resolveFillColor(budgetPacing.status)

    FlatCard(modifier = modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = spec.horizontalPadding, vertical = spec.verticalPadding),
            verticalArrangement = Arrangement.spacedBy(spec.itemSpacing)
        ) {
            BudgetPacingHeaderRow(budgetPacing = budgetPacing, compact = compact)
            BudgetPacingAmountRow(
                budgetPacing = budgetPacing,
                fillColor = fillColor,
                compact = compact
            )
            AnimatedProgressBar(
                progress = budgetPacing.progress,
                fillColor = fillColor,
                barHeight = spec.barHeight,
                animationKey = "${budgetPacing.budgetCycle.name}:${budgetPacing.status.name}"
            )
            Text(
                text = budgetPacing.supportingStatusText,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = spec.supportingMaxLines,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun resolveLayoutSpec(compact: Boolean): BudgetPacingLayoutSpec {
    val spacing = MaterialTheme.spacing
    return if (compact) {
        BudgetPacingLayoutSpec(
            horizontalPadding = spacing.Medium,
            verticalPadding = spacing.Small,
            itemSpacing = spacing.ExtraSmall,
            barHeight = COMPACT_BAR_HEIGHT,
            supportingMaxLines = 1
        )
    } else {
        BudgetPacingLayoutSpec(
            horizontalPadding = spacing.Default,
            verticalPadding = spacing.Default,
            itemSpacing = spacing.Small,
            barHeight = FULL_BAR_HEIGHT,
            supportingMaxLines = 2
        )
    }
}

@Composable
private fun BudgetPacingHeaderRow(
    budgetPacing: BudgetPacingUiModel,
    compact: Boolean
) {
    val statusIcon = when (budgetPacing.status) {
        BudgetPacingStatus.ON_TRACK -> TablerIcons.Outline.CircleCheck
        BudgetPacingStatus.APPROACHING_LIMIT,
        BudgetPacingStatus.OVER_BUDGET -> TablerIcons.Outline.AlertTriangle
    }
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = budgetPacing.cycleTitle,
            style = if (compact) {
                MaterialTheme.typography.labelLarge
            } else {
                MaterialTheme.typography.titleSmall
            },
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f).padding(end = MaterialTheme.spacing.Small)
        )
        PassportTag(
            text = budgetPacing.statusBadgeText,
            icon = statusIcon,
            style = budgetPacing.statusTagStyle
        )
    }
}

@Composable
private fun BudgetPacingAmountRow(
    budgetPacing: BudgetPacingUiModel,
    fillColor: Color,
    compact: Boolean
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Bottom
    ) {
        Text(
            text = budgetPacing.formattedConsumedOfTarget,
            style = if (compact) {
                MaterialTheme.typography.bodyMedium
            } else {
                MaterialTheme.typography.titleMedium
            },
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f).padding(end = MaterialTheme.spacing.Small)
        )
        Text(
            text = budgetPacing.formattedPercentage,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            color = fillColor
        )
    }
}

@Composable
private fun resolveFillColor(status: BudgetPacingStatus): Color = when (status) {
    BudgetPacingStatus.ON_TRACK -> PassportTagDefaults.colors(PassportTagStyle.SUCCESS).containerColor
    BudgetPacingStatus.APPROACHING_LIMIT -> MaterialTheme.colorScheme.tertiary
    BudgetPacingStatus.OVER_BUDGET -> MaterialTheme.colorScheme.error
}
