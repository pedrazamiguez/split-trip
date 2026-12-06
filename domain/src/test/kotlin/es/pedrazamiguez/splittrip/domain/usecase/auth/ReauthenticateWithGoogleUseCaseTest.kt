package es.pedrazamiguez.splittrip.domain.usecase.auth

import es.pedrazamiguez.splittrip.domain.exception.UserMismatchException
import es.pedrazamiguez.splittrip.domain.service.AuthenticationService
import es.pedrazamiguez.splittrip.domain.usecase.auth.impl.ReauthenticateWithGoogleUseCaseImpl
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test

class ReauthenticateWithGoogleUseCaseTest {

    private lateinit var authenticationService: AuthenticationService
    private lateinit var useCase: ReauthenticateWithGoogleUseCase

    @BeforeEach
    fun setUp() {
        authenticationService = mockk()
        useCase = ReauthenticateWithGoogleUseCaseImpl(authenticationService)
    }

    @Test
    fun `delegates to authenticationService and returns success`() = runTest {
        coEvery { authenticationService.reauthenticateWithGoogle("google-id-token") } returns Result.success(Unit)

        val result = useCase("google-id-token")

        assertTrue(result.isSuccess)
        coVerify(exactly = 1) { authenticationService.reauthenticateWithGoogle("google-id-token") }
    }

    @Test
    fun `propagates UserMismatchException failure from authenticationService`() = runTest {
        val error = UserMismatchException()
        coEvery { authenticationService.reauthenticateWithGoogle("wrong-token") } returns Result.failure(error)

        val result = useCase("wrong-token")

        assertTrue(result.isFailure)
        assertEquals(error, result.exceptionOrNull())
    }
}
