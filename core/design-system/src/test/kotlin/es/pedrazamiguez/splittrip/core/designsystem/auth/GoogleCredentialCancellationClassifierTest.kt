package es.pedrazamiguez.splittrip.core.designsystem.auth

import androidx.credentials.exceptions.GetCredentialCancellationException
import io.mockk.every
import io.mockk.mockk
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

@DisplayName("GoogleCredentialCancellationClassifier")
class GoogleCredentialCancellationClassifierTest {

    @Test
    @DisplayName("null message is classified as user-initiated cancellation")
    fun `null message is classified as user-initiated cancellation`() {
        val exception = GetCredentialCancellationException(null)
        assertTrue(GoogleCredentialCancellationClassifier.isUserInitiatedCancellation(exception))
    }

    @Test
    @DisplayName("blank message is classified as user-initiated cancellation")
    fun `blank message is classified as user-initiated cancellation`() {
        val exception = GetCredentialCancellationException("   ")
        assertTrue(GoogleCredentialCancellationClassifier.isUserInitiatedCancellation(exception))
    }

    @Test
    @DisplayName("CredentialProviderController default user cancel message returns true")
    fun `CredentialProviderController default user cancel message returns true`() {
        val exception = GetCredentialCancellationException("activity is cancelled by the user.")
        assertTrue(GoogleCredentialCancellationClassifier.isUserInitiatedCancellation(exception))
    }

    @Test
    @DisplayName("platform selector cancelled messages in US and UK spelling return true")
    fun `platform selector cancelled messages in US and UK spelling return true`() {
        val messages = listOf(
            "User cancelled the selector",
            "The user canceled the sign-in flow.",
            "Cancelled by user"
        )
        messages.forEach { message ->
            val exception = GetCredentialCancellationException(message)
            assertTrue(
                GoogleCredentialCancellationClassifier.isUserInitiatedCancellation(exception),
                "Expected '$message' to be classified as user-initiated cancellation"
            )
        }
    }

    @Test
    @DisplayName("bare Play Services status 16 cancellation messages return true")
    fun `bare Play Services status 16 cancellation messages return true`() {
        val messages = listOf(
            "[16]",
            "16:",
            "[16] Canceled",
            "16: Cancelled."
        )
        messages.forEach { message ->
            val exception = GetCredentialCancellationException(message)
            assertTrue(
                GoogleCredentialCancellationClassifier.isUserInitiatedCancellation(exception),
                "Expected '$message' to be classified as user-initiated cancellation"
            )
        }
    }

    @Test
    @DisplayName("Play Services status 16 account reauth failed returns false")
    fun `Play Services status 16 account reauth failed returns false`() {
        val bracketed = GetCredentialCancellationException("[16] Account reauth failed.")
        val colon = GetCredentialCancellationException("16: Account reauth failed.")

        assertFalse(GoogleCredentialCancellationClassifier.isUserInitiatedCancellation(bracketed))
        assertFalse(GoogleCredentialCancellationClassifier.isUserInitiatedCancellation(colon))
    }

    @Test
    @DisplayName("Play Services cooldown blocked message returns false")
    fun `Play Services cooldown blocked message returns false`() {
        val exception = GetCredentialCancellationException(
            "[16] Caller has been temporarily blocked due to too many canceled sign-in prompts"
        )
        assertFalse(GoogleCredentialCancellationClassifier.isUserInitiatedCancellation(exception))
    }

    @Test
    @DisplayName("reauth failure wrapped in cause with null outer message returns false")
    fun `reauth failure wrapped in cause with null outer message returns false`() {
        val exception = GetCredentialCancellationException(null).apply {
            initCause(IllegalStateException("[16] Account reauth failed."))
        }
        assertFalse(GoogleCredentialCancellationClassifier.isUserInitiatedCancellation(exception))
    }

    @Test
    @DisplayName("cyclic cause chain terminates safely and respects classification")
    fun `cyclic cause chain terminates safely and respects classification`() {
        val cyclicCauseA = mockk<Throwable>()
        val cyclicCauseB = mockk<Throwable>()
        every { cyclicCauseA.message } returns "intermediate wrapper"
        every { cyclicCauseA.cause } returns cyclicCauseB
        every { cyclicCauseB.message } returns null
        every { cyclicCauseB.cause } returns cyclicCauseA

        val userCancelWithCycle = GetCredentialCancellationException("User cancelled the selector").apply {
            initCause(cyclicCauseA)
        }
        assertTrue(GoogleCredentialCancellationClassifier.isUserInitiatedCancellation(userCancelWithCycle))

        val reauthWithCycle = GetCredentialCancellationException("[16] Account reauth failed.").apply {
            initCause(cyclicCauseA)
        }
        assertFalse(GoogleCredentialCancellationClassifier.isUserInitiatedCancellation(reauthWithCycle))
    }

    @Test
    @DisplayName("unrecognized non-user Play Services message returns false")
    fun `unrecognized non-user Play Services message returns false`() {
        val messages = listOf(
            "[16] Cannot find a matching credential.",
            "[16] Developer console is not set up correctly"
        )
        messages.forEach { message ->
            val exception = GetCredentialCancellationException(message)
            assertFalse(
                GoogleCredentialCancellationClassifier.isUserInitiatedCancellation(exception),
                "Expected '$message' to be classified as non-user failure"
            )
        }
    }
}
