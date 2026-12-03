package es.pedrazamiguez.splittrip.features.settings.presentation.viewmodel.handler

import es.pedrazamiguez.splittrip.core.common.presentation.UiText
import es.pedrazamiguez.splittrip.core.logging.recordDiagnosticException
import es.pedrazamiguez.splittrip.domain.enums.AuthProviderType
import es.pedrazamiguez.splittrip.domain.model.PasswordRequirementStatus
import es.pedrazamiguez.splittrip.domain.service.PasswordValidationService
import es.pedrazamiguez.splittrip.domain.usecase.auth.GetLinkedProvidersUseCase
import es.pedrazamiguez.splittrip.domain.usecase.auth.IsUserAnonymousUseCase
import es.pedrazamiguez.splittrip.domain.usecase.auth.LinkEmailPasswordUseCase
import es.pedrazamiguez.splittrip.domain.usecase.auth.LinkGoogleAccountUseCase
import es.pedrazamiguez.splittrip.domain.usecase.auth.SignOutUseCase
import es.pedrazamiguez.splittrip.domain.usecase.auth.UnlinkProviderUseCase
import es.pedrazamiguez.splittrip.domain.usecase.user.GetCurrentUserProfileUseCase
import es.pedrazamiguez.splittrip.features.settings.R
import es.pedrazamiguez.splittrip.features.settings.presentation.mapper.AccountStatusUiMapper
import es.pedrazamiguez.splittrip.features.settings.presentation.viewmodel.action.AccountStatusUiAction
import es.pedrazamiguez.splittrip.features.settings.presentation.viewmodel.state.AccountStatusUiState
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import timber.log.Timber

/**
 * Handles account linking, unlinking, guest switch-account, and deletion flow events
 * for the Account Status screen.
 */
