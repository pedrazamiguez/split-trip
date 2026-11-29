package es.pedrazamiguez.splittrip.features.group.presentation.screen

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import es.pedrazamiguez.splittrip.core.designsystem.foundation.spacing
import es.pedrazamiguez.splittrip.core.designsystem.icon.TablerIcons
import es.pedrazamiguez.splittrip.core.designsystem.icon.outline.UsersGroup
import es.pedrazamiguez.splittrip.core.designsystem.navigation.LocalBottomPadding
import es.pedrazamiguez.splittrip.core.designsystem.navigation.LocalTopPadding
import es.pedrazamiguez.splittrip.core.designsystem.presentation.component.dialog.DestructiveConfirmationDialog
import es.pedrazamiguez.splittrip.core.designsystem.presentation.component.layout.DeferredLoadingContainer
import es.pedrazamiguez.splittrip.core.designsystem.presentation.component.layout.EmptyStateView
import es.pedrazamiguez.splittrip.core.designsystem.presentation.component.layout.ShimmerLoadingList
import es.pedrazamiguez.splittrip.domain.enums.GroupStatus
import es.pedrazamiguez.splittrip.features.group.R
import es.pedrazamiguez.splittrip.features.group.presentation.component.GroupBudgetEditBottomSheet
import es.pedrazamiguez.splittrip.features.group.presentation.component.SelectedGroupCoverImage
import es.pedrazamiguez.splittrip.features.group.presentation.component.detail.GroupDetailActionsSection
import es.pedrazamiguez.splittrip.features.group.presentation.component.detail.GroupDetailInfoSection
import es.pedrazamiguez.splittrip.features.group.presentation.component.detail.GroupDetailMembersSection
import es.pedrazamiguez.splittrip.features.group.presentation.component.detail.GroupDetailSubunitCard
import es.pedrazamiguez.splittrip.features.group.presentation.component.leave.GroupLeaveWizardSheet
import es.pedrazamiguez.splittrip.features.group.presentation.viewmodel.event.GroupDetailUiEvent
import es.pedrazamiguez.splittrip.features.group.presentation.viewmodel.state.GroupDetailUiState

private val CONTENT_HORIZONTAL_PADDING = 16.dp
private val SECTION_VERTICAL_SPACING = 16.dp

@Suppress("LongMethod", "CognitiveComplexMethod", "CyclomaticComplexMethod")
@Composable
fun GroupDetailScreen(
    uiState: GroupDetailUiState = GroupDetailUiState(),
    isActiveGroup: Boolean = false,
    onSelectGroup: () -> Unit = {},
    onManageSubunits: () -> Unit = {},
    onEvent: (GroupDetailUiEvent) -> Unit = {}
) {
    val topPadding = LocalTopPadding.current
    val bottomPadding = LocalBottomPadding.current

    DeferredLoadingContainer(
        isLoading = uiState.isLoading,
        loadingContent = { ShimmerLoadingList(modifier = Modifier.padding(top = topPadding)) }
    ) {
        when {
            uiState.hasError || uiState.group == null -> {
                EmptyStateView(
                    title = stringResource(R.string.group_detail_error_loading),
                    icon = TablerIcons.Outline.UsersGroup,
                    modifier = Modifier.padding(
                        top = topPadding,
                        bottom = bottomPadding
                    )
                )
            }
            else -> {
                val group = uiState.group

                if (uiState.showDeleteConfirmation) {
                    DestructiveConfirmationDialog(
                        title = stringResource(R.string.group_delete_title),
                        text = stringResource(R.string.group_delete_warning, group.name),
                        onConfirm = { onEvent(GroupDetailUiEvent.DeleteConfirmed) },
                        onDismiss = { onEvent(GroupDetailUiEvent.DeleteCancelled) }
                    )
                }

                if (uiState.leaveWizardState.showSheet) {
                    GroupLeaveWizardSheet(
                        groupName = group.name,
                        leaveWizardState = uiState.leaveWizardState,
                        onNextClicked = { onEvent(GroupDetailUiEvent.WizardNextClicked) },
                        onBackClicked = { onEvent(GroupDetailUiEvent.WizardBackClicked) },
                        onDismissRequest = { onEvent(GroupDetailUiEvent.WizardCancelled) },
                        onConfirmLeave = { onEvent(GroupDetailUiEvent.LeaveConfirmed) },
                        onGoToSettlementsClicked = {
                            onEvent(GroupDetailUiEvent.NavigateToYourBalanceClicked)
                        }
                    )
                }

                GroupBudgetEditBottomSheet(
                    state = uiState.budgetEditState,
                    onAmountChanged = { onEvent(GroupDetailUiEvent.BudgetAmountChanged(it)) },
                    onCycleSelected = { onEvent(GroupDetailUiEvent.BudgetCycleSelected(it)) },
                    onSave = { onEvent(GroupDetailUiEvent.SaveBudgetClicked) },
                    onClearBudget = { onEvent(GroupDetailUiEvent.ClearBudgetClicked) },
                    onDismiss = { onEvent(GroupDetailUiEvent.DismissBudgetSheet) }
                )

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                ) {
                    Spacer(modifier = Modifier.height(topPadding))

                    SelectedGroupCoverImage(
                        imageUrl = group.imageUrl,
                        groupName = group.name,
                        status = group.status,
                        showBadge = isActiveGroup || group.status == GroupStatus.ARCHIVED
                    )

                    Spacer(modifier = Modifier.height(MaterialTheme.spacing.Default))

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = CONTENT_HORIZONTAL_PADDING),
                        verticalArrangement = Arrangement.spacedBy(SECTION_VERTICAL_SPACING)
                    ) {
                        GroupDetailInfoSection(
                            group = group,
                            currencyRates = uiState.currencyRates,
                            onConfigureBudget = if (group.status == GroupStatus.ACTIVE) {
                                { onEvent(GroupDetailUiEvent.ConfigureBudgetClicked) }
                            } else {
                                null
                            }
                        )

                        GroupDetailSubunitCard(
                            subunitsCount = uiState.subunitsCount,
                            onManageSubunits = onManageSubunits
                        )

                        if (group.members.isNotEmpty()) {
                            GroupDetailMembersSection(members = group.members)
                        }

                        GroupDetailActionsSection(
                            isActiveGroup = isActiveGroup,
                            isOnlyGroup = uiState.isOnlyGroup,
                            isUserAdmin = uiState.isUserAdmin,
                            isLeaving = uiState.isLeaving,
                            status = group.status,
                            onSelectGroup = onSelectGroup,
                            onArchiveGroup = { onEvent(GroupDetailUiEvent.ArchiveClicked) },
                            onLeaveGroup = { onEvent(GroupDetailUiEvent.LeaveClicked) }
                        )

                        Spacer(modifier = Modifier.height(MaterialTheme.spacing.ExtraLarge + bottomPadding))
                    }
                }
            }
        }
    }
}
