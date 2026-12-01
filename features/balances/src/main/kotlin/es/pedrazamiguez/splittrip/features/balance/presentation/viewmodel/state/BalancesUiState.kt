package es.pedrazamiguez.splittrip.features.balance.presentation.viewmodel.state

import es.pedrazamiguez.splittrip.core.designsystem.presentation.model.BudgetPacingUiModel
import es.pedrazamiguez.splittrip.features.balance.presentation.model.ActivityItemUiModel
import es.pedrazamiguez.splittrip.features.balance.presentation.model.CashWithdrawalUiModel
import es.pedrazamiguez.splittrip.features.balance.presentation.model.ContributionUiModel
import es.pedrazamiguez.splittrip.features.balance.presentation.model.GroupPocketBalanceUiModel
import es.pedrazamiguez.splittrip.features.balance.presentation.model.MemberBalanceUiModel
import es.pedrazamiguez.splittrip.features.balance.presentation.model.MetricScopeBreakdownUiModel
import es.pedrazamiguez.splittrip.features.balance.presentation.model.SettlementUiModel
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf

data class BalancesUiState(
    val isLoading: Boolean = true,
    val groupId: String? = null,
    val pocketBalance: GroupPocketBalanceUiModel = GroupPocketBalanceUiModel(),
    val contributions: ImmutableList<ContributionUiModel> = persistentListOf(),
    val cashWithdrawals: ImmutableList<CashWithdrawalUiModel> = persistentListOf(),
    val memberBalances: ImmutableList<MemberBalanceUiModel> = persistentListOf(),
    val activityItems: ImmutableList<ActivityItemUiModel> = persistentListOf(),
    val extrasBreakdown: ImmutableList<MetricScopeBreakdownUiModel> = persistentListOf(),
    val scheduledBreakdown: ImmutableList<MetricScopeBreakdownUiModel> = persistentListOf(),
    val refundableBreakdown: ImmutableList<MetricScopeBreakdownUiModel> = persistentListOf(),
    val shouldAnimateBalance: Boolean = false,
    val previousBalance: String = "",
    val balanceRollingUp: Boolean = true,
    /** Item pending deletion — drives `ActionBottomSheet` and `DestructiveConfirmationDialog` visibility. */
    val contributionActionsTarget: ContributionUiModel? = null,
    /** Item pending deletion — drives `ActionBottomSheet` and `DestructiveConfirmationDialog` visibility. */
    val withdrawalToDelete: CashWithdrawalUiModel? = null,
    val isGroupArchived: Boolean = false,
    val settlements: ImmutableList<SettlementUiModel> = persistentListOf(),
    val budgetPacing: BudgetPacingUiModel? = null,
    val exportSheetState: TripReportExportSheetState = TripReportExportSheetState()
)
