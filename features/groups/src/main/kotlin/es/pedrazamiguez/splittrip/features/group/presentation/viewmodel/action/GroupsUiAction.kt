package es.pedrazamiguez.splittrip.features.group.presentation.viewmodel.action

import es.pedrazamiguez.splittrip.core.common.presentation.UiText

sealed interface GroupsUiAction {
    val message: UiText
    data class ShowLoadError(override val message: UiText) : GroupsUiAction
    data class ShowDeleteSuccess(override val message: UiText) : GroupsUiAction
    data class ShowDeleteError(override val message: UiText) : GroupsUiAction
    data class ShowArchiveSuccess(override val message: UiText) : GroupsUiAction
    data class ShowArchiveError(override val message: UiText) : GroupsUiAction
    data class ShowLeaveSuccess(override val message: UiText) : GroupsUiAction
    data class ShowLeaveError(override val message: UiText) : GroupsUiAction
    data class ShowBudgetUpdateSuccess(override val message: UiText) : GroupsUiAction
    data class ShowBudgetUpdateError(override val message: UiText) : GroupsUiAction
    data object NavigateToYourBalance : GroupsUiAction {
        override val message: UiText = UiText.DynamicString("")
    }
}
