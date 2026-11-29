package es.pedrazamiguez.splittrip.core.designsystem.preview.layout

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import es.pedrazamiguez.splittrip.core.designsystem.presentation.component.layout.BudgetPacingCard
import es.pedrazamiguez.splittrip.core.designsystem.presentation.formatter.FormattingHelper
import es.pedrazamiguez.splittrip.core.designsystem.presentation.mapper.BudgetPacingUiMapper
import es.pedrazamiguez.splittrip.core.designsystem.presentation.model.BudgetPacingUiModel
import es.pedrazamiguez.splittrip.core.designsystem.preview.MappedPreview
import es.pedrazamiguez.splittrip.core.designsystem.preview.PreviewComplete
import es.pedrazamiguez.splittrip.domain.enums.BudgetCycle
import es.pedrazamiguez.splittrip.domain.enums.BudgetPacingStatus
import es.pedrazamiguez.splittrip.domain.model.GroupBudgetProgress
import java.math.BigDecimal
import java.time.YearMonth

@PreviewComplete
@Composable
private fun BudgetPacingCardStatesPreview() {
    val sampleStates = listOf(
        GroupBudgetProgress(
            budgetCycle = BudgetCycle.TOTAL_TRIP,
            currency = "EUR",
            targetAmount = BigDecimal("1000.00"),
            targetAmountCents = 100_000L,
            consumedAmountCents = 45_000L,
            remainingAmountCents = 55_000L,
            overBudgetAmountCents = 0L,
            consumedPercentage = BigDecimal("45.00"),
            progressRatio = BigDecimal("0.4500"),
            status = BudgetPacingStatus.ON_TRACK
        ),
        GroupBudgetProgress(
            budgetCycle = BudgetCycle.MONTHLY,
            currency = "EUR",
            targetAmount = BigDecimal("1000.00"),
            targetAmountCents = 100_000L,
            consumedAmountCents = 85_000L,
            remainingAmountCents = 15_000L,
            overBudgetAmountCents = 0L,
            consumedPercentage = BigDecimal("85.00"),
            progressRatio = BigDecimal("0.8500"),
            status = BudgetPacingStatus.APPROACHING_LIMIT,
            targetYearMonth = YearMonth.of(2026, 11)
        ),
        GroupBudgetProgress(
            budgetCycle = BudgetCycle.MONTHLY,
            currency = "EUR",
            targetAmount = BigDecimal("1000.00"),
            targetAmountCents = 100_000L,
            consumedAmountCents = 112_000L,
            remainingAmountCents = 0L,
            overBudgetAmountCents = 12_000L,
            consumedPercentage = BigDecimal("112.00"),
            progressRatio = BigDecimal("1.0000"),
            status = BudgetPacingStatus.OVER_BUDGET,
            targetYearMonth = YearMonth.of(2026, 11)
        )
    )

    MappedPreview<List<GroupBudgetProgress>, List<BudgetPacingUiModel>, BudgetPacingUiMapper>(
        domain = sampleStates,
        mapper = { localeProvider, resourceProvider ->
            BudgetPacingUiMapper(
                formattingHelper = FormattingHelper(localeProvider),
                resourceProvider = resourceProvider
            )
        },
        transform = { mapper, items -> items.mapNotNull { mapper.map(it) } }
    ) { uiModels ->
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            uiModels.forEach { uiModel ->
                BudgetPacingCard(budgetPacing = uiModel)
            }
            uiModels.getOrNull(1)?.let { approachingModel ->
                BudgetPacingCard(
                    budgetPacing = approachingModel,
                    compact = true
                )
            }
        }
    }
}
