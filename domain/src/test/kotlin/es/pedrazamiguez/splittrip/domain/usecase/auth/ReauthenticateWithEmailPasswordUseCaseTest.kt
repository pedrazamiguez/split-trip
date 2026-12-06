package es.pedrazamiguez.splittrip.domain.usecase.auth

import es.pedrazamiguez.splittrip.domain.exception.InvalidCredentialsException
import es.pedrazamiguez.splittrip.domain.service.AuthenticationService
import es.pedrazamiguez.splittrip.domain.usecase.auth.impl.ReauthenticateWithEmailPasswordUseCaseImpl
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test

class ReauthenticateWithEmailPasswordUseCaseTest {

    private lateinit var authenticationService: AuthenticationService
    private lateinit var useCase: ReauthenticateWithEmailPasswordUseCase

    @BeforeEach
    fun setUp() {
        authenticationService = mockk()
        useCase = ReauthenticateWithEmailPasswordUseCaseImpl(authenticationService)
    }

    @Test
    fun `delegates to authenticationService and returns success`() = runTest {
        coEvery {
            authenticationService.reauthenticateWithEmailPassword("alice@example.com", "secret")
        } returns Result.success(Unit)

        val result = useCase("alice@example.com", "secret")

        assertTrue(result.isSuccess)
        coVerify(exactly = 1) {
            authenticationService.reauthenticateWithEmailPassword("alice@example.com", "secret")
        }
    }

    @Test
    fun `propagates InvalidCredentialsException failure from authenticationService`() = runTest {
        val error = InvalidCredentialsException()
        coEvery {
            authenticationService.reauthenticateWithEmailPassword("alice@example.com", "wrong")
        } returns Result.failure(error)

        val result = useCase("alice@example.com", "wrong")

        assertTrue(result.isFailure)
        assertEquals(error, result.exceptionOrNull())
    }
}
