package es.pedrazamiguez.splittrip.features.settings.presentation.viewmodel.state

import es.pedrazamiguez.splittrip.core.common.presentation.UiText
import es.pedrazamiguez.splittrip.domain.enums.AuthProviderType
import es.pedrazamiguez.splittrip.domain.model.PasswordRequirementStatus
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf

data class AccountStatusUiState(
    val isLoading: Boolean = true,
    val email: String = "",
    val joinDateText: String = "",
    val linkedProviders: ImmutableList<AuthProviderType> = persistentListOf(),
    val isLinking: Boolean = false,
    val isSigningOut: Boolean = false,
    val showLinkEmailSheet: Boolean = false,
    val linkEmailInput: String = "",
    val linkPasswordInput: String = "",
    val linkConfirmPasswordInput: String = "",
    val linkPasswordRequirementStatus: PasswordRequirementStatus = PasswordRequirementStatus(),
    val linkEmailError: UiText? = null,
    val linkPasswordError: UiText? = null,
    val linkConfirmPasswordError: UiText? = null,
    val linkGeneralError: UiText? = null,
    val showLinkEmailCollisionAction: Boolean = false,
    val guestCollisionError: UiText? = null,
    val showDeleteAccountDialog: Boolean = false,
    val isDeletingAccount: Boolean = false,
    val showReauthenticateSheet: Boolean = false,
    val reauthPasswordInput: String = "",
    val reauthPasswordError: UiText? = null,
    val reauthGeneralError: UiText? = null,
    val isReauthenticating: Boolean = false,
    val showSwitchAccountDialog: Boolean = false,
    val isAnonymous: Boolean = false
)
