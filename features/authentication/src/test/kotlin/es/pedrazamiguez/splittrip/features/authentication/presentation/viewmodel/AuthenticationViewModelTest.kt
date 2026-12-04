package es.pedrazamiguez.splittrip.features.authentication.presentation.viewmodel

import android.util.Log
import es.pedrazamiguez.splittrip.core.common.presentation.UiText
import es.pedrazamiguez.splittrip.core.logging.LogTag
import es.pedrazamiguez.splittrip.core.logging.recordDiagnosticException
import es.pedrazamiguez.splittrip.domain.exception.AdminRestrictedOperationException
import es.pedrazamiguez.splittrip.domain.exception.AuthNetworkException
import es.pedrazamiguez.splittrip.domain.exception.GoogleCollisionWithEmailPasswordException
import es.pedrazamiguez.splittrip.domain.exception.InvalidCredentialsException
import es.pedrazamiguez.splittrip.domain.usecase.auth.LinkGoogleAccountUseCase
import es.pedrazamiguez.splittrip.domain.usecase.auth.SignInAnonymouslyUseCase
import es.pedrazamiguez.splittrip.domain.usecase.auth.SignInWithEmailUseCase
import es.pedrazamiguez.splittrip.domain.usecase.auth.SignInWithGoogleUseCase
import es.pedrazamiguez.splittrip.features.authentication.R
import es.pedrazamiguez.splittrip.features.authentication.presentation.mapper.AuthErrorUiMapper
import es.pedrazamiguez.splittrip.features.authentication.presentation.model.AuthenticationUiEvent
import es.pedrazamiguez.splittrip.features.authentication.presentation.viewmodel.handler.AuthenticationCollisionEventHandlerImpl
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkStatic
import io.mockk.unmockkAll
import io.mockk.verify
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import timber.log.Timber