class AccountStatusEventHandlerImpl(
    private val getCurrentUserProfileUseCase: GetCurrentUserProfileUseCase,
    private val getLinkedProvidersUseCase: GetLinkedProvidersUseCase,
    private val linkGoogleAccountUseCase: LinkGoogleAccountUseCase,
    private val linkEmailPasswordUseCase: LinkEmailPasswordUseCase,
    private val unlinkProviderUseCase: UnlinkProviderUseCase,
    private val isUserAnonymousUseCase: IsUserAnonymousUseCase,
    private val signOutUseCase: SignOutUseCase,
    private val accountStatusUiMapper: AccountStatusUiMapper,
    private val passwordValidationService: PasswordValidationService
) : AccountStatusEventHandler {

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

    override fun loadAccountStatus() {
        scope.launch {
            _uiState.update { it.copy(isLoading = true, guestCollisionError = null) }
            try {
                val isAnon = isUserAnonymousUseCase().first()
                val user = getCurrentUserProfileUseCase()
                val linkedProvidersResult = getLinkedProvidersUseCase()
                val linkedProviders = linkedProvidersResult.getOrElse { e ->
                    Timber.e(e, "Failed to load linked providers")
                    _uiState.value.linkedProviders
                }.toImmutableList()

                if (user != null) {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            email = user.email,
                            joinDateText = accountStatusUiMapper.formatJoinDate(user.createdAt),
                            linkedProviders = linkedProviders,
                            isAnonymous = false
                        )
                    }
                } else if (isAnon) {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            email = "",
                            joinDateText = "",
                            linkedProviders = linkedProviders,
                            isAnonymous = true
                        )
                    }
                } else {
                    _uiState.update { it.copy(isLoading = false) }
                    Timber.w("User profile is null during account status load")
                    _actions.emit(
                        AccountStatusUiAction.ShowError(
                            UiText.StringResource(R.string.account_status_error_user_not_found)
                        )
                    )
                }
            } catch (e: Exception) {
                Timber.e(e, "Failed to load account status")
                _uiState.update { it.copy(isLoading = false) }
                _actions.emit(
                    AccountStatusUiAction.ShowError(accountStatusUiMapper.mapLoadAccountStatusError(e))
                )
            }
        }
    }

    override fun handleLinkGoogle(idToken: String) {
        scope.launch {
            _uiState.update { it.copy(isLinking = true, guestCollisionError = null) }
            linkGoogleAccountUseCase(idToken)
                .onSuccess {
                    _uiState.update { it.copy(isLinking = false) }
                    _actions.emit(
                        AccountStatusUiAction.ShowSuccess(UiText.StringResource(R.string.account_status_link_success))
                    )
                    loadAccountStatus()
                }
                .onFailure { e ->
                    recordDiagnosticException(
                        throwable = e,
                        customKeys = mapOf(
                            "auth_provider" to "google",
                            "credential_stage" to "link_google_use_case"
                        )
                    )
                    Timber.e(e, "Failed to link Google account")
                    val isAnon = _uiState.value.isAnonymous
                    val errorMessage = accountStatusUiMapper.mapLinkGoogleError(e, isAnon)
                    val isGuestCollision = isAnon && accountStatusUiMapper.isAccountCollision(e)
                    _uiState.update {
                        it.copy(
                            isLinking = false,
                            guestCollisionError = if (isGuestCollision) errorMessage else null
                        )
                    }
                    _actions.emit(AccountStatusUiAction.ShowError(errorMessage))
                }
        }
    }

    override fun handleLinkEmailSheetVisibility(visible: Boolean) {
        if (visible) {
            _uiState.update {
                it.copy(
                    showLinkEmailSheet = true,
                    linkEmailInput = "",
                    linkPasswordInput = "",
                    linkConfirmPasswordInput = "",
                    linkPasswordRequirementStatus = PasswordRequirementStatus(),
                    linkEmailError = null,
                    linkPasswordError = null,
                    linkConfirmPasswordError = null,
                    linkGeneralError = null,
                    showLinkEmailCollisionAction = false
                )
            }
        } else {
            _uiState.update {
                it.copy(
                    showLinkEmailSheet = false,
                    linkEmailError = null,
                    linkPasswordError = null,
                    linkConfirmPasswordError = null,
                    linkGeneralError = null,
                    showLinkEmailCollisionAction = false
                )
            }
        }
    }

    override fun handleLinkEmailChanged(value: String) {
        _uiState.update {
            it.copy(
                linkEmailInput = value,
                linkEmailError = null,
                linkGeneralError = null,
                showLinkEmailCollisionAction = false
            )
        }
    }

    override fun handleLinkPasswordChanged(value: String) {
        val status = passwordValidationService.validate(value)
        _uiState.update {
            it.copy(
                linkPasswordInput = value,
                linkPasswordRequirementStatus = status,
                linkPasswordError = null,
                linkConfirmPasswordError = null,
                linkGeneralError = null
            )
        }
    }

    override fun handleLinkConfirmPasswordChanged(value: String) {
        _uiState.update {
            it.copy(
                linkConfirmPasswordInput = value,
                linkConfirmPasswordError = null,
                linkGeneralError = null
            )
        }
    }

    private fun validateLinkEmailForm(
        isAnon: Boolean,
        email: String,
        password: String,
        confirmPassword: String
    ): Boolean {
        val errorUpdate: ((AccountStatusUiState) -> AccountStatusUiState)? = when {
            email.isEmpty() -> { state ->
                val emailEmptyError = UiText.StringResource(
                    R.string.account_status_link_email_sheet_error_email_empty
                )
                if (isAnon) {
                    state.copy(linkEmailError = emailEmptyError)
                } else {
                    state.copy(linkGeneralError = emailEmptyError)
                }
            }
            password.isEmpty() -> { state ->
                state.copy(
                    linkPasswordError = UiText.StringResource(
                        R.string.account_status_link_email_sheet_error_empty
                    )
                )
            }
            !passwordValidationService.isValidPassword(password) -> { state ->
                state.copy(
                    linkPasswordError = UiText.StringResource(
                        R.string.account_status_link_email_sheet_error_complexity
                    )
                )
            }
            confirmPassword.isEmpty() -> { state ->
                state.copy(
                    linkConfirmPasswordError = UiText.StringResource(
                        R.string.account_status_link_email_sheet_error_empty
                    )
                )
            }
            password != confirmPassword -> { state ->
                state.copy(
                    linkConfirmPasswordError = UiText.StringResource(
                        R.string.account_status_link_email_sheet_error_mismatch
                    )
                )
            }
            else -> null
        }
        if (errorUpdate != null) {
            _uiState.update(errorUpdate)
            return false
        }
        return true
    }

    override fun handleSubmitLinkEmailPassword() {
        val isAnon = _uiState.value.isAnonymous
        val email = if (isAnon) _uiState.value.linkEmailInput.trim() else _uiState.value.email
        val password = _uiState.value.linkPasswordInput
        val confirmPassword = _uiState.value.linkConfirmPasswordInput

        if (!validateLinkEmailForm(isAnon, email, password, confirmPassword)) return

        scope.launch {
            _uiState.update {
                it.copy(
                    isLinking = true,
                    linkEmailError = null,
                    linkPasswordError = null,
                    linkConfirmPasswordError = null,
                    linkGeneralError = null,
                    showLinkEmailCollisionAction = false
                )
            }
            linkEmailPasswordUseCase(email, password)
                .onSuccess {
                    _uiState.update { it.copy(isLinking = false, showLinkEmailSheet = false) }
                    _actions.emit(
                        AccountStatusUiAction.ShowSuccess(UiText.StringResource(R.string.account_status_link_success))
                    )
                    loadAccountStatus()
                }
                .onFailure { e ->
                    Timber.e(e, "Failed to link Email/Password")
                    val mappedError = accountStatusUiMapper.mapLinkEmailError(e, isAnon)
                    _uiState.update {
                        it.copy(
                            isLinking = false,
                            linkEmailError = mappedError.emailError,
                            linkGeneralError = mappedError.generalError,
                            showLinkEmailCollisionAction = isAnon && mappedError.isAccountCollision
                        )
                    }
                }
        }
    }

    override fun handleUnlinkProvider(providerType: AuthProviderType) {
        if (_uiState.value.linkedProviders.size <= 1) {
            scope.launch {
                _actions.emit(
                    AccountStatusUiAction.ShowError(
                        UiText.StringResource(R.string.account_status_unlink_error_last_provider)
                    )
                )
            }
            return
        }

        scope.launch {
            _uiState.update { it.copy(isLinking = true) }
            unlinkProviderUseCase(providerType)
                .onSuccess {
                    _uiState.update { it.copy(isLinking = false) }
                    _actions.emit(
                        AccountStatusUiAction.ShowSuccess(UiText.StringResource(R.string.account_status_unlink_success))
                    )
                    loadAccountStatus()
                }
                .onFailure { e ->
                    Timber.e(e, "Failed to unlink provider")
                    _uiState.update { it.copy(isLinking = false) }
                    _actions.emit(
                        AccountStatusUiAction.ShowError(accountStatusUiMapper.mapUnlinkProviderError(e))
                    )
                }
        }
    }

    override fun handleDeleteAccountDialogVisibility(visible: Boolean) {
        _uiState.update { it.copy(showDeleteAccountDialog = visible) }
    }

    override fun handleConfirmDeleteAccount() {
        _uiState.update { it.copy(showDeleteAccountDialog = false) }
        scope.launch {
            _actions.emit(
                AccountStatusUiAction.ShowSuccess(
                    UiText.StringResource(R.string.account_status_delete_request_submitted)
                )
            )
        }
    }

    override fun handleSwitchAccountDialogVisibility(visible: Boolean) {
        if (visible) {
            _uiState.update {
                it.copy(
                    showSwitchAccountDialog = true,
                    showLinkEmailSheet = false,
                    linkEmailError = null,
                    linkPasswordError = null,
                    linkConfirmPasswordError = null,
                    linkGeneralError = null,
                    showLinkEmailCollisionAction = false,
                    guestCollisionError = null
                )
            }
        } else {
            _uiState.update { it.copy(showSwitchAccountDialog = false) }
        }
    }

    override fun handleConfirmSwitchAccount() {
        if (_uiState.value.isSigningOut) return
        _uiState.update { it.copy(showSwitchAccountDialog = false, isSigningOut = true) }
        scope.launch {
            signOutUseCase()
                .onSuccess {
                    _uiState.update { it.copy(isSigningOut = false) }
                    _actions.emit(AccountStatusUiAction.NavigateToLogin)
                }
                .onFailure { e ->
                    Timber.e(e, "Failed to sign out guest session")
                    _uiState.update { it.copy(isSigningOut = false) }
                    _actions.emit(
                        AccountStatusUiAction.ShowError(accountStatusUiMapper.mapSignOutError(e))
                    )
                }
        }
    }
}
