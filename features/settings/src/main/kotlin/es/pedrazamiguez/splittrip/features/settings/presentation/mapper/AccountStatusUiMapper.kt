package es.pedrazamiguez.splittrip.features.settings.presentation.mapper

import es.pedrazamiguez.splittrip.core.common.presentation.UiText
import es.pedrazamiguez.splittrip.features.settings.presentation.model.LinkEmailErrorUiModel
import java.time.LocalDateTime

interface AccountStatusUiMapper {
    fun formatJoinDate(createdAt: LocalDateTime?): String
    fun mapLoadAccountStatusError(error: Throwable): UiText
    fun mapLinkGoogleError(error: Throwable, isAnonymous: Boolean): UiText
    fun mapLinkEmailError(error: Throwable, isAnonymous: Boolean): LinkEmailErrorUiModel
    fun mapUnlinkProviderError(error: Throwable): UiText
    fun mapSignOutError(error: Throwable): UiText
    fun isAccountCollision(error: Throwable): Boolean
    fun isRecentLoginRequired(error: Throwable): Boolean
    fun isInvalidCredentialsError(error: Throwable): Boolean
    fun mapDeleteAccountError(error: Throwable): UiText
    fun mapReauthenticateError(error: Throwable): UiText
}
