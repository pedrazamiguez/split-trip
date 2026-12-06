package es.pedrazamiguez.splittrip.features.settings.presentation.mapper.impl

import es.pedrazamiguez.splittrip.core.common.presentation.UiText
import es.pedrazamiguez.splittrip.core.common.provider.LocaleProvider
import es.pedrazamiguez.splittrip.domain.exception.AccountDisabledException
import es.pedrazamiguez.splittrip.domain.exception.AuthNetworkException
import es.pedrazamiguez.splittrip.domain.exception.CredentialAlreadyInUseException
import es.pedrazamiguez.splittrip.domain.exception.EmailAlreadyInUseException
import es.pedrazamiguez.splittrip.domain.exception.InvalidCredentialsException
import es.pedrazamiguez.splittrip.domain.exception.ProviderAlreadyLinkedException
import es.pedrazamiguez.splittrip.domain.exception.RecentLoginRequiredException
import es.pedrazamiguez.splittrip.domain.exception.TooManyAuthAttemptsException
import es.pedrazamiguez.splittrip.domain.exception.UserMismatchException
import es.pedrazamiguez.splittrip.features.settings.R
import io.mockk.every
import io.mockk.mockk
import java.time.LocalDateTime
import java.util.Locale
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

class AccountStatusUiMapperImplTest {

    private lateinit var localeProvider: LocaleProvider
    private lateinit var mapper: AccountStatusUiMapperImpl

    @BeforeEach
    fun setUp() {
        localeProvider = mockk()
        every { localeProvider.getCurrentLocale() } returns Locale.US
        mapper = AccountStatusUiMapperImpl(localeProvider)
    }

    @Test
    fun `formatJoinDate returns empty string when createdAt is null`() {
        val result = mapper.formatJoinDate(null)
        assertEquals("", result)
    }

    @Test
    fun `formatJoinDate formats createdAt date correctly using locale`() {
        val createdAt = LocalDateTime.of(2026, 6, 11, 14, 20)
        val result = mapper.formatJoinDate(createdAt)
        assertEquals(true, result.contains("2026"))
        assertEquals(true, result.contains("Jun") || result.contains("June"))
    }

    @Nested
    inner class MapLoadAccountStatusError {

        @Test
        fun `maps AuthNetworkException to account_status_error_network`() {
            val result = mapper.mapLoadAccountStatusError(AuthNetworkException())

            assertEquals(UiText.StringResource(R.string.account_status_error_network), result)
        }

        @Test
        fun `maps TooManyAuthAttemptsException to account_status_error_too_many_requests`() {
            val result = mapper.mapLoadAccountStatusError(TooManyAuthAttemptsException())

            assertEquals(UiText.StringResource(R.string.account_status_error_too_many_requests), result)
        }

        @Test
        fun `maps AccountDisabledException to account_status_error_account_disabled`() {
            val result = mapper.mapLoadAccountStatusError(AccountDisabledException())

            assertEquals(UiText.StringResource(R.string.account_status_error_account_disabled), result)
        }

        @Test
        fun `maps generic RuntimeException to localized account_status_error_load_failed`() {
            val result = mapper.mapLoadAccountStatusError(RuntimeException("raw english"))

            assertEquals(UiText.StringResource(R.string.account_status_error_load_failed), result)
        }
    }

    @Nested
    inner class MapLinkGoogleError {

        @Test
        fun `maps CredentialAlreadyInUseException for guest to guest collision message`() {
            val result = mapper.mapLinkGoogleError(CredentialAlreadyInUseException(), isAnonymous = true)

            assertEquals(
                UiText.StringResource(R.string.account_status_error_google_already_in_use_guest),
                result
            )
        }

        @Test
        fun `maps CredentialAlreadyInUseException for authenticated user to standard collision message`() {
            val result = mapper.mapLinkGoogleError(CredentialAlreadyInUseException(), isAnonymous = false)

            assertEquals(
                UiText.StringResource(R.string.account_status_error_google_already_in_use),
                result
            )
        }

        @Test
        fun `maps EmailAlreadyInUseException for guest to guest collision message`() {
            val result = mapper.mapLinkGoogleError(EmailAlreadyInUseException(), isAnonymous = true)

            assertEquals(
                UiText.StringResource(R.string.account_status_error_google_already_in_use_guest),
                result
            )
        }

        @Test
        fun `maps ProviderAlreadyLinkedException to provider already linked message`() {
            val result = mapper.mapLinkGoogleError(ProviderAlreadyLinkedException(), isAnonymous = true)

            assertEquals(
                UiText.StringResource(R.string.account_status_error_provider_already_linked),
                result
            )
        }

        @Test
        fun `maps AuthNetworkException to network error message`() {
            val result = mapper.mapLinkGoogleError(AuthNetworkException(), isAnonymous = false)

            assertEquals(UiText.StringResource(R.string.account_status_error_network), result)
        }

        @Test
        fun `maps wrapped CredentialAlreadyInUseException cause for guest`() {
            val result = mapper.mapLinkGoogleError(
                RuntimeException(CredentialAlreadyInUseException()),
                isAnonymous = true
            )

            assertEquals(
                UiText.StringResource(R.string.account_status_error_google_already_in_use_guest),
                result
            )
        }

        @Test
        fun `maps generic RuntimeException to localized account_status_link_google_error`() {
            val result = mapper.mapLinkGoogleError(RuntimeException("Raw SDK"), isAnonymous = true)

            assertEquals(UiText.StringResource(R.string.account_status_link_google_error), result)
        }
    }

