package es.pedrazamiguez.splittrip.data.firebase.auth.mapper

import com.google.firebase.FirebaseNetworkException
import com.google.firebase.FirebaseTooManyRequestsException
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import es.pedrazamiguez.splittrip.domain.exception.AccountDisabledException
import es.pedrazamiguez.splittrip.domain.exception.AccountNotFoundException
import es.pedrazamiguez.splittrip.domain.exception.AdminRestrictedOperationException
import es.pedrazamiguez.splittrip.domain.exception.AuthNetworkException
import es.pedrazamiguez.splittrip.domain.exception.InvalidCredentialsException
import es.pedrazamiguez.splittrip.domain.exception.TooManyAuthAttemptsException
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
    fun `returns original Throwable for non-Firebase exceptions`() {
        val exception = IllegalStateException("Something went wrong")

        val mapped = exception.toDomainAuthException()

        assertSame(exception, mapped)
        assertEquals("Something went wrong", mapped.message)
    }
}
