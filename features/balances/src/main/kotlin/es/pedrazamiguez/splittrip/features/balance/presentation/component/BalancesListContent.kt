package es.pedrazamiguez.splittrip.features.balance.presentation.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import es.pedrazamiguez.splittrip.core.designsystem.foundation.spacing
import es.pedrazamiguez.splittrip.core.designsystem.presentation.component.layout.BudgetPacingCard
import es.pedrazamiguez.splittrip.core.designsystem.presentation.component.text.SectionHeadingText
import es.pedrazamiguez.splittrip.features.balance.R
import es.pedrazamiguez.splittrip.features.balance.presentation.model.ActivityItemUiModel
import es.pedrazamiguez.splittrip.features.balance.presentation.model.BalanceMetricType
import es.pedrazamiguez.splittrip.features.balance.presentation.model.MemberBalanceUiModel
import es.pedrazamiguez.splittrip.features.balance.presentation.viewmodel.event.BalancesUiEvent
import es.pedrazamiguez.splittrip.features.balance.presentation.viewmodel.state.BalancesUiState
import kotlinx.collections.immutable.ImmutableList

@Suppress("LongParameterList")
@Composable
internal fun BalancesListContent(
    modifier: Modifier = Modifier,
    uiState: BalancesUiState,
    topPadding: Dp,
    bottomPadding: Dp,
    onEvent: (BalancesUiEvent) -> Unit,
    onNavigateToContribution: () -> Unit,
    onNavigateToContributionDetail: (String) -> Unit,
    onNavigateToWithdrawal: () -> Unit,
    onShowMetricInfo: (BalanceMetricType) -> Unit = {}
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = MaterialTheme.spacing.Default,
            top = MaterialTheme.spacing.Default + topPadding,
            end = MaterialTheme.spacing.Default,
            bottom = MaterialTheme.spacing.Default + bottomPadding
        ),
        verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.Medium)
    ) {
        item {
            GroupPocketBalanceCard(
                balance = uiState.pocketBalance,
                shouldAnimateBalance = uiState.shouldAnimateBalance,
                previousBalance = uiState.previousBalance,
                balanceRollingUp = uiState.balanceRollingUp,
                isGroupArchived = uiState.isGroupArchived,
                onBalanceAnimationComplete = { onEvent(BalancesUiEvent.BalanceAnimationComplete) },
                onAddMoney = onNavigateToContribution,
                onWithdrawCash = onNavigateToWithdrawal,
                onShowMetricInfo = onShowMetricInfo
            )
        }
        uiState.budgetPacing?.let { budgetPacing ->
            item(key = "budget-pacing") {
                BudgetPacingCard(budgetPacing = budgetPacing)
            }
        }
        memberBalancesSection(uiState.memberBalances)
        activitySection(
            activityItems = uiState.activityItems,
            isGroupArchived = uiState.isGroupArchived,
            onEvent = onEvent,
            onNavigateToContributionDetail = onNavigateToContributionDetail
        )
    }
}

private fun LazyListScope.memberBalancesSection(memberBalances: ImmutableList<MemberBalanceUiModel>) {
    if (memberBalances.isEmpty()) return
    item {
        SectionHeadingText(
            text = stringResource(R.string.balances_member_balances_title),
            modifier = Modifier.padding(top = MaterialTheme.spacing.Small)
        )
    }
    items(items = memberBalances, key = { "mb-${it.userId}" }) { memberBalance ->
        MemberBalanceItem(memberBalance = memberBalance)
    }
}

private fun LazyListScope.activitySection(
    activityItems: ImmutableList<ActivityItemUiModel>,
    isGroupArchived: Boolean,
    onEvent: (BalancesUiEvent) -> Unit,
    onNavigateToContributionDetail: (String) -> Unit
) {
    if (activityItems.isEmpty()) return
    item {
        SectionHeadingText(
            text = stringResource(R.string.balances_history_title),
            modifier = Modifier.padding(top = MaterialTheme.spacing.Small)
        )
    }
    items(
        items = activityItems,
        key = { item ->
            when (item) {
                is ActivityItemUiModel.ContributionItem -> "c-${item.contribution.id}"
                is ActivityItemUiModel.CashWithdrawalItem -> "cw-${item.withdrawal.id}"
            }
        }
    ) { item ->
        when (item) {
            is ActivityItemUiModel.ContributionItem -> ContributionHistoryItem(
                contribution = item.contribution,
                onClick = { onNavigateToContributionDetail(item.contribution.id) },
                onLongClick = if (!item.contribution.isLinkedContribution &&
                    !item.contribution.isSettlementContribution &&
                    !isGroupArchived
                ) {
                    { onEvent(BalancesUiEvent.ContributionActionsRequested(item.contribution)) }
                } else {
                    null
                }
            )
            is ActivityItemUiModel.CashWithdrawalItem -> CashWithdrawalHistoryItem(
                withdrawal = item.withdrawal,
                onLongClick = if (!isGroupArchived) {
                    { onEvent(BalancesUiEvent.DeleteWithdrawalRequested(item.withdrawal)) }
                } else {
                    null
                }
            )
        }
    }
}