    @Nested
    inner class MapLinkEmailError {

        @Test
        fun `maps EmailAlreadyInUseException for guest to emailError with collision flag`() {
            val result = mapper.mapLinkEmailError(EmailAlreadyInUseException(), isAnonymous = true)

            assertEquals(
                UiText.StringResource(R.string.account_status_error_email_already_in_use_guest),
                result.emailError
            )
            assertNull(result.generalError)
            assertTrue(result.isAccountCollision)
        }

        @Test
        fun `maps CredentialAlreadyInUseException for guest to emailError with collision flag`() {
            val result = mapper.mapLinkEmailError(CredentialAlreadyInUseException(), isAnonymous = true)

            assertEquals(
                UiText.StringResource(R.string.account_status_error_email_already_in_use_guest),
                result.emailError
            )
            assertNull(result.generalError)
            assertTrue(result.isAccountCollision)
        }

        @Test
        fun `maps EmailAlreadyInUseException for authenticated user to generalError`() {
            val result = mapper.mapLinkEmailError(EmailAlreadyInUseException(), isAnonymous = false)

            assertNull(result.emailError)
            assertEquals(
                UiText.StringResource(R.string.account_status_error_email_already_in_use),
                result.generalError
            )
            assertFalse(result.isAccountCollision)
        }

        @Test
        fun `maps InvalidCredentialsException for guest to emailError`() {
            val result = mapper.mapLinkEmailError(InvalidCredentialsException(), isAnonymous = true)

            assertEquals(
                UiText.StringResource(R.string.account_status_error_invalid_email),
                result.emailError
            )
            assertNull(result.generalError)
        }

        @Test
        fun `maps InvalidCredentialsException for authenticated user to generalError`() {
            val result = mapper.mapLinkEmailError(InvalidCredentialsException(), isAnonymous = false)

            assertNull(result.emailError)
            assertEquals(
                UiText.StringResource(R.string.account_status_link_email_error),
                result.generalError
            )
        }

        @Test
        fun `maps ProviderAlreadyLinkedException to generalError`() {
            val result = mapper.mapLinkEmailError(ProviderAlreadyLinkedException(), isAnonymous = true)

            assertNull(result.emailError)
            assertEquals(
                UiText.StringResource(R.string.account_status_error_provider_already_linked),
                result.generalError
            )
        }

        @Test
        fun `maps common auth exceptions to localized generalError`() {
            val network = mapper.mapLinkEmailError(AuthNetworkException(), isAnonymous = true)
            val tooMany = mapper.mapLinkEmailError(TooManyAuthAttemptsException(), isAnonymous = true)
            val disabled = mapper.mapLinkEmailError(AccountDisabledException(), isAnonymous = true)

            assertNull(network.emailError)
            assertEquals(UiText.StringResource(R.string.account_status_error_network), network.generalError)
            assertNull(tooMany.emailError)
            assertEquals(UiText.StringResource(R.string.account_status_error_too_many_requests), tooMany.generalError)
            assertNull(disabled.emailError)
            assertEquals(UiText.StringResource(R.string.account_status_error_account_disabled), disabled.generalError)
        }

        @Test
        fun `maps generic RuntimeException to localized account_status_link_email_error`() {
            val result = mapper.mapLinkEmailError(RuntimeException("Raw SDK"), isAnonymous = true)

            assertNull(result.emailError)
            assertEquals(UiText.StringResource(R.string.account_status_link_email_error), result.generalError)
        }
    }

    @Nested
    inner class MapUnlinkProviderError {

        @Test
        fun `maps AuthNetworkException to account_status_error_network`() {
            val result = mapper.mapUnlinkProviderError(AuthNetworkException())

            assertEquals(UiText.StringResource(R.string.account_status_error_network), result)
        }

        @Test
        fun `maps generic exception to account_status_unlink_error`() {
            val result = mapper.mapUnlinkProviderError(RuntimeException("Raw SDK"))

            assertEquals(UiText.StringResource(R.string.account_status_unlink_error), result)
        }
    }

