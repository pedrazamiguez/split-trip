package es.pedrazamiguez.splittrip.features.settings.presentation.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import es.pedrazamiguez.splittrip.features.settings.presentation.viewmodel.action.AccountStatusUiAction
import es.pedrazamiguez.splittrip.features.settings.presentation.viewmodel.event.AccountStatusUiEvent
import es.pedrazamiguez.splittrip.features.settings.presentation.viewmodel.handler.AccountDeletionEventHandler
import es.pedrazamiguez.splittrip.features.settings.presentation.viewmodel.handler.AccountStatusEventHandler
import es.pedrazamiguez.splittrip.features.settings.presentation.viewmodel.state.AccountStatusUiState
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * ViewModel for the Account Status screen.
 *
 * Delegates all event processing to [AccountStatusEventHandler] to maintain a clean,
 * single-responsibility controller.
 */
class AccountStatusViewModel(
    private val accountStatusEventHandler: AccountStatusEventHandler,
    private val accountDeletionEventHandler: AccountDeletionEventHandler
) : ViewModel() {

    private val _uiState = MutableStateFlow(AccountStatusUiState())
    val uiState: StateFlow<AccountStatusUiState> = _uiState.asStateFlow()

    private val _actions = MutableSharedFlow<AccountStatusUiAction>()
    val actions: SharedFlow<AccountStatusUiAction> = _actions.asSharedFlow()

    init {
        accountStatusEventHandler.bind(_uiState, _actions, viewModelScope)
        accountDeletionEventHandler.bind(_uiState, _actions, viewModelScope)
        accountStatusEventHandler.loadAccountStatus()
    }

    fun onEvent(event: AccountStatusUiEvent) {
        when (event) {
            AccountStatusUiEvent.LoadAccountStatus ->
                accountStatusEventHandler.loadAccountStatus()

            is AccountStatusUiEvent.LinkGoogle ->
                accountStatusEventHandler.handleLinkGoogle(event.idToken)

            is AccountStatusUiEvent.UnlinkProvider ->
                accountStatusEventHandler.handleUnlinkProvider(event.providerType)

            AccountStatusUiEvent.ShowLinkEmailSheet,
            AccountStatusUiEvent.DismissLinkEmailSheet,
            is AccountStatusUiEvent.LinkEmailChanged,
            is AccountStatusUiEvent.LinkPasswordChanged,
            is AccountStatusUiEvent.LinkConfirmPasswordChanged,
            AccountStatusUiEvent.SubmitLinkEmailPassword ->
                handleLinkEmailEvent(event)

            AccountStatusUiEvent.ShowDeleteAccountDialog,
            AccountStatusUiEvent.DismissDeleteAccountDialog,
            AccountStatusUiEvent.ConfirmDeleteAccount,
            AccountStatusUiEvent.DismissReauthenticateSheet,
            is AccountStatusUiEvent.ReauthPasswordChanged,
            AccountStatusUiEvent.SubmitReauthenticateWithPassword,
            is AccountStatusUiEvent.ReauthenticateGoogle ->
                handleDeletionEvent(event)

            AccountStatusUiEvent.ShowSwitchAccountDialog,
            AccountStatusUiEvent.DismissSwitchAccountDialog,
            AccountStatusUiEvent.ConfirmSwitchAccount ->
                handleDialogEvent(event)
        }
    }

    private fun handleLinkEmailEvent(event: AccountStatusUiEvent) {
        when (event) {
            AccountStatusUiEvent.ShowLinkEmailSheet ->
                accountStatusEventHandler.handleLinkEmailSheetVisibility(visible = true)

            AccountStatusUiEvent.DismissLinkEmailSheet ->
                accountStatusEventHandler.handleLinkEmailSheetVisibility(visible = false)

            is AccountStatusUiEvent.LinkEmailChanged ->
                accountStatusEventHandler.handleLinkEmailChanged(event.value)

            is AccountStatusUiEvent.LinkPasswordChanged ->
                accountStatusEventHandler.handleLinkPasswordChanged(event.value)

            is AccountStatusUiEvent.LinkConfirmPasswordChanged ->
                accountStatusEventHandler.handleLinkConfirmPasswordChanged(event.value)

            AccountStatusUiEvent.SubmitLinkEmailPassword ->
                accountStatusEventHandler.handleSubmitLinkEmailPassword()

            else -> Unit
        }
    }

    private fun handleDeletionEvent(event: AccountStatusUiEvent) {
        when (event) {
            AccountStatusUiEvent.ShowDeleteAccountDialog ->
                accountDeletionEventHandler.handleDeleteAccountDialogVisibility(visible = true)

            AccountStatusUiEvent.DismissDeleteAccountDialog ->
                accountDeletionEventHandler.handleDeleteAccountDialogVisibility(visible = false)

            AccountStatusUiEvent.ConfirmDeleteAccount ->
                accountDeletionEventHandler.handleConfirmDeleteAccount()

            AccountStatusUiEvent.DismissReauthenticateSheet ->
                accountDeletionEventHandler.handleDismissReauthenticateSheet()

            is AccountStatusUiEvent.ReauthPasswordChanged ->
                accountDeletionEventHandler.handleReauthPasswordChanged(event.value)

            AccountStatusUiEvent.SubmitReauthenticateWithPassword ->
                accountDeletionEventHandler.handleSubmitReauthenticateWithPassword()

            is AccountStatusUiEvent.ReauthenticateGoogle ->
                accountDeletionEventHandler.handleReauthenticateGoogle(event.idToken)

            else -> Unit
        }
    }

    private fun handleDialogEvent(event: AccountStatusUiEvent) {
        when (event) {
            AccountStatusUiEvent.ShowSwitchAccountDialog ->
                accountStatusEventHandler.handleSwitchAccountDialogVisibility(visible = true)

            AccountStatusUiEvent.DismissSwitchAccountDialog ->
                accountStatusEventHandler.handleSwitchAccountDialogVisibility(visible = false)

            AccountStatusUiEvent.ConfirmSwitchAccount ->
                accountStatusEventHandler.handleConfirmSwitchAccount()

            else -> Unit
        }
    }
}
