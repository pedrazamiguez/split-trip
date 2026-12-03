package es.pedrazamiguez.splittrip.features.authentication.presentation.mapper

import es.pedrazamiguez.splittrip.core.common.presentation.UiText
import es.pedrazamiguez.splittrip.domain.exception.AccountDisabledException
import es.pedrazamiguez.splittrip.domain.exception.AccountNotFoundException
import es.pedrazamiguez.splittrip.domain.exception.AdminRestrictedOperationException
import es.pedrazamiguez.splittrip.domain.exception.AuthNetworkException
import es.pedrazamiguez.splittrip.domain.exception.AuthenticationException
import es.pedrazamiguez.splittrip.domain.exception.InvalidCredentialsException
import es.pedrazamiguez.splittrip.domain.exception.TooManyAuthAttemptsException
import es.pedrazamiguez.splittrip.features.authentication.R

class AuthErrorUiMapper {

    fun mapEmailSignInError(error: Throwable): UiText {
        val domainError = error.findAuthenticationException()
        return mapCommonAuthError(domainError) ?: when (domainError) {
            is InvalidCredentialsException,
            is AccountNotFoundException -> UiText.StringResource(R.string.auth_error_invalid_credentials)
            else -> UiText.StringResource(R.string.login_error_generic)
        }
    }

    fun mapGoogleSignInError(error: Throwable): UiText {
        val domainError = error.findAuthenticationException()
        return mapCommonAuthError(domainError) ?: UiText.StringResource(R.string.login_google_error)
    }

    fun mapGuestSignInError(error: Throwable): UiText {
        val domainError = error.findAuthenticationException()
        return mapCommonAuthError(domainError) ?: when {
            error.hasCauseOfType<AdminRestrictedOperationException>() ->
                UiText.StringResource(R.string.login_error_admin_restricted)
            else -> UiText.StringResource(R.string.login_error_guest_failed)
        }
    }

    fun mapPasswordResetError(error: Throwable): UiText {
        val domainError = error.findAuthenticationException()
        return mapCommonAuthError(domainError) ?: UiText.StringResource(R.string.forgot_password_error_generic)
    }

    private fun mapCommonAuthError(error: AuthenticationException?): UiText? = when (error) {
        is AuthNetworkException -> UiText.StringResource(R.string.auth_error_network)
        is TooManyAuthAttemptsException -> UiText.StringResource(R.string.auth_error_too_many_requests)
        is AccountDisabledException -> UiText.StringResource(R.string.auth_error_account_disabled)
        else -> null
    }

    private fun Throwable.findAuthenticationException(): AuthenticationException? =
        generateSequence(this) { it.cause }
            .take(MAX_CAUSE_CHAIN_DEPTH)
            .filterIsInstance<AuthenticationException>()
            .firstOrNull()

    private inline fun <reified T : Throwable> Throwable.hasCauseOfType(): Boolean =
        generateSequence(this) { it.cause }
            .take(MAX_CAUSE_CHAIN_DEPTH)
            .any { it is T }

    private companion object {
        private const val MAX_CAUSE_CHAIN_DEPTH = 5
    }
}