@OptIn(ExperimentalCoroutinesApi::class)
@DisplayName("AuthenticationViewModel")
class AuthenticationViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    private lateinit var signInWithEmailUseCase: SignInWithEmailUseCase
    private lateinit var signInWithGoogleUseCase: SignInWithGoogleUseCase
    private lateinit var signInAnonymouslyUseCase: SignInAnonymouslyUseCase
    private lateinit var linkGoogleAccountUseCase: LinkGoogleAccountUseCase
    private lateinit var viewModel: AuthenticationViewModel

    private data class LoggedWarning(
        val tag: String?,
        val message: String,
        val throwable: Throwable?
    )

    private val loggedWarnings = mutableListOf<LoggedWarning>()
    private val testTree = object : Timber.Tree() {
        override fun log(priority: Int, tag: String?, message: String, t: Throwable?) {
            if (priority == Log.WARN) {
                loggedWarnings.add(LoggedWarning(tag, message, t))
            }
        }
    }

    @BeforeEach
    fun setUp() {
        Timber.plant(testTree)
        Dispatchers.setMain(testDispatcher)
        signInWithEmailUseCase = mockk()
        signInWithGoogleUseCase = mockk()
        signInAnonymouslyUseCase = mockk()
        linkGoogleAccountUseCase = mockk()

        val collisionHandler = AuthenticationCollisionEventHandlerImpl(
            signInWithEmailUseCase = signInWithEmailUseCase,
            linkGoogleAccountUseCase = linkGoogleAccountUseCase
        )
        viewModel = AuthenticationViewModel(
            signInWithEmailUseCase = signInWithEmailUseCase,
            signInWithGoogleUseCase = signInWithGoogleUseCase,
            signInAnonymouslyUseCase = signInAnonymouslyUseCase,
            authenticationCollisionEventHandler = collisionHandler,
            authErrorUiMapper = AuthErrorUiMapper()
        )
    }

    @AfterEach
    fun tearDown() {
        Timber.uproot(testTree)
        loggedWarnings.clear()
        Dispatchers.resetMain()
        unmockkAll()
    }

    // ── EmailChanged / PasswordChanged / ToggleEmailForm ───────────────────

    @Nested
    @DisplayName("Field Updates")
    inner class FieldUpdates {

        @Test
        fun `EmailChanged updates email in state`() = runTest(testDispatcher) {
            viewModel.onEvent(AuthenticationUiEvent.EmailChanged("user@test.com")) {}

            assertEquals("user@test.com", viewModel.uiState.value.email)
        }

        @Test
        fun `PasswordChanged updates password in state`() = runTest(testDispatcher) {
            viewModel.onEvent(AuthenticationUiEvent.PasswordChanged("secret123")) {}

            assertEquals("secret123", viewModel.uiState.value.password)
        }

        @Test
        fun `ToggleEmailForm toggles isEmailFormExpanded in state`() = runTest(testDispatcher) {
            assertFalse(viewModel.uiState.value.isEmailFormExpanded)

            viewModel.onEvent(AuthenticationUiEvent.ToggleEmailForm) {}
            assertTrue(viewModel.uiState.value.isEmailFormExpanded)

            viewModel.onEvent(AuthenticationUiEvent.ToggleEmailForm) {}
            assertFalse(viewModel.uiState.value.isEmailFormExpanded)
        }
    }

    // ── SubmitLogin ─────────────────────────────────────────────────────────

    @Nested
    @DisplayName("SubmitLogin")
    inner class SubmitLogin {

        @Test
        fun `success calls onLoginSuccess and clears loading`() =
            runTest(testDispatcher) {
                coEvery {
                    signInWithEmailUseCase(any(), any())
                } returns Result.success("user-id-1")

                viewModel.onEvent(AuthenticationUiEvent.EmailChanged("a@b.com")) {}
                viewModel.onEvent(AuthenticationUiEvent.PasswordChanged("pass")) {}

                var successCalled = false
                viewModel.onEvent(AuthenticationUiEvent.SubmitLogin) { successCalled = true }
                advanceUntilIdle()

                assertTrue(successCalled)
                assertFalse(viewModel.uiState.value.isLoading)
                assertNull(viewModel.uiState.value.error)
            }

        @Test
        fun `failure sets localized generic error in state and keeps isEmailFormExpanded true`() =
            runTest(testDispatcher) {
                coEvery {
                    signInWithEmailUseCase(any(), any())
                } returns Result.failure(RuntimeException("Raw SDK text"))

                viewModel.onEvent(AuthenticationUiEvent.EmailChanged("a@b.com")) {}
                viewModel.onEvent(AuthenticationUiEvent.PasswordChanged("wrong")) {}

                viewModel.onEvent(AuthenticationUiEvent.SubmitLogin) {}
                advanceUntilIdle()

                assertFalse(viewModel.uiState.value.isLoading)
                assertTrue(viewModel.uiState.value.isEmailFormExpanded)
                val error = viewModel.uiState.value.error
                assertNotNull(error)
                assertTrue(error is UiText.StringResource)
                assertEquals(R.string.login_error_generic, (error as UiText.StringResource).resId)
            }

        @Test
        fun `invalid credentials failure sets localized invalid credentials error`() = runTest(testDispatcher) {
            coEvery {
                signInWithEmailUseCase(any(), any())
            } returns Result.failure(InvalidCredentialsException())

            viewModel.onEvent(AuthenticationUiEvent.EmailChanged("a@b.com")) {}
            viewModel.onEvent(AuthenticationUiEvent.PasswordChanged("wrong")) {}

            viewModel.onEvent(AuthenticationUiEvent.SubmitLogin) {}
            advanceUntilIdle()

            assertFalse(viewModel.uiState.value.isLoading)
            assertTrue(viewModel.uiState.value.isEmailFormExpanded)
            val error = viewModel.uiState.value.error
            assertTrue(error is UiText.StringResource)
            assertEquals(R.string.auth_error_invalid_credentials, (error as UiText.StringResource).resId)
        }

        @Test
        fun `network failure sets localized network error`() = runTest(testDispatcher) {
            coEvery {
                signInWithEmailUseCase(any(), any())
            } returns Result.failure(AuthNetworkException())

            viewModel.onEvent(AuthenticationUiEvent.EmailChanged("a@b.com")) {}
            viewModel.onEvent(AuthenticationUiEvent.PasswordChanged("pass")) {}

            viewModel.onEvent(AuthenticationUiEvent.SubmitLogin) {}
            advanceUntilIdle()

            assertFalse(viewModel.uiState.value.isLoading)
            val error = viewModel.uiState.value.error
            assertTrue(error is UiText.StringResource)
            assertEquals(R.string.auth_error_network, (error as UiText.StringResource).resId)
        }
    }

    // ── GoogleSignInResult ──────────────────────────────────────────────────

    @Nested
    @DisplayName("GoogleSignInResult")
    inner class GoogleSignInResult {

        @Test
        fun `success calls onLoginSuccess and clears loading`() =
            runTest(testDispatcher) {
                coEvery {
                    signInWithGoogleUseCase(any())
                } returns Result.success("google-user-id")

                var successCalled = false
                viewModel.onEvent(
                    AuthenticationUiEvent.GoogleSignInResult("id-token-123")
                ) { successCalled = true }
                advanceUntilIdle()

                assertTrue(successCalled)
                assertFalse(viewModel.uiState.value.isGoogleLoading)
                assertNull(viewModel.uiState.value.error)
            }

        @Test
        fun `failure sets error in state and records diagnostic telemetry`() = runTest(testDispatcher) {
            mockkStatic(::recordDiagnosticException)
            every { recordDiagnosticException(any(), any()) } returns Unit

            val exception = RuntimeException("Token expired")
            coEvery {
                signInWithGoogleUseCase(any())
            } returns Result.failure(exception)

            viewModel.onEvent(
                AuthenticationUiEvent.GoogleSignInResult("bad-token")
            ) {}
            advanceUntilIdle()

            assertFalse(viewModel.uiState.value.isGoogleLoading)
            val error = viewModel.uiState.value.error
            assertNotNull(error)
            assertTrue(error is UiText.StringResource)
            assertEquals(R.string.login_google_error, (error as UiText.StringResource).resId)

            verify(exactly = 1) {
                recordDiagnosticException(
                    throwable = exception,
                    customKeys = mapOf(
                        "auth_provider" to "google",
                        "credential_stage" to "sign_in_use_case"
                    )
                )
            }
        }
    }

    // ── GoogleSignInFailed ──────────────────────────────────────────────────

    @Nested
    @DisplayName("GoogleSignInFailed")
    inner class GoogleSignInFailed {

        @Test
        fun `sets error as StringResource`() = runTest(testDispatcher) {
            viewModel.onEvent(AuthenticationUiEvent.GoogleSignInFailed) {}

            val error = viewModel.uiState.value.error
            assertNotNull(error)
            assertTrue(error is UiText.StringResource)
            assertEquals(
                R.string.login_google_error,
                (error as UiText.StringResource).resId
            )
            assertFalse(viewModel.uiState.value.isGoogleLoading)
        }
    }

    // ── Collision and Merge Flow ──────────────────────────────────────────────

    @Nested
    @DisplayName("Collision and Merge Flow")
    inner class CollisionAndMergeFlow {

        @Test
        fun `GoogleSignInResult collision failure does not record telemetry`() =
            runTest(testDispatcher) {
                mockkStatic(::recordDiagnosticException)
                every { recordDiagnosticException(any(), any()) } returns Unit

                coEvery {
                    signInWithGoogleUseCase(any())
                } returns Result.failure(
                    GoogleCollisionWithEmailPasswordException(
                        email = "user@test.com",
                        idToken = "google-id-token"
                    )
                )

                viewModel.onEvent(AuthenticationUiEvent.GoogleSignInResult("google-id-token")) {}
                advanceUntilIdle()

                assertTrue(viewModel.uiState.value.showCollisionDialog)
                assertEquals("user@test.com", viewModel.uiState.value.collisionEmail)
                assertEquals("google-id-token", viewModel.uiState.value.pendingGoogleIdToken)
                assertFalse(viewModel.uiState.value.isGoogleLoading)
                assertEquals("", viewModel.uiState.value.collisionPassword)
                assertNull(viewModel.uiState.value.mergeError)

                verify(exactly = 0) {
                    recordDiagnosticException(any(), any())
                }
            }

        @Test
        fun `GoogleSignInResult collision failure logs non-PII warning without recording telemetry`() =
            runTest(testDispatcher) {
                mockkStatic(::recordDiagnosticException)
                every { recordDiagnosticException(any(), any()) } returns Unit

                coEvery {
                    signInWithGoogleUseCase(any())
                } returns Result.failure(
                    GoogleCollisionWithEmailPasswordException(
                        email = "user@test.com",
                        idToken = "google-id-token"
                    )
                )

                viewModel.onEvent(AuthenticationUiEvent.GoogleSignInResult("google-id-token")) {}
                advanceUntilIdle()

                verify(exactly = 0) {
                    recordDiagnosticException(any(), any())
                }
                assertEquals(1, loggedWarnings.size)
                val warning = loggedWarnings.single()
                assertEquals(LogTag.MVI, warning.tag)
                assertNull(warning.throwable)
                assertFalse(warning.message.contains("user@test.com"))
                assertFalse(warning.message.contains("google-id-token"))
            }

        @Test
        fun `SubmitCollisionMerge success links Google account and calls success callback`() =
            runTest(testDispatcher) {
                coEvery {
                    signInWithGoogleUseCase(any())
                } returns Result.failure(
                    GoogleCollisionWithEmailPasswordException(
                        email = "user@test.com",
                        idToken = "google-id-token"
                    )
                )
                coEvery {
                    signInWithEmailUseCase("user@test.com", "password123")
                } returns Result.success("user-id-123")
                coEvery {
                    linkGoogleAccountUseCase("google-id-token")
                } returns Result.success(Unit)

                viewModel.onEvent(AuthenticationUiEvent.GoogleSignInResult("google-id-token")) {}
                advanceUntilIdle()

                viewModel.onEvent(AuthenticationUiEvent.CollisionPasswordChanged("password123")) {}
                var successCalled = false
                viewModel.onEvent(AuthenticationUiEvent.SubmitCollisionMerge) {
                    successCalled = true
                }
                advanceUntilIdle()

                assertTrue(successCalled)
                assertFalse(viewModel.uiState.value.isMerging)
                assertFalse(viewModel.uiState.value.showCollisionDialog)
                assertNull(viewModel.uiState.value.pendingGoogleIdToken)
            }

        @Test
        fun `SubmitCollisionMerge empty password sets error`() = runTest(testDispatcher) {
            coEvery {
                signInWithGoogleUseCase(any())
            } returns Result.failure(
                GoogleCollisionWithEmailPasswordException(
                    email = "user@test.com",
                    idToken = "google-id-token"
                )
            )

            viewModel.onEvent(AuthenticationUiEvent.GoogleSignInResult("google-id-token")) {}
            advanceUntilIdle()

            viewModel.onEvent(AuthenticationUiEvent.CollisionPasswordChanged("")) {}
            viewModel.onEvent(AuthenticationUiEvent.SubmitCollisionMerge) {}
            advanceUntilIdle()

            assertNotNull(viewModel.uiState.value.mergeError)
            assertTrue(viewModel.uiState.value.mergeError is UiText.StringResource)
            assertEquals(
                R.string.login_error_empty_password,
                (viewModel.uiState.value.mergeError as UiText.StringResource).resId
            )
        }

        @Test
        fun `SubmitCollisionMerge incorrect password sets error`() =
            runTest(testDispatcher) {
                coEvery {
                    signInWithGoogleUseCase(any())
                } returns Result.failure(
                    GoogleCollisionWithEmailPasswordException(
                        email = "user@test.com",
                        idToken = "google-id-token"
                    )
                )
                coEvery {
                    signInWithEmailUseCase("user@test.com", "wrong-password")
                } returns Result.failure(RuntimeException("Auth failed"))

                viewModel.onEvent(AuthenticationUiEvent.GoogleSignInResult("google-id-token")) {}
                advanceUntilIdle()

                viewModel.onEvent(AuthenticationUiEvent.CollisionPasswordChanged("wrong-password")) {}
                viewModel.onEvent(AuthenticationUiEvent.SubmitCollisionMerge) {}
                advanceUntilIdle()

                assertFalse(viewModel.uiState.value.isMerging)
                assertNotNull(viewModel.uiState.value.mergeError)
                assertEquals(
                    R.string.login_error_invalid_credentials,
                    (viewModel.uiState.value.mergeError as UiText.StringResource).resId
                )
            }

        @Test
        fun `DismissCollisionDialog clears pending tokens and hides dialog`() = runTest(testDispatcher) {
            coEvery {
                signInWithGoogleUseCase(any())
            } returns Result.failure(
                GoogleCollisionWithEmailPasswordException(
                    email = "user@test.com",
                    idToken = "google-id-token"
                )
            )

            viewModel.onEvent(AuthenticationUiEvent.GoogleSignInResult("google-id-token")) {}
            advanceUntilIdle()

            viewModel.onEvent(AuthenticationUiEvent.DismissCollisionDialog) {}
            advanceUntilIdle()

            assertFalse(viewModel.uiState.value.showCollisionDialog)
            assertNull(viewModel.uiState.value.pendingGoogleIdToken)
        }
    }

    // ── ContinueAsGuest ──────────────────────────────────────────────────

    @Nested
    @DisplayName("ContinueAsGuest")
    inner class ContinueAsGuest {

        @Test
        fun `success calls onLoginSuccess and clears guest loading`() =
            runTest(testDispatcher) {
                coEvery {
                    signInAnonymouslyUseCase()
                } returns Result.success("guest-user-id")

                var successCalled = false
                viewModel.onEvent(
                    AuthenticationUiEvent.ContinueAsGuest
                ) { successCalled = true }
                advanceUntilIdle()

                assertTrue(successCalled)
                assertFalse(viewModel.uiState.value.isGuestLoading)
                assertNull(viewModel.uiState.value.error)
            }

        @Test
        fun `failure sets localized guest error in state and clears guest loading`() = runTest(testDispatcher) {
            coEvery {
                signInAnonymouslyUseCase()
            } returns Result.failure(RuntimeException("Anonymous sign-in failed"))

            viewModel.onEvent(
                AuthenticationUiEvent.ContinueAsGuest
            ) {}
            advanceUntilIdle()

            assertFalse(viewModel.uiState.value.isGuestLoading)
            val error = viewModel.uiState.value.error
            assertNotNull(error)
            assertTrue(error is UiText.StringResource)
            assertEquals(R.string.login_error_guest_failed, (error as UiText.StringResource).resId)
        }

        @Test
        fun `admin restricted failure sets localized error in state`() = runTest(testDispatcher) {
            coEvery {
                signInAnonymouslyUseCase()
            } returns Result.failure(AdminRestrictedOperationException())

            viewModel.onEvent(
                AuthenticationUiEvent.ContinueAsGuest
            ) {}
            advanceUntilIdle()

            assertFalse(viewModel.uiState.value.isGuestLoading)
            val error = viewModel.uiState.value.error
            assertNotNull(error)
            assertTrue(error is UiText.StringResource)
            assertEquals(R.string.login_error_admin_restricted, (error as UiText.StringResource).resId)
        }
    }
}
