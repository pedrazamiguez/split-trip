package es.pedrazamiguez.splittrip.features.settings.presentation.viewmodel.handler

import es.pedrazamiguez.splittrip.features.settings.presentation.viewmodel.action.AccountStatusUiAction
import es.pedrazamiguez.splittrip.features.settings.presentation.viewmodel.state.AccountStatusUiState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow

interface AccountDeletionEventHandler {
    fun bind(
        stateFlow: MutableStateFlow<AccountStatusUiState>,
        actionsFlow: MutableSharedFlow<AccountStatusUiAction>,
        scope: CoroutineScope
    )

    fun handleDeleteAccountDialogVisibility(visible: Boolean)
    fun handleConfirmDeleteAccount()
    fun handleDismissReauthenticateSheet()
    fun handleReauthPasswordChanged(value: String)
    fun handleSubmitReauthenticateWithPassword()
    fun handleReauthenticateGoogle(idToken: String)
}
