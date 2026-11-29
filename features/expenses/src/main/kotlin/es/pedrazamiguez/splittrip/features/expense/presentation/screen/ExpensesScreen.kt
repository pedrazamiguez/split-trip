package es.pedrazamiguez.splittrip.features.expense.presentation.screen

import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import es.pedrazamiguez.splittrip.core.designsystem.extension.sharedElementAnimation
import es.pedrazamiguez.splittrip.core.designsystem.foundation.spacing
import es.pedrazamiguez.splittrip.core.designsystem.icon.TablerIcons
import es.pedrazamiguez.splittrip.core.designsystem.icon.outline.Edit
import es.pedrazamiguez.splittrip.core.designsystem.icon.outline.Receipt
import es.pedrazamiguez.splittrip.core.designsystem.icon.outline.ReceiptRefund
import es.pedrazamiguez.splittrip.core.designsystem.icon.outline.Refresh
import es.pedrazamiguez.splittrip.core.designsystem.icon.outline.Search
import es.pedrazamiguez.splittrip.core.designsystem.icon.outline.Trash
import es.pedrazamiguez.splittrip.core.designsystem.navigation.LocalBottomPadding
import es.pedrazamiguez.splittrip.core.designsystem.navigation.LocalTopPadding
import es.pedrazamiguez.splittrip.core.designsystem.navigation.SharedElementKeys
import es.pedrazamiguez.splittrip.core.designsystem.presentation.component.dialog.DestructiveConfirmationDialog
import es.pedrazamiguez.splittrip.core.designsystem.presentation.component.layout.BudgetPacingCard
import es.pedrazamiguez.splittrip.core.designsystem.presentation.component.layout.DeferredLoadingContainer
import es.pedrazamiguez.splittrip.core.designsystem.presentation.component.layout.EmptyStateView
import es.pedrazamiguez.splittrip.core.designsystem.presentation.component.layout.ShimmerLoadingList
import es.pedrazamiguez.splittrip.core.designsystem.presentation.component.scaffold.ScrollAwareHeaderContainer
import es.pedrazamiguez.splittrip.core.designsystem.presentation.component.scaffold.rememberScrollAwareHeaderState
import es.pedrazamiguez.splittrip.core.designsystem.presentation.component.sheet.ActionBottomSheet
import es.pedrazamiguez.splittrip.core.designsystem.presentation.component.sheet.SheetAction
import es.pedrazamiguez.splittrip.core.designsystem.transition.LocalAnimatedVisibilityScope
import es.pedrazamiguez.splittrip.core.designsystem.transition.LocalSharedTransitionScope
import es.pedrazamiguez.splittrip.features.expense.R
import es.pedrazamiguez.splittrip.features.expense.presentation.component.TrackScrollEffect
import es.pedrazamiguez.splittrip.features.expense.presentation.component.list.DateHeaderItem
import es.pedrazamiguez.splittrip.features.expense.presentation.component.list.ExpenseItem
import es.pedrazamiguez.splittrip.features.expense.presentation.component.list.ExpensesListHeader
import es.pedrazamiguez.splittrip.features.expense.presentation.model.ExpenseUiModel
import es.pedrazamiguez.splittrip.features.expense.presentation.viewmodel.action.ExpensesUiAction
import es.pedrazamiguez.splittrip.features.expense.presentation.viewmodel.state.ExpensesUiState
import kotlinx.coroutines.flow.Flow

