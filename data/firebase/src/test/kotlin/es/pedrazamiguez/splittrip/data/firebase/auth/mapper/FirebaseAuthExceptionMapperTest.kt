package es.pedrazamiguez.splittrip.data.firebase.auth.mapper

import com.google.firebase.FirebaseNetworkException
import com.google.firebase.FirebaseTooManyRequestsException
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthRecentLoginRequiredException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import es.pedrazamiguez.splittrip.domain.exception.AccountDisabledException
import es.pedrazamiguez.splittrip.domain.exception.AccountNotFoundException
import es.pedrazamiguez.splittrip.domain.exception.AdminRestrictedOperationException
import es.pedrazamiguez.splittrip.domain.exception.AuthNetworkException
import es.pedrazamiguez.splittrip.domain.exception.CredentialAlreadyInUseException
import es.pedrazamiguez.splittrip.domain.exception.EmailAlreadyInUseException
import es.pedrazamiguez.splittrip.domain.exception.InvalidCredentialsException
import es.pedrazamiguez.splittrip.domain.exception.ProviderAlreadyLinkedException
import es.pedrazamiguez.splittrip.domain.exception.RecentLoginRequiredException
import es.pedrazamiguez.splittrip.domain.exception.TooManyAuthAttemptsException
import es.pedrazamiguez.splittrip.domain.exception.UserMismatchException
import io.mockk.every
import io.mockk.mockk
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertSame
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class FirebaseAuthExceptionMapperTest {

    @Test
    fun `maps FirebaseTooManyRequestsException to TooManyAuthAttemptsException preserving cause`() {
        val firebaseException = mockk<FirebaseTooManyRequestsException>(relaxed = true)

        val mapped = firebaseException.toDomainAuthException()

        assertTrue(mapped is TooManyAuthAttemptsException)
        assertSame(firebaseException, mapped.cause)
    }

    @Test
    fun `maps FirebaseNetworkException to AuthNetworkException preserving cause`() {
        val firebaseException = mockk<FirebaseNetworkException>(relaxed = true)

        val mapped = firebaseException.toDomainAuthException()

        assertTrue(mapped is AuthNetworkException)
        assertSame(firebaseException, mapped.cause)
    }

    @Test
    fun `maps FirebaseAuthInvalidCredentialsException to InvalidCredentialsException preserving cause`() {
        val firebaseException = mockk<FirebaseAuthInvalidCredentialsException>(relaxed = true)

        val mapped = firebaseException.toDomainAuthException()

        assertTrue(mapped is InvalidCredentialsException)
        assertSame(firebaseException, mapped.cause)
    }

    @Test
    fun `maps FirebaseAuthInvalidUserException with ERROR_USER_DISABLED to AccountDisabledException`() {
        val firebaseException = mockk<FirebaseAuthInvalidUserException>(relaxed = true)
        every { firebaseException.errorCode } returns "ERROR_USER_DISABLED"

        val mapped = firebaseException.toDomainAuthException()

        assertTrue(mapped is AccountDisabledException)
        assertSame(firebaseException, mapped.cause)
    }

    @Test
    fun `maps FirebaseAuthInvalidUserException with ERROR_USER_NOT_FOUND to AccountNotFoundException`() {
        val firebaseException = mockk<FirebaseAuthInvalidUserException>(relaxed = true)
        every { firebaseException.errorCode } returns "ERROR_USER_NOT_FOUND"

        val mapped = firebaseException.toDomainAuthException()

        assertTrue(mapped is AccountNotFoundException)
        assertSame(firebaseException, mapped.cause)
    }

    @Test
    fun `maps FirebaseAuthException with ERROR_ADMIN_RESTRICTED_OPERATION to AdminRestrictedOperationException`() {
        val firebaseException = mockk<FirebaseAuthException>(relaxed = true)
        every { firebaseException.errorCode } returns "ERROR_ADMIN_RESTRICTED_OPERATION"

        val mapped = firebaseException.toDomainAuthException()

        assertTrue(mapped is AdminRestrictedOperationException)
        assertSame(firebaseException, mapped.cause)
    }

    @Test
    fun `maps ERROR_INVALID_CREDENTIAL, ERROR_WRONG_PASSWORD, and ERROR_INVALID_EMAIL`() {
        listOf("ERROR_INVALID_CREDENTIAL", "ERROR_WRONG_PASSWORD", "ERROR_INVALID_EMAIL").forEach { code ->
            val firebaseException = mockk<FirebaseAuthException>(relaxed = true)
            every { firebaseException.errorCode } returns code

            val mapped = firebaseException.toDomainAuthException()

            assertTrue(mapped is InvalidCredentialsException, "Expected InvalidCredentialsException for $code")
            assertSame(firebaseException, mapped.cause)
        }
    }

    @Test
    fun `maps FirebaseAuthException with ERROR_TOO_MANY_REQUESTS to TooManyAuthAttemptsException`() {
        val firebaseException = mockk<FirebaseAuthException>(relaxed = true)
        every { firebaseException.errorCode } returns "ERROR_TOO_MANY_REQUESTS"

        val mapped = firebaseException.toDomainAuthException()

        assertTrue(mapped is TooManyAuthAttemptsException)
        assertSame(firebaseException, mapped.cause)
    }

    @Test
    fun `maps FirebaseAuthException with ERROR_NETWORK_REQUEST_FAILED to AuthNetworkException`() {
        val firebaseException = mockk<FirebaseAuthException>(relaxed = true)
        every { firebaseException.errorCode } returns "ERROR_NETWORK_REQUEST_FAILED"

        val mapped = firebaseException.toDomainAuthException()

        assertTrue(mapped is AuthNetworkException)
        assertSame(firebaseException, mapped.cause)
    }

    @Test
    fun `maps FirebaseAuthException with ERROR_USER_DISABLED to AccountDisabledException`() {
        val firebaseException = mockk<FirebaseAuthException>(relaxed = true)
        every { firebaseException.errorCode } returns "ERROR_USER_DISABLED"

        val mapped = firebaseException.toDomainAuthException()

        assertTrue(mapped is AccountDisabledException)
        assertSame(firebaseException, mapped.cause)
    }

    @Test
    fun `maps FirebaseAuthException with ERROR_USER_NOT_FOUND to AccountNotFoundException`() {
        val firebaseException = mockk<FirebaseAuthException>(relaxed = true)
        every { firebaseException.errorCode } returns "ERROR_USER_NOT_FOUND"

        val mapped = firebaseException.toDomainAuthException()

        assertTrue(mapped is AccountNotFoundException)
        assertSame(firebaseException, mapped.cause)
    }

    @Test
    fun `returns original FirebaseAuthException when errorCode is unrecognized`() {
        val firebaseException = mockk<FirebaseAuthException>(relaxed = true)
        every { firebaseException.errorCode } returns "ERROR_OTHER"

        val mapped = firebaseException.toDomainAuthException()

        assertSame(firebaseException, mapped)
    }

    @Test
    fun `maps collision ERROR_EMAIL_ALREADY_IN_USE to EmailAlreadyInUseException`() {
        val firebaseException = mockk<FirebaseAuthUserCollisionException>(relaxed = true)
        every { firebaseException.errorCode } returns "ERROR_EMAIL_ALREADY_IN_USE"

        val mapped = firebaseException.toDomainAuthException()

        assertTrue(mapped is EmailAlreadyInUseException)
        assertSame(firebaseException, mapped.cause)
    }

    @Test
    fun `maps collision ERROR_CREDENTIAL_ALREADY_IN_USE to CredentialAlreadyInUseException`() {
        val firebaseException = mockk<FirebaseAuthUserCollisionException>(relaxed = true)
        every { firebaseException.errorCode } returns "ERROR_CREDENTIAL_ALREADY_IN_USE"

        val mapped = firebaseException.toDomainAuthException()

        assertTrue(mapped is CredentialAlreadyInUseException)
        assertSame(firebaseException, mapped.cause)
    }

    @Test
    fun `maps collision with unknown code to CredentialAlreadyInUseException`() {
        val firebaseException = mockk<FirebaseAuthUserCollisionException>(relaxed = true)
        every { firebaseException.errorCode } returns "ERROR_UNKNOWN_COLLISION"

        val mapped = firebaseException.toDomainAuthException()

        assertTrue(mapped is CredentialAlreadyInUseException)
        assertSame(firebaseException, mapped.cause)
    }

    @Test
    fun `maps FirebaseAuthException with ERROR_EMAIL_ALREADY_IN_USE to EmailAlreadyInUseException`() {
        val firebaseException = mockk<FirebaseAuthException>(relaxed = true)
        every { firebaseException.errorCode } returns "ERROR_EMAIL_ALREADY_IN_USE"

        val mapped = firebaseException.toDomainAuthException()

        assertTrue(mapped is EmailAlreadyInUseException)
        assertSame(firebaseException, mapped.cause)
    }

    @Test
    fun `maps FirebaseAuthException with ERROR_CREDENTIAL_ALREADY_IN_USE to CredentialAlreadyInUseException`() {
        val firebaseException = mockk<FirebaseAuthException>(relaxed = true)
        every { firebaseException.errorCode } returns "ERROR_CREDENTIAL_ALREADY_IN_USE"

        val mapped = firebaseException.toDomainAuthException()

        assertTrue(mapped is CredentialAlreadyInUseException)
        assertSame(firebaseException, mapped.cause)
    }

    @Test
    fun `maps FirebaseAuthException with ERROR_PROVIDER_ALREADY_LINKED to ProviderAlreadyLinkedException`() {
        val firebaseException = mockk<FirebaseAuthException>(relaxed = true)
        every { firebaseException.errorCode } returns "ERROR_PROVIDER_ALREADY_LINKED"

        val mapped = firebaseException.toDomainAuthException()

        assertTrue(mapped is ProviderAlreadyLinkedException)
        assertSame(firebaseException, mapped.cause)
    }

    @Test
    fun `maps FirebaseAuthRecentLoginRequiredException to RecentLoginRequiredException preserving cause`() {
        val firebaseException = mockk<FirebaseAuthRecentLoginRequiredException>(relaxed = true)

        val mapped = firebaseException.toDomainAuthException()

        assertTrue(mapped is RecentLoginRequiredException)
        assertSame(firebaseException, mapped.cause)
    }

    @Test
    fun `maps FirebaseAuthException with ERROR_REQUIRES_RECENT_LOGIN to RecentLoginRequiredException`() {
        val firebaseException = mockk<FirebaseAuthException>(relaxed = true)
        every { firebaseException.errorCode } returns "ERROR_REQUIRES_RECENT_LOGIN"

        val mapped = firebaseException.toDomainAuthException()

        assertTrue(mapped is RecentLoginRequiredException)
        assertSame(firebaseException, mapped.cause)
    }

    @Test
    fun `maps FirebaseAuthInvalidCredentialsException with ERROR_USER_MISMATCH to UserMismatchException`() {
        val firebaseException = mockk<FirebaseAuthInvalidCredentialsException>(relaxed = true)
        every { firebaseException.errorCode } returns "ERROR_USER_MISMATCH"

        val mapped = firebaseException.toDomainAuthException()

        assertTrue(mapped is UserMismatchException)
        assertSame(firebaseException, mapped.cause)
    }

    @Test
    fun `maps FirebaseAuthException with ERROR_USER_MISMATCH to UserMismatchException`() {
        val firebaseException = mockk<FirebaseAuthException>(relaxed = true)
        every { firebaseException.errorCode } returns "ERROR_USER_MISMATCH"

        val mapped = firebaseException.toDomainAuthException()

        assertTrue(mapped is UserMismatchException)
        assertSame(firebaseException, mapped.cause)
    }

    @Test
    fun `returns original Throwable for non-Firebase exceptions`() {
        val exception = IllegalStateException("Something went wrong")

        val mapped = exception.toDomainAuthException()

        assertSame(exception, mapped)
        assertEquals("Something went wrong", mapped.message)
    }
}