    @Nested
    inner class MapSignOutError {

        @Test
        fun `maps AuthNetworkException to account_status_error_network`() {
            val result = mapper.mapSignOutError(AuthNetworkException())

            assertEquals(UiText.StringResource(R.string.account_status_error_network), result)
        }

        @Test
        fun `maps generic exception to account_status_switch_account_error`() {
            val result = mapper.mapSignOutError(RuntimeException("Raw SDK"))

            assertEquals(UiText.StringResource(R.string.account_status_switch_account_error), result)
        }
    }

    @Nested
    inner class IsAccountCollision {

        @Test
        fun `returns true for direct and wrapped collision exceptions`() {
            assertTrue(mapper.isAccountCollision(CredentialAlreadyInUseException()))
            assertTrue(mapper.isAccountCollision(EmailAlreadyInUseException()))
            assertTrue(mapper.isAccountCollision(RuntimeException(CredentialAlreadyInUseException())))
            assertTrue(mapper.isAccountCollision(RuntimeException(EmailAlreadyInUseException())))
        }

        @Test
        fun `returns false for non-collision exceptions`() {
            assertFalse(mapper.isAccountCollision(AuthNetworkException()))
            assertFalse(mapper.isAccountCollision(RuntimeException("other")))
        }
    }

    @Nested
    inner class IsRecentLoginRequired {

        @Test
        fun `returns true for direct and wrapped RecentLoginRequiredException and false otherwise`() {
            assertTrue(mapper.isRecentLoginRequired(RecentLoginRequiredException()))
            assertTrue(mapper.isRecentLoginRequired(RuntimeException(RecentLoginRequiredException())))
            assertFalse(mapper.isRecentLoginRequired(AuthNetworkException()))
            assertFalse(mapper.isRecentLoginRequired(RuntimeException("other")))
        }
    }

    @Nested
    inner class IsInvalidCredentialsError {

        @Test
        fun `returns true for direct and wrapped InvalidCredentialsException and false otherwise`() {
            assertTrue(mapper.isInvalidCredentialsError(InvalidCredentialsException()))
            assertTrue(mapper.isInvalidCredentialsError(RuntimeException(InvalidCredentialsException())))
            assertFalse(mapper.isInvalidCredentialsError(UserMismatchException()))
            assertFalse(mapper.isInvalidCredentialsError(RuntimeException("other")))
        }
    }

    @Nested
    inner class MapDeleteAccountError {

        @Test
        fun `maps all delete account error types to localized UiText`() {
            assertEquals(
                UiText.StringResource(R.string.account_status_error_network),
                mapper.mapDeleteAccountError(AuthNetworkException())
            )
            assertEquals(
                UiText.StringResource(R.string.account_status_error_too_many_requests),
                mapper.mapDeleteAccountError(TooManyAuthAttemptsException())
            )
            assertEquals(
                UiText.StringResource(R.string.account_status_error_account_disabled),
                mapper.mapDeleteAccountError(AccountDisabledException())
            )
            assertEquals(
                UiText.StringResource(R.string.account_status_delete_reauth_required),
                mapper.mapDeleteAccountError(RecentLoginRequiredException())
            )
            assertEquals(
                UiText.StringResource(R.string.account_status_delete_account_error),
                mapper.mapDeleteAccountError(RuntimeException("Raw SDK"))
            )
        }
    }

    @Nested
    inner class MapReauthenticateError {

        @Test
        fun `maps all reauthenticate error types to localized UiText`() {
            assertEquals(
                UiText.StringResource(R.string.account_status_reauth_error_invalid_credentials),
                mapper.mapReauthenticateError(InvalidCredentialsException())
            )
            assertEquals(
                UiText.StringResource(R.string.account_status_reauth_error_user_mismatch),
                mapper.mapReauthenticateError(UserMismatchException())
            )
            assertEquals(
                UiText.StringResource(R.string.account_status_error_network),
                mapper.mapReauthenticateError(AuthNetworkException())
            )
            assertEquals(
                UiText.StringResource(R.string.account_status_error_too_many_requests),
                mapper.mapReauthenticateError(TooManyAuthAttemptsException())
            )
            assertEquals(
                UiText.StringResource(R.string.account_status_error_account_disabled),
                mapper.mapReauthenticateError(AccountDisabledException())
            )
            assertEquals(
                UiText.StringResource(R.string.account_status_reauth_error_generic),
                mapper.mapReauthenticateError(RuntimeException("Raw SDK"))
            )
        }
    }
}
