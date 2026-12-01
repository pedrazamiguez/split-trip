package es.pedrazamiguez.splittrip.features.group.presentation.viewmodel.handler

import es.pedrazamiguez.splittrip.core.common.presentation.UiText
import es.pedrazamiguez.splittrip.domain.enums.BudgetCycle
import es.pedrazamiguez.splittrip.features.group.presentation.model.GroupBudgetEditUiState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.StateFlow

/**
 * Event handler for configuring or clearing a group's budget from a quick-edit bottom sheet.
 */
interface GroupBudgetEditEventHandler {
    val budgetEditState: StateFlow<GroupBudgetEditUiState>

    fun bind(
        scope: CoroutineScope,
        onSaveSuccess: suspend (UiText) -> Unit,
        onError: suspend (UiText) -> Unit
    )

    fun openForGroup(groupId: String)
    fun onAmountChanged(input: String)
    fun onCycleSelected(cycle: BudgetCycle)
    fun onSave()
    fun onClearBudget()
    fun onDismiss()
}
