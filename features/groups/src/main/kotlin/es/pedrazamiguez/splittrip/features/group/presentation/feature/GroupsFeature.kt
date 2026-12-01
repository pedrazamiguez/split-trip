package es.pedrazamiguez.splittrip.features.group.presentation.feature

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import es.pedrazamiguez.splittrip.core.common.presentation.asString
import es.pedrazamiguez.splittrip.core.designsystem.navigation.LocalRootNavController
import es.pedrazamiguez.splittrip.core.designsystem.navigation.LocalTabNavController
import es.pedrazamiguez.splittrip.core.designsystem.navigation.Routes
import es.pedrazamiguez.splittrip.core.designsystem.presentation.notification.LocalTopPillController
import es.pedrazamiguez.splittrip.core.designsystem.presentation.notification.TopPillStyle
import es.pedrazamiguez.splittrip.core.designsystem.presentation.viewmodel.SharedViewModel
import es.pedrazamiguez.splittrip.features.group.presentation.screen.GroupsScreen
import es.pedrazamiguez.splittrip.features.group.presentation.viewmodel.GroupsViewModel
import es.pedrazamiguez.splittrip.features.group.presentation.viewmodel.action.GroupsUiAction
import es.pedrazamiguez.splittrip.features.group.presentation.viewmodel.event.GroupsUiEvent
import kotlinx.coroutines.flow.collectLatest
import org.koin.androidx.compose.koinViewModel

@Suppress("LongMethod")
@Composable
fun GroupsFeature(
    groupsViewModel: GroupsViewModel = koinViewModel<GroupsViewModel>(),
    sharedViewModel: SharedViewModel = koinViewModel(
        viewModelStoreOwner = LocalContext.current as ViewModelStoreOwner
    )
) {
    val navController = LocalTabNavController.current
    val rootNavController = LocalRootNavController.current
    val pillController = LocalTopPillController.current
    val context = LocalContext.current

    val uiState by groupsViewModel.uiState.collectAsStateWithLifecycle()
    val selectedGroupId by sharedViewModel.selectedGroupId.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        groupsViewModel.onEvent(GroupsUiEvent.LoadGroups)
    }

    // Auto-select the first/only group when there is exactly 1 group and none is selected
    LaunchedEffect(uiState.isLoading, uiState.groups, selectedGroupId) {
        if (!uiState.isLoading && uiState.groups.size == 1 && selectedGroupId == null) {
            val soleGroup = uiState.groups.first()
            sharedViewModel.selectGroup(soleGroup.id, soleGroup.name, soleGroup.currency)
        }
    }

    // Collect and handle UiActions
    LaunchedEffect(Unit) {
        groupsViewModel.actions.collectLatest { action ->
            when (action) {
                is GroupsUiAction.ShowDeleteSuccess,
                is GroupsUiAction.ShowArchiveSuccess,
                is GroupsUiAction.ShowLeaveSuccess,
                is GroupsUiAction.ShowBudgetUpdateSuccess -> pillController.showPill(
                    message = action.message.asString(context),
                    style = TopPillStyle.SUCCESS
                )
                is GroupsUiAction.ShowLoadError,
                is GroupsUiAction.ShowDeleteError,
                is GroupsUiAction.ShowArchiveError,
                is GroupsUiAction.ShowLeaveError,
                is GroupsUiAction.ShowBudgetUpdateError -> pillController.showPill(
                    message = action.message.asString(context),
                    style = TopPillStyle.ERROR
                )
                GroupsUiAction.NavigateToYourBalance -> navController.navigate(Routes.YOUR_BALANCE)
            }
        }
    }

    GroupsScreen(
        uiState = uiState,
        selectedGroupId = selectedGroupId,
        onUpgradeClicked = {
            rootNavController.navigate(Routes.SETTINGS_ACCOUNT_STATUS)
        },
        onGroupClicked = { groupId, _, _ ->
            navController.navigate(Routes.groupDetailRoute(groupId))
        },
        onSelectGroup = { groupId, groupName, currency ->
            if (groupId != selectedGroupId) {
                groupsViewModel.onEvent(GroupsUiEvent.SelectGroup(groupId))
                sharedViewModel.selectGroup(groupId, groupName, currency)
            } else {
                sharedViewModel.selectGroup(null, null, null)
            }
        },
        onScrollPositionChanged = { index, offset ->
            groupsViewModel.onEvent(
                GroupsUiEvent.ScrollPositionChanged(index, offset)
            )
        },
        onDeleteGroup = { groupId ->
            // Clear selection if deleting the currently selected group
            if (groupId == selectedGroupId) {
                sharedViewModel.selectGroup(null, null, null)
            }
            groupsViewModel.onEvent(GroupsUiEvent.DeleteGroup(groupId))
        },
        onEditGroup = { groupId ->
            navController.navigate(Routes.editGroupRoute(groupId))
        },
        onConfigureBudget = { groupId ->
            groupsViewModel.onEvent(GroupsUiEvent.ConfigureBudget(groupId))
        },
        onBudgetAmountChanged = { input ->
            groupsViewModel.onEvent(GroupsUiEvent.BudgetAmountChanged(input))
        },
        onBudgetCycleSelected = { cycle ->
            groupsViewModel.onEvent(GroupsUiEvent.BudgetCycleSelected(cycle))
        },
        onSaveBudget = {
            groupsViewModel.onEvent(GroupsUiEvent.SaveBudget)
        },
        onClearBudget = {
            groupsViewModel.onEvent(GroupsUiEvent.ClearBudget)
        },
        onDismissBudgetSheet = {
            groupsViewModel.onEvent(GroupsUiEvent.DismissBudgetSheet)
        },
        onManageSubunits = { groupId ->
            navController.navigate(Routes.manageSubunitsRoute(groupId))
        },
        onArchiveGroup = { groupId ->
            navController.navigate(Routes.groupSettlementOverviewRoute(groupId))
        },
        onLeaveGroup = { groupsViewModel.onEvent(GroupsUiEvent.LeaveGroup(it)) },
        onWizardNextClicked = { groupsViewModel.onEvent(GroupsUiEvent.WizardNextClicked(it)) },
        onWizardBackClicked = { groupsViewModel.onEvent(GroupsUiEvent.WizardBackClicked) },
        onWizardCancelled = { groupsViewModel.onEvent(GroupsUiEvent.WizardCancelled) },
        onConfirmLeave = { groupsViewModel.onEvent(GroupsUiEvent.LeaveConfirmed(it)) },
        onNavigateToYourBalance = { groupsViewModel.onEvent(GroupsUiEvent.NavigateToYourBalanceClicked) }
    )
}
