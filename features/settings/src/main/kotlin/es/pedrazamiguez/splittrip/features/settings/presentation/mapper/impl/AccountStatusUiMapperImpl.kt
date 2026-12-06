package es.pedrazamiguez.splittrip.features.settings.presentation.mapper.impl

import es.pedrazamiguez.splittrip.core.common.presentation.UiText
import es.pedrazamiguez.splittrip.core.common.provider.LocaleProvider
import es.pedrazamiguez.splittrip.core.designsystem.presentation.formatter.formatMediumDate
import es.pedrazamiguez.splittrip.domain.exception.AccountDisabledException
import es.pedrazamiguez.splittrip.domain.exception.AuthNetworkException
import es.pedrazamiguez.splittrip.domain.exception.AuthenticationException
import es.pedrazamiguez.splittrip.domain.exception.CredentialAlreadyInUseException
import es.pedrazamiguez.splittrip.domain.exception.EmailAlreadyInUseException
import es.pedrazamiguez.splittrip.domain.exception.InvalidCredentialsException
import es.pedrazamiguez.splittrip.domain.exception.ProviderAlreadyLinkedException
import es.pedrazamiguez.splittrip.domain.exception.RecentLoginRequiredException
import es.pedrazamiguez.splittrip.domain.exception.TooManyAuthAttemptsException
import es.pedrazamiguez.splittrip.domain.exception.UserMismatchException
import es.pedrazamiguez.splittrip.features.settings.R
import es.pedrazamiguez.splittrip.features.settings.presentation.mapper.AccountStatusUiMapper
import es.pedrazamiguez.splittrip.features.settings.presentation.model.LinkEmailErrorUiModel
import java.time.LocalDateTime

class AccountStatusUiMapperImpl(
    private val localeProvider: LocaleProvider
) : AccountStatusUiMapper {

    override fun formatJoinDate(createdAt: LocalDateTime?): String {
        if (createdAt == null) return ""
        val locale = localeProvider.getCurrentLocale()
        return createdAt.formatMediumDate(locale)
    }

    override fun mapLoadAccountStatusError(error: Throwable): UiText {
        val domainError = error.findAuthenticationException()
        return mapCommonAuthError(domainError)
            ?: UiText.StringResource(R.string.account_status_error_load_failed)
    }

    override fun mapLinkGoogleError(error: Throwable, isAnonymous: Boolean): UiText {
        val domainError = error.findAuthenticationException()
        return mapCommonAuthError(domainError) ?: when (domainError) {
            is CredentialAlreadyInUseException,
            is EmailAlreadyInUseException -> if (isAnonymous) {
                UiText.StringResource(R.string.account_status_error_google_already_in_use_guest)
            } else {
                UiText.StringResource(R.string.account_status_error_google_already_in_use)
            }
            is ProviderAlreadyLinkedException ->
                UiText.StringResource(R.string.account_status_error_provider_already_linked)
            else -> UiText.StringResource(R.string.account_status_link_google_error)
        }
    }

    override fun mapLinkEmailError(error: Throwable, isAnonymous: Boolean): LinkEmailErrorUiModel {
        val domainError = error.findAuthenticationException()
        return when (domainError) {
            is EmailAlreadyInUseException,
            is CredentialAlreadyInUseException -> if (isAnonymous) {
                LinkEmailErrorUiModel(
                    emailError = UiText.StringResource(R.string.account_status_error_email_already_in_use_guest),
                    isAccountCollision = true
                )
            } else {
                LinkEmailErrorUiModel(
                    generalError = UiText.StringResource(R.string.account_status_error_email_already_in_use)
                )
            }
            is InvalidCredentialsException -> if (isAnonymous) {
                LinkEmailErrorUiModel(
                    emailError = UiText.StringResource(R.string.account_status_error_invalid_email)
                )
            } else {
                LinkEmailErrorUiModel(
                    generalError = UiText.StringResource(R.string.account_status_link_email_error)
                )
            }
            is ProviderAlreadyLinkedException -> LinkEmailErrorUiModel(
                generalError = UiText.StringResource(R.string.account_status_error_provider_already_linked)
            )
            else -> LinkEmailErrorUiModel(
                generalError = mapCommonAuthError(domainError)
                    ?: UiText.StringResource(R.string.account_status_link_email_error)
            )
        }
    }

    override fun mapUnlinkProviderError(error: Throwable): UiText {
        val domainError = error.findAuthenticationException()
        return mapCommonAuthError(domainError)
            ?: UiText.StringResource(R.string.account_status_unlink_error)
    }

    override fun mapSignOutError(error: Throwable): UiText {
        val domainError = error.findAuthenticationException()
        return mapCommonAuthError(domainError)
            ?: UiText.StringResource(R.string.account_status_switch_account_error)
    }

    override fun isAccountCollision(error: Throwable): Boolean {
        val domainError = error.findAuthenticationException()
        return domainError is CredentialAlreadyInUseException || domainError is EmailAlreadyInUseException
    }

    override fun isRecentLoginRequired(error: Throwable): Boolean =
        error.findAuthenticationException() is RecentLoginRequiredException

    override fun isInvalidCredentialsError(error: Throwable): Boolean =
        error.findAuthenticationException() is InvalidCredentialsException

    override fun mapDeleteAccountError(error: Throwable): UiText {
        val domainError = error.findAuthenticationException()
        return mapCommonAuthError(domainError) ?: when (domainError) {
            is RecentLoginRequiredException ->
                UiText.StringResource(R.string.account_status_delete_reauth_required)
            else -> UiText.StringResource(R.string.account_status_delete_account_error)
        }
    }

    override fun mapReauthenticateError(error: Throwable): UiText {
        val domainError = error.findAuthenticationException()
        return mapCommonAuthError(domainError) ?: when (domainError) {
            is InvalidCredentialsException ->
                UiText.StringResource(R.string.account_status_reauth_error_invalid_credentials)
            is UserMismatchException ->
                UiText.StringResource(R.string.account_status_reauth_error_user_mismatch)
            else -> UiText.StringResource(R.string.account_status_reauth_error_generic)
        }
    }

    private fun mapCommonAuthError(error: AuthenticationException?): UiText? = when (error) {
        is AuthNetworkException -> UiText.StringResource(R.string.account_status_error_network)
        is TooManyAuthAttemptsException -> UiText.StringResource(R.string.account_status_error_too_many_requests)
        is AccountDisabledException -> UiText.StringResource(R.string.account_status_error_account_disabled)
        else -> null
    }

    private fun Throwable.findAuthenticationException(): AuthenticationException? =
        generateSequence(this) { it.cause }
            .take(MAX_CAUSE_CHAIN_DEPTH)
            .filterIsInstance<AuthenticationException>()
            .firstOrNull()

    private companion object {
        private const val MAX_CAUSE_CHAIN_DEPTH = 5
    }
}
