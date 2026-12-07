package es.pedrazamiguez.splittrip.core.designsystem.auth

import android.app.Activity
import android.content.res.Resources
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.NoCredentialException
import es.pedrazamiguez.splittrip.core.logging.recordDiagnosticException
import io.mockk.every
import io.mockk.just
import io.mockk.mockk
import io.mockk.mockkStatic
import io.mockk.runs
import io.mockk.unmockkStatic
import io.mockk.verify
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

@DisplayName("GoogleSignInCredentialHelper")
class GoogleSignInCredentialHelperTest {

    private val testDispatcher = StandardTestDispatcher()
    private val activity = mockk<Activity>(relaxed = true)
    private val resources = mockk<Resources>(relaxed = true)

    @BeforeEach
    fun setUp() {
        every { activity.resources } returns resources
        every { activity.packageName } returns "es.pedrazamiguez.splittrip"
        mockkStatic(::recordDiagnosticException)
        every { recordDiagnosticException(any(), any()) } just runs
    }

    @AfterEach
    fun tearDown() {
        GoogleSignInCredentialHelper.resetDefaults()
        unmockkStatic(::recordDiagnosticException)
    }

    @Test
    @DisplayName("resolveWebClientId returns null when activity is null")
    fun `resolveWebClientId returns null when activity is null`() {
        assertNull(GoogleSignInCredentialHelper.resolveWebClientId(null))
    }

    @Test
    @DisplayName("resolveWebClientId returns null when resource id is zero")
    fun `resolveWebClientId returns null when resource id is zero`() {
        every { resources.getIdentifier("default_web_client_id", "string", any()) } returns 0

        assertNull(GoogleSignInCredentialHelper.resolveWebClientId(activity))
    }

    @Test
    @DisplayName("resolveWebClientId returns string when resource exists")
    fun `resolveWebClientId returns string when resource exists`() {
        every { resources.getIdentifier("default_web_client_id", "string", any()) } returns 42
        every { activity.getString(42) } returns "client-id"

        assertEquals("client-id", GoogleSignInCredentialHelper.resolveWebClientId(activity))
    }

    @Test
    @DisplayName("acquireGoogleIdToken with blank or null webClientId records diagnostic exception and returns Failure")
    fun `acquireGoogleIdToken with blank or null webClientId records diagnostic exception and returns Failure`() =
        runTest(testDispatcher) {
            var fetcherInvoked = false
            GoogleSignInCredentialHelper.idTokenFetcher = { _, _ ->
                fetcherInvoked = true
                "token"
            }

            val nullResult = GoogleSignInCredentialHelper.acquireGoogleIdToken(
                activity = activity,
                webClientId = null,
                credentialStage = GoogleSignInCredentialHelper.STAGE_LOGIN_CREDENTIAL
            )
            val blankResult = GoogleSignInCredentialHelper.acquireGoogleIdToken(
                activity = activity,
                webClientId = "   ",
                credentialStage = GoogleSignInCredentialHelper.STAGE_LINK_CREDENTIAL
            )

            assertFalse(fetcherInvoked)
            assertTrue(nullResult is GoogleSignInCredentialResult.Failure)
            assertTrue(blankResult is GoogleSignInCredentialResult.Failure)
            verify(exactly = 2) {
                recordDiagnosticException(
                    throwable = any(),
                    customKeys = mapOf(
                        "auth_provider" to "google",
                        "credential_stage" to GoogleSignInCredentialHelper.STAGE_WEB_CLIENT_ID_RESOLUTION
                    )
                )
            }
        }

    @Test
    @DisplayName("acquireGoogleIdToken returns Success when idTokenFetcher succeeds")
    fun `acquireGoogleIdToken returns Success when idTokenFetcher succeeds`() =
        runTest(testDispatcher) {
            GoogleSignInCredentialHelper.idTokenFetcher = { _, _ -> "id-token-123" }

            val result = GoogleSignInCredentialHelper.acquireGoogleIdToken(
                activity = activity,
                webClientId = "client-id",
                credentialStage = GoogleSignInCredentialHelper.STAGE_LOGIN_CREDENTIAL
            )

            assertEquals(GoogleSignInCredentialResult.Success("id-token-123"), result)
            verify(exactly = 0) { recordDiagnosticException(any(), any()) }
        }

