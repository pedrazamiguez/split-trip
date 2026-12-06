package es.pedrazamiguez.splittrip.features.settings.presentation.viewmodel.event

import es.pedrazamiguez.splittrip.domain.enums.AuthProviderType

sealed interface AccountStatusUiEvent {
    data object LoadAccountStatus : AccountStatusUiEvent
    data class LinkGoogle(val idToken: String) : AccountStatusUiEvent
    data object ShowLinkEmailSheet : AccountStatusUiEvent
    data object DismissLinkEmailSheet : AccountStatusUiEvent
    data class LinkEmailChanged(val value: String) : AccountStatusUiEvent
    data class LinkPasswordChanged(val value: String) : AccountStatusUiEvent
    data class LinkConfirmPasswordChanged(val value: String) : AccountStatusUiEvent
    data object SubmitLinkEmailPassword : AccountStatusUiEvent
    data class UnlinkProvider(val providerType: AuthProviderType) : AccountStatusUiEvent
    data object ShowDeleteAccountDialog : AccountStatusUiEvent
    data object DismissDeleteAccountDialog : AccountStatusUiEvent
    data object ConfirmDeleteAccount : AccountStatusUiEvent
    data object DismissReauthenticateSheet : AccountStatusUiEvent
    data class ReauthPasswordChanged(val value: String) : AccountStatusUiEvent
    data object SubmitReauthenticateWithPassword : AccountStatusUiEvent
    data class ReauthenticateGoogle(val idToken: String) : AccountStatusUiEvent
    data object ShowSwitchAccountDialog : AccountStatusUiEvent
    data object DismissSwitchAccountDialog : AccountStatusUiEvent
    data object ConfirmSwitchAccount : AccountStatusUiEvent
}