@Suppress("LongMethod", "CyclomaticComplexMethod", "CognitiveComplexMethod")
@OptIn(ExperimentalSharedTransitionApi::class, ExperimentalFoundationApi::class)
@Composable
fun ExpensesScreen(
    uiState: ExpensesUiState = ExpensesUiState(),
    actions: Flow<ExpensesUiAction>? = null,
    onExpenseClicked: (String) -> Unit = { _ -> },
    onEditExpenseClick: (String) -> Unit = {},
    onScrollPositionChanged: (Int, Int) -> Unit = { _, _ -> },
    onDeleteExpense: (expenseId: String) -> Unit = {},
    onCancelExpense: (expenseId: String) -> Unit = {},
    onStopRecurrence: (expenseId: String) -> Unit = {},
    onSearchQueryChanged: (String) -> Unit = {}
) {
    val bottomPadding = LocalBottomPadding.current
    val topPadding = LocalTopPadding.current

    var selectedExpenseForMenu by remember { mutableStateOf<ExpenseUiModel?>(null) }
    var expenseToDelete by remember { mutableStateOf<ExpenseUiModel?>(null) }
    var expenseToCancel by remember { mutableStateOf<ExpenseUiModel?>(null) }
    var isSearchFocused by remember(uiState.groupId) { mutableStateOf(false) }

    val listState = rememberLazyListState()
    val headerState = rememberScrollAwareHeaderState()

    TrackScrollEffect(listState = listState, onScrollPositionChanged = onScrollPositionChanged)

    LaunchedEffect(actions) {
        actions?.collect { action ->
            when (action) {
                is ExpensesUiAction.ScrollToTop -> {
                    headerState.expand()
                    listState.animateScrollToItem(0)
                }
                else -> Unit
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        DeferredLoadingContainer(
            isLoading = uiState.isLoading,
            loadingContent = { ShimmerLoadingList(modifier = Modifier.padding(top = topPadding)) }
        ) {
            when {
                uiState.isGroupEmpty -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(
                                start = MaterialTheme.spacing.Default,
                                top = topPadding + MaterialTheme.spacing.Small,
                                end = MaterialTheme.spacing.Default,
                                bottom = bottomPadding
                            ),
                        verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.Medium)
                    ) {
                        uiState.budgetPacing?.let { budgetPacing ->
                            BudgetPacingCard(budgetPacing = budgetPacing)
                        }
                        EmptyStateView(
                            title = stringResource(R.string.expenses_not_found),
                            icon = TablerIcons.Outline.Receipt,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                else -> {
                    key(uiState.groupId) {
                        val sharedTransitionScope = LocalSharedTransitionScope.current
                        val animatedVisibilityScope = LocalAnimatedVisibilityScope.current
                        ScrollAwareHeaderContainer(
                            listState = listState,
                            headerState = headerState,
                            isPinned = isSearchFocused || uiState.isSearchResultEmpty,
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(top = topPadding),
                            header = {
                                ExpensesListHeader(
                                    formattedTotalSpent = uiState.formattedTotalSpent,
                                    formattedTotalScheduled = uiState.formattedTotalScheduled,
                                    visibleExpensesCount = uiState.visibleExpensesCount,
                                    isFiltered = uiState.isFiltered,
                                    searchQuery = uiState.searchQuery,
                                    onSearchQueryChanged = onSearchQueryChanged,
                                    onSearchFocusChanged = { isSearchFocused = it }
                                )
                            },
                            content = { headerHeight ->
                                if (uiState.isSearchResultEmpty) {
                                    EmptyStateView(
                                        title = stringResource(R.string.expenses_search_empty_title),
                                        description = stringResource(R.string.expenses_search_empty_description),
                                        icon = TablerIcons.Outline.Search,
                                        modifier = Modifier.padding(
                                            top = headerHeight,
                                            bottom = bottomPadding
                                        )
                                    )
                                } else {
                                    LazyColumn(
                                        state = listState,
                                        modifier = Modifier.fillMaxSize(),
                                        contentPadding = PaddingValues(
                                            start = MaterialTheme.spacing.Default,
                                            top = headerHeight,
                                            end = MaterialTheme.spacing.Default,
                                            bottom = MaterialTheme.spacing.Default + bottomPadding
                                        ),
                                        verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.Small)
                                    ) {
                                        uiState.budgetPacing?.let { budgetPacing ->
                                            item(
                                                key = "budget-pacing",
                                                contentType = "budget_pacing"
                                            ) {
                                                BudgetPacingCard(budgetPacing = budgetPacing)
                                            }
                                        }
                                        uiState.expenseGroups.forEach { dateGroup ->
                                            stickyHeader(
                                                key = "header-${dateGroup.dateText}",
                                                contentType = "date_header"
                                            ) {
                                                DateHeaderItem(
                                                    dateText = dateGroup.dateText,
                                                    formattedDayTotal = dateGroup.formattedDayTotal,
                                                    formattedDayScheduled = dateGroup.formattedDayScheduled
                                                )
                                            }

                                            items(
                                                items = dateGroup.expenses,
                                                key = { it.id },
                                                contentType = { "expense_item" }
                                            ) { expense ->
                                                ExpenseItem(
                                                    expenseUiModel = expense,
                                                    modifier = Modifier.animateItem(),
                                                    innerModifier = Modifier.sharedElementAnimation(
                                                        key = SharedElementKeys.expenseCard(expense.id),
                                                        sharedTransitionScope = sharedTransitionScope,
                                                        animatedVisibilityScope = animatedVisibilityScope
                                                    ),
                                                    onClick = onExpenseClicked,
                                                    onLongClick = {
                                                        if (!uiState.isGroupArchived) {
                                                            selectedExpenseForMenu = expense
                                                        }
                                                    }
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        )
                    }
                }
            }
        }
    }

    selectedExpenseForMenu?.let { expense ->
        val actions = buildList {
            add(
                SheetAction(
                    text = stringResource(R.string.action_edit_expense),
                    icon = TablerIcons.Outline.Edit,
                    onClick = {
                        onEditExpenseClick(expense.id)
                        selectedExpenseForMenu = null
                    }
                )
            )
            if (expense.isRefundable && !expense.isCancelled) {
                add(
                    SheetAction(
                        text = stringResource(R.string.expense_detail_cancel_refund),
                        icon = TablerIcons.Outline.ReceiptRefund,
                        onClick = {
                            expenseToCancel = expense
                            selectedExpenseForMenu = null
                        }
                    )
                )
            }
            if (expense.canStopRecurrence) {
                add(
                    SheetAction(
                        text = stringResource(R.string.expense_stop_recurrence_action),
                        icon = TablerIcons.Outline.Refresh,
                        onClick = {
                            onStopRecurrence(expense.id)
                            selectedExpenseForMenu = null
                        }
                    )
                )
            }
            add(
                SheetAction(
                    text = stringResource(R.string.action_delete_expense),
                    icon = TablerIcons.Outline.Trash,
                    onClick = {
                        expenseToDelete = expense
                        selectedExpenseForMenu = null
                    },
                    isDestructive = true
                )
            )
        }
        ActionBottomSheet(
            title = stringResource(R.string.expense_actions_title, expense.title),
            icon = TablerIcons.Outline.Receipt,
            actions = actions,
            onDismiss = { selectedExpenseForMenu = null }
        )
    }

    expenseToDelete?.let { expense ->
        DestructiveConfirmationDialog(
            title = stringResource(R.string.expense_delete_title),
            text = stringResource(R.string.expense_delete_warning, expense.title),
            onDismiss = { expenseToDelete = null },
            onConfirm = {
                onDeleteExpense(expense.id)
                expenseToDelete = null
            }
        )
    }

    expenseToCancel?.let { expense ->
        DestructiveConfirmationDialog(
            title = stringResource(R.string.expense_cancel_dialog_title),
            text = stringResource(R.string.expense_cancel_dialog_message),
            confirmLabel = stringResource(R.string.expense_cancel_dialog_confirm),
            onDismiss = { expenseToCancel = null },
            onConfirm = {
                onCancelExpense(expense.id)
                expenseToCancel = null
            }
        )
    }
}