    @Test
    @DisplayName("acquireGoogleIdToken returns UserCancelled silently on genuine user dismissal")
    fun `acquireGoogleIdToken returns UserCancelled silently on genuine user dismissal`() =
        runTest(testDispatcher) {
            GoogleSignInCredentialHelper.idTokenFetcher = { _, _ ->
                throw GetCredentialCancellationException("activity is cancelled by the user.")
            }

            val result = GoogleSignInCredentialHelper.acquireGoogleIdToken(
                activity = activity,
                webClientId = "client-id",
                credentialStage = GoogleSignInCredentialHelper.STAGE_LOGIN_CREDENTIAL
            )

            assertEquals(GoogleSignInCredentialResult.UserCancelled, result)
            verify(exactly = 0) { recordDiagnosticException(any(), any()) }
        }

    @Test
    @DisplayName("acquireGoogleIdToken records diagnostic exception and returns Failure on Play Services reauth abort")
    fun `acquireGoogleIdToken records diagnostic exception and returns Failure on Play Services reauth abort`() =
        runTest(testDispatcher) {
            val stages = listOf(
                GoogleSignInCredentialHelper.STAGE_LOGIN_CREDENTIAL,
                GoogleSignInCredentialHelper.STAGE_LINK_CREDENTIAL
            )

            stages.forEach { credentialStage ->
                GoogleSignInCredentialHelper.idTokenFetcher = { _, _ ->
                    throw GetCredentialCancellationException("[16] Account reauth failed.")
                }

                val result = GoogleSignInCredentialHelper.acquireGoogleIdToken(
                    activity = activity,
                    webClientId = "client-id",
                    credentialStage = credentialStage
                )

                assertTrue(result is GoogleSignInCredentialResult.Failure)
                verify(exactly = 1) {
                    recordDiagnosticException(
                        throwable = any<GetCredentialCancellationException>(),
                        customKeys = mapOf(
                            "auth_provider" to "google",
                            "credential_stage" to credentialStage,
                            "cancellation_classified_as" to "non_user_abort"
                        )
                    )
                }
            }
        }

    @Test
    @DisplayName("acquireGoogleIdToken records diagnostic exception and returns Failure on NoCredentialException")
    fun `acquireGoogleIdToken records diagnostic exception and returns Failure on NoCredentialException`() =
        runTest(testDispatcher) {
            GoogleSignInCredentialHelper.idTokenFetcher = { _, _ ->
                throw NoCredentialException("No credentials available")
            }

            val result = GoogleSignInCredentialHelper.acquireGoogleIdToken(
                activity = activity,
                webClientId = "client-id",
                credentialStage = GoogleSignInCredentialHelper.STAGE_LOGIN_CREDENTIAL
            )

            assertTrue(result is GoogleSignInCredentialResult.Failure)
            verify(exactly = 1) {
                recordDiagnosticException(
                    throwable = any<NoCredentialException>(),
                    customKeys = mapOf(
                        "auth_provider" to "google",
                        "credential_stage" to GoogleSignInCredentialHelper.STAGE_LOGIN_CREDENTIAL
                    )
                )
            }
        }

    @Test
    @DisplayName("acquireGoogleIdToken records diagnostic exception and returns Failure on unexpected Exception")
    fun `acquireGoogleIdToken records diagnostic exception and returns Failure on unexpected Exception`() =
        runTest(testDispatcher) {
            GoogleSignInCredentialHelper.idTokenFetcher = { _, _ ->
                throw IllegalStateException("boom")
            }

            val result = GoogleSignInCredentialHelper.acquireGoogleIdToken(
                activity = activity,
                webClientId = "client-id",
                credentialStage = GoogleSignInCredentialHelper.STAGE_LINK_CREDENTIAL
            )

            assertTrue(result is GoogleSignInCredentialResult.Failure)
            verify(exactly = 1) {
                recordDiagnosticException(
                    throwable = any<IllegalStateException>(),
                    customKeys = mapOf(
                        "auth_provider" to "google",
                        "credential_stage" to GoogleSignInCredentialHelper.STAGE_LINK_CREDENTIAL
                    )
                )
            }
        }

    @Test
    @DisplayName("acquireGoogleIdToken rethrows coroutine CancellationException without recording diagnostics")
    fun `acquireGoogleIdToken rethrows coroutine CancellationException without recording diagnostics`() =
        runTest(testDispatcher) {
            GoogleSignInCredentialHelper.idTokenFetcher = { _, _ ->
                throw CancellationException("cancelled")
            }

            assertThrows(CancellationException::class.java) {
                runBlocking {
                    GoogleSignInCredentialHelper.acquireGoogleIdToken(
                        activity = activity,
                        webClientId = "client-id",
                        credentialStage = GoogleSignInCredentialHelper.STAGE_LOGIN_CREDENTIAL
                    )
                }
            }
            verify(exactly = 0) { recordDiagnosticException(any(), any()) }
        }
}
