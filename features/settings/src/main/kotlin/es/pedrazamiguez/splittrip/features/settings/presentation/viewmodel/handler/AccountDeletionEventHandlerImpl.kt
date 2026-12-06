package es.pedrazamiguez.splittrip.features.settings.presentation.viewmodel.handler

import es.pedrazamiguez.splittrip.core.common.presentation.UiText
import es.pedrazamiguez.splittrip.core.logging.recordDiagnosticException
import es.pedrazamiguez.splittrip.domain.usecase.auth.DeleteAccountUseCase
import es.pedrazamiguez.splittrip.domain.usecase.auth.ReauthenticateWithEmailPasswordUseCase
import es.pedrazamiguez.splittrip.domain.usecase.auth.ReauthenticateWithGoogleUseCase
import es.pedrazamiguez.splittrip.features.settings.R
import es.pedrazamiguez.splittrip.features.settings.presentation.mapper.AccountStatusUiMapper
import es.pedrazamiguez.splittrip.features.settings.presentation.viewmodel.action.AccountStatusUiAction
import es.pedrazamiguez.splittrip.features.settings.presentation.viewmodel.state.AccountStatusUiState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import timber.log.Timber

class AccountDeletionEventHandlerImpl(
    private val deleteAccountUseCase: DeleteAccountUseCase,
    private val reauthenticateWithEmailPasswordUseCase: ReauthenticateWithEmailPasswordUseCase,
    private val reauthenticateWithGoogleUseCase: ReauthenticateWithGoogleUseCase,
    private val accountStatusUiMapper: AccountStatusUiMapper
) : AccountDeletionEventHandler {

    private lateinit var _uiState: MutableStateFlow<AccountStatusUiState>
    private lateinit var _actions: MutableSharedFlow<AccountStatusUiAction>
    private lateinit var scope: CoroutineScope

    override fun bind(
        stateFlow: MutableStateFlow<AccountStatusUiState>,
        actionsFlow: MutableSharedFlow<AccountStatusUiAction>,
        scope: CoroutineScope
    ) {
        _uiState = stateFlow
        _actions = actionsFlow
        this.scope = scope
    }

    override fun handleDeleteAccountDialogVisibility(visible: Boolean) {
        if (isBusy()) return
        _uiState.update { it.copy(showDeleteAccountDialog = visible) }
    }

    override fun handleConfirmDeleteAccount() {
        if (isBusy()) return
        _uiState.update { it.copy(showDeleteAccountDialog = false, isDeletingAccount = true) }
        scope.launch {
            executeAccountDeletion(fromReauthSheet = false)
        }
    }

    override fun handleDismissReauthenticateSheet() {
        if (isBusy()) return
        _uiState.update {
            it.copy(
                showReauthenticateSheet = false,
                reauthPasswordInput = "",
                reauthPasswordError = null,
                reauthGeneralError = null
            )
        }
    }

    override fun handleReauthPasswordChanged(value: String) {
        _uiState.update {
            it.copy(
                reauthPasswordInput = value,
                reauthPasswordError = null,
                reauthGeneralError = null
            )
        }
    }

    override fun handleSubmitReauthenticateWithPassword() {
        if (isBusy()) return
        val password = _uiState.value.reauthPasswordInput
        if (password.isBlank()) {
            _uiState.update {
                it.copy(
                    reauthPasswordError = UiText.StringResource(
                        R.string.account_status_reauth_error_password_empty
                    )
                )
            }
            return
        }
        val email = _uiState.value.email
        if (email.isBlank()) {
            _uiState.update {
                it.copy(
                    reauthGeneralError = UiText.StringResource(R.string.account_status_reauth_error_generic)
                )
            }
            return
        }

        _uiState.update {
            it.copy(
                isReauthenticating = true,
                reauthPasswordError = null,
                reauthGeneralError = null
            )
        }
        scope.launch {
            reauthenticateWithEmailPasswordUseCase(email, password)
                .onSuccess {
                    _uiState.update { it.copy(isReauthenticating = false, isDeletingAccount = true) }
                    executeAccountDeletion(fromReauthSheet = true)
                }
                .onFailure { error ->
                    Timber.e(error, "Failed to re-authenticate with email/password")
                    val mappedError = accountStatusUiMapper.mapReauthenticateError(error)
                    val isInvalidCredentials = accountStatusUiMapper.isInvalidCredentialsError(error)
                    _uiState.update {
                        it.copy(
                            isReauthenticating = false,
                            reauthPasswordError = if (isInvalidCredentials) mappedError else null,
                            reauthGeneralError = if (isInvalidCredentials) null else mappedError
                        )
                    }
                }
        }
    }

    override fun handleReauthenticateGoogle(idToken: String) {
        if (isBusy()) return
        _uiState.update {
            it.copy(
                isReauthenticating = true,
                reauthPasswordError = null,
                reauthGeneralError = null
            )
        }
        scope.launch {
            reauthenticateWithGoogleUseCase(idToken)
                .onSuccess {
                    _uiState.update { it.copy(isReauthenticating = false, isDeletingAccount = true) }
                    executeAccountDeletion(fromReauthSheet = true)
                }
                .onFailure { error ->
                    recordDiagnosticException(
                        throwable = error,
                        customKeys = mapOf(
                            "auth_provider" to "google",
                            "credential_stage" to "reauth_google_use_case"
                        )
                    )
                    Timber.e(error, "Failed to re-authenticate with Google")
                    _uiState.update {
                        it.copy(
                            isReauthenticating = false,
                            reauthGeneralError = accountStatusUiMapper.mapReauthenticateError(error)
                        )
                    }
                }
        }
    }

    private suspend fun executeAccountDeletion(fromReauthSheet: Boolean) {
        deleteAccountUseCase()
            .onSuccess { handleAccountDeletionSuccess() }
            .onFailure { error -> handleAccountDeletionFailure(error, fromReauthSheet) }
    }

    private suspend fun handleAccountDeletionSuccess() {
        _uiState.update {
            it.copy(
                isDeletingAccount = false,
                isReauthenticating = false,
                showReauthenticateSheet = false,
                reauthPasswordInput = "",
                reauthPasswordError = null,
                reauthGeneralError = null
            )
        }
        _actions.emit(
            AccountStatusUiAction.ShowSuccess(
                UiText.StringResource(R.string.account_status_delete_account_success)
            )
        )
        _actions.emit(AccountStatusUiAction.NavigateToLogin)
    }

    private suspend fun handleAccountDeletionFailure(
        error: Throwable,
        fromReauthSheet: Boolean
    ) {
        Timber.e(error, "Failed to delete account")
        if (!fromReauthSheet && accountStatusUiMapper.isRecentLoginRequired(error)) {
            if (_uiState.value.linkedProviders.isNotEmpty()) {
                _uiState.update {
                    it.copy(
                        isDeletingAccount = false,
                        showReauthenticateSheet = true,
                        reauthPasswordInput = "",
                        reauthPasswordError = null,
                        reauthGeneralError = null
                    )
                }
            } else {
                _uiState.update { it.copy(isDeletingAccount = false) }
                _actions.emit(
                    AccountStatusUiAction.ShowError(accountStatusUiMapper.mapDeleteAccountError(error))
                )
            }
            return
        }

        val mappedError = accountStatusUiMapper.mapDeleteAccountError(error)
        _uiState.update {
            it.copy(
                isDeletingAccount = false,
                isReauthenticating = false,
                reauthGeneralError = if (fromReauthSheet) mappedError else it.reauthGeneralError
            )
        }
        if (!fromReauthSheet) {
            _actions.emit(AccountStatusUiAction.ShowError(mappedError))
        }
    }

    private fun isBusy(): Boolean =
        _uiState.value.isDeletingAccount || _uiState.value.isReauthenticating
}
