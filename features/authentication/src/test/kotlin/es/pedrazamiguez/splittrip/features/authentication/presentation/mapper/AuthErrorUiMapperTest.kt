package es.pedrazamiguez.splittrip.features.authentication.presentation.mapper

import es.pedrazamiguez.splittrip.core.common.presentation.UiText
import es.pedrazamiguez.splittrip.domain.exception.AccountDisabledException
import es.pedrazamiguez.splittrip.domain.exception.AccountNotFoundException
import es.pedrazamiguez.splittrip.domain.exception.AdminRestrictedOperationException
import es.pedrazamiguez.splittrip.domain.exception.AuthNetworkException
import es.pedrazamiguez.splittrip.domain.exception.InvalidCredentialsException
import es.pedrazamiguez.splittrip.domain.exception.TooManyAuthAttemptsException
import es.pedrazamiguez.splittrip.features.authentication.R
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

class AuthErrorUiMapperTest {

    private val mapper = AuthErrorUiMapper()

    @Nested
    inner class MapEmailSignInError {

        @Test
        fun `maps InvalidCredentialsException to auth_error_invalid_credentials`() {
            val result = mapper.mapEmailSignInError(InvalidCredentialsException())

            assertTrue(result is UiText.StringResource)
            assertEquals(R.string.auth_error_invalid_credentials, (result as UiText.StringResource).resId)
        }

        @Test
        fun `maps AccountNotFoundException to auth_error_invalid_credentials`() {
            val result = mapper.mapEmailSignInError(AccountNotFoundException())

            assertTrue(result is UiText.StringResource)
            assertEquals(R.string.auth_error_invalid_credentials, (result as UiText.StringResource).resId)
        }

        @Test
        fun `maps AccountDisabledException to auth_error_account_disabled`() {
            val result = mapper.mapEmailSignInError(AccountDisabledException())

            assertTrue(result is UiText.StringResource)
            assertEquals(R.string.auth_error_account_disabled, (result as UiText.StringResource).resId)
        }

        @Test
        fun `maps TooManyAuthAttemptsException to auth_error_too_many_requests`() {
            val result = mapper.mapEmailSignInError(TooManyAuthAttemptsException())

            assertTrue(result is UiText.StringResource)
            assertEquals(R.string.auth_error_too_many_requests, (result as UiText.StringResource).resId)
        }

        @Test
        fun `maps AuthNetworkException to auth_error_network`() {
            val result = mapper.mapEmailSignInError(AuthNetworkException())

            assertTrue(result is UiText.StringResource)
            assertEquals(R.string.auth_error_network, (result as UiText.StringResource).resId)
        }

        @Test
        fun `maps wrapped InvalidCredentialsException cause to auth_error_invalid_credentials`() {
            val result = mapper.mapEmailSignInError(RuntimeException(InvalidCredentialsException()))

            assertTrue(result is UiText.StringResource)
            assertEquals(R.string.auth_error_invalid_credentials, (result as UiText.StringResource).resId)
        }

        @Test
        fun `maps generic RuntimeException to localized login_error_generic`() {
            val result = mapper.mapEmailSignInError(RuntimeException("Raw English Firebase message"))

            assertTrue(result is UiText.StringResource)
            assertEquals(R.string.login_error_generic, (result as UiText.StringResource).resId)
        }
    }

    @Nested
    inner class MapGoogleSignInError {

        @Test
        fun `maps AuthNetworkException to auth_error_network`() {
            val result = mapper.mapGoogleSignInError(AuthNetworkException())

            assertTrue(result is UiText.StringResource)
            assertEquals(R.string.auth_error_network, (result as UiText.StringResource).resId)
        }

        @Test
        fun `maps TooManyAuthAttemptsException to auth_error_too_many_requests`() {
            val result = mapper.mapGoogleSignInError(TooManyAuthAttemptsException())

            assertTrue(result is UiText.StringResource)
            assertEquals(R.string.auth_error_too_many_requests, (result as UiText.StringResource).resId)
        }

        @Test
        fun `maps AccountDisabledException to auth_error_account_disabled`() {
            val result = mapper.mapGoogleSignInError(AccountDisabledException())

            assertTrue(result is UiText.StringResource)
            assertEquals(R.string.auth_error_account_disabled, (result as UiText.StringResource).resId)
        }

        @Test
        fun `maps generic RuntimeException to login_google_error`() {
            val result = mapper.mapGoogleSignInError(RuntimeException("Unknown Google error"))

            assertTrue(result is UiText.StringResource)
            assertEquals(R.string.login_google_error, (result as UiText.StringResource).resId)
        }
    }

    @Nested
    inner class MapGuestSignInError {

        @Test
        fun `maps AdminRestrictedOperationException to login_error_admin_restricted`() {
            val result = mapper.mapGuestSignInError(AdminRestrictedOperationException())

            assertTrue(result is UiText.StringResource)
            assertEquals(R.string.login_error_admin_restricted, (result as UiText.StringResource).resId)
        }

        @Test
        fun `maps AuthNetworkException to auth_error_network`() {
            val result = mapper.mapGuestSignInError(AuthNetworkException())

            assertTrue(result is UiText.StringResource)
            assertEquals(R.string.auth_error_network, (result as UiText.StringResource).resId)
        }

        @Test
        fun `maps TooManyAuthAttemptsException to auth_error_too_many_requests`() {
            val result = mapper.mapGuestSignInError(TooManyAuthAttemptsException())

            assertTrue(result is UiText.StringResource)
            assertEquals(R.string.auth_error_too_many_requests, (result as UiText.StringResource).resId)
        }

        @Test
        fun `maps generic RuntimeException to login_error_guest_failed`() {
            val result = mapper.mapGuestSignInError(RuntimeException("Guest failure"))

            assertTrue(result is UiText.StringResource)
            assertEquals(R.string.login_error_guest_failed, (result as UiText.StringResource).resId)
        }
    }

    @Nested
    inner class MapPasswordResetError {

        @Test
        fun `maps AuthNetworkException to auth_error_network`() {
            val result = mapper.mapPasswordResetError(AuthNetworkException())

            assertTrue(result is UiText.StringResource)
            assertEquals(R.string.auth_error_network, (result as UiText.StringResource).resId)
        }

        @Test
        fun `maps TooManyAuthAttemptsException to auth_error_too_many_requests`() {
            val result = mapper.mapPasswordResetError(TooManyAuthAttemptsException())

            assertTrue(result is UiText.StringResource)
            assertEquals(R.string.auth_error_too_many_requests, (result as UiText.StringResource).resId)
        }

        @Test
        fun `maps AccountDisabledException to auth_error_account_disabled`() {
            val result = mapper.mapPasswordResetError(AccountDisabledException())

            assertTrue(result is UiText.StringResource)
            assertEquals(R.string.auth_error_account_disabled, (result as UiText.StringResource).resId)
        }

        @Test
        fun `maps generic RuntimeException to forgot_password_error_generic`() {
            val result = mapper.mapPasswordResetError(RuntimeException("Reset failed"))

            assertTrue(result is UiText.StringResource)
            assertEquals(R.string.forgot_password_error_generic, (result as UiText.StringResource).resId)
        }
    }
}
