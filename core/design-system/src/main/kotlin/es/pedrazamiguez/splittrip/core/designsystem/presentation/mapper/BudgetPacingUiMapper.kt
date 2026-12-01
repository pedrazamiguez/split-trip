package es.pedrazamiguez.splittrip.core.designsystem.presentation.mapper

import es.pedrazamiguez.splittrip.core.common.provider.ResourceProvider
import es.pedrazamiguez.splittrip.core.designsystem.R
import es.pedrazamiguez.splittrip.core.designsystem.presentation.component.chip.PassportTagStyle
import es.pedrazamiguez.splittrip.core.designsystem.presentation.formatter.FormattingHelper
import es.pedrazamiguez.splittrip.core.designsystem.presentation.model.BudgetPacingUiModel
import es.pedrazamiguez.splittrip.domain.enums.BudgetCycle
import es.pedrazamiguez.splittrip.domain.enums.BudgetPacingStatus
import es.pedrazamiguez.splittrip.domain.model.GroupBudgetProgress

class BudgetPacingUiMapper(
    private val formattingHelper: FormattingHelper,
    private val resourceProvider: ResourceProvider
) {

    fun map(progress: GroupBudgetProgress?): BudgetPacingUiModel? {
        if (progress == null) return null

        val formattedConsumedAmount = formattingHelper.formatCentsWithCurrency(
            cents = progress.consumedAmountCents,
            currencyCode = progress.currency
        )
        val formattedTargetAmount = formattingHelper.formatCentsWithCurrency(
            cents = progress.targetAmountCents,
            currencyCode = progress.currency
        )
        val formattedConsumedOfTarget = resourceProvider.getString(
            R.string.budget_pacing_consumed_of_target,
            formattedConsumedAmount,
            formattedTargetAmount
        )
        val formattedPercentage = resourceProvider.getString(
            R.string.budget_pacing_percentage,
            formattingHelper.formatPercentageForDisplay(progress.consumedPercentage)
        )
        val cycleTitle = resolveCycleTitle(progress)
        val statusTagStyle = resolveStatusTagStyle(progress.status)
        val statusBadgeText = resolveStatusBadgeText(progress.status)
        val supportingStatusText = resolveSupportingStatusText(progress)

        return BudgetPacingUiModel(
            budgetCycle = progress.budgetCycle,
            status = progress.status,
            cycleTitle = cycleTitle,
            statusBadgeText = statusBadgeText,
            statusTagStyle = statusTagStyle,
            formattedConsumedAmount = formattedConsumedAmount,
            formattedTargetAmount = formattedTargetAmount,
            formattedConsumedOfTarget = formattedConsumedOfTarget,
            formattedPercentage = formattedPercentage,
            supportingStatusText = supportingStatusText,
            progress = progress.progressRatio.toFloat().coerceIn(0f, 1f)
        )
    }

    private fun resolveCycleTitle(progress: GroupBudgetProgress): String = when (progress.budgetCycle) {
        BudgetCycle.TOTAL_TRIP -> resourceProvider.getString(R.string.budget_pacing_cycle_total_title)
        BudgetCycle.MONTHLY -> {
            val yearMonth = progress.targetYearMonth
            if (yearMonth != null) {
                val monthLabel = formattingHelper.formatMediumDate(yearMonth.atDay(1))
                resourceProvider.getString(R.string.budget_pacing_cycle_monthly_with_month_title, monthLabel)
            } else {
                resourceProvider.getString(R.string.budget_pacing_cycle_monthly_title)
            }
        }
    }

    private fun resolveStatusTagStyle(status: BudgetPacingStatus): PassportTagStyle = when (status) {
        BudgetPacingStatus.ON_TRACK -> PassportTagStyle.SUCCESS
        BudgetPacingStatus.APPROACHING_LIMIT -> PassportTagStyle.WARNING
        BudgetPacingStatus.OVER_BUDGET -> PassportTagStyle.ERROR
    }

    private fun resolveStatusBadgeText(status: BudgetPacingStatus): String = when (status) {
        BudgetPacingStatus.ON_TRACK -> resourceProvider.getString(R.string.budget_pacing_status_on_track)
        BudgetPacingStatus.APPROACHING_LIMIT ->
            resourceProvider.getString(R.string.budget_pacing_status_approaching_limit)
        BudgetPacingStatus.OVER_BUDGET -> resourceProvider.getString(R.string.budget_pacing_status_over_budget)
    }

    private fun resolveSupportingStatusText(progress: GroupBudgetProgress): String = when (progress.status) {
        BudgetPacingStatus.ON_TRACK,
        BudgetPacingStatus.APPROACHING_LIMIT -> {
            val remainingFormatted = formattingHelper.formatCentsWithCurrency(
                cents = progress.remainingAmountCents,
                currencyCode = progress.currency
            )
            resourceProvider.getString(R.string.budget_pacing_remaining, remainingFormatted)
        }
        BudgetPacingStatus.OVER_BUDGET -> {
            if (progress.overBudgetAmountCents == 0L) {
                resourceProvider.getString(R.string.budget_pacing_limit_reached)
            } else {
                val overFormatted = formattingHelper.formatCentsWithCurrency(
                    cents = progress.overBudgetAmountCents,
                    currencyCode = progress.currency
                )
                resourceProvider.getString(R.string.budget_pacing_over_by, overFormatted)
            }
        }
    }
}
