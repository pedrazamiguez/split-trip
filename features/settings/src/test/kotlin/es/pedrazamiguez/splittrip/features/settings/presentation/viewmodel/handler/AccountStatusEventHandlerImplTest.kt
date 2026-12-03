package es.pedrazamiguez.splittrip.features.settings.presentation.viewmodel.handler

import es.pedrazamiguez.splittrip.core.common.presentation.UiText
import es.pedrazamiguez.splittrip.core.logging.recordDiagnosticException
import es.pedrazamiguez.splittrip.domain.enums.AuthProviderType
import es.pedrazamiguez.splittrip.domain.exception.AuthNetworkException
import es.pedrazamiguez.splittrip.domain.exception.CredentialAlreadyInUseException
import es.pedrazamiguez.splittrip.domain.exception.EmailAlreadyInUseException
import es.pedrazamiguez.splittrip.domain.model.PasswordRequirementStatus
import es.pedrazamiguez.splittrip.domain.model.User
import es.pedrazamiguez.splittrip.domain.service.PasswordValidationService
import es.pedrazamiguez.splittrip.domain.usecase.auth.GetLinkedProvidersUseCase
import es.pedrazamiguez.splittrip.domain.usecase.auth.IsUserAnonymousUseCase
import es.pedrazamiguez.splittrip.domain.usecase.auth.LinkEmailPasswordUseCase
import es.pedrazamiguez.splittrip.domain.usecase.auth.LinkGoogleAccountUseCase
import es.pedrazamiguez.splittrip.domain.usecase.auth.SignOutUseCase
import es.pedrazamiguez.splittrip.domain.usecase.auth.UnlinkProviderUseCase
import es.pedrazamiguez.splittrip.domain.usecase.user.GetCurrentUserProfileUseCase
import es.pedrazamiguez.splittrip.features.settings.R
import es.pedrazamiguez.splittrip.features.settings.presentation.mapper.AccountStatusUiMapper
import es.pedrazamiguez.splittrip.features.settings.presentation.model.LinkEmailErrorUiModel
import es.pedrazamiguez.splittrip.features.settings.presentation.viewmodel.action.AccountStatusUiAction
import es.pedrazamiguez.splittrip.features.settings.presentation.viewmodel.state.AccountStatusUiState
import io.mockk.clearAllMocks
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkStatic
import io.mockk.unmockkAll
import io.mockk.verify
import java.time.LocalDateTime
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.UnconfinedTestDispatcher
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

@OptIn(ExperimentalCoroutinesApi::class)
@DisplayName("AccountStatusEventHandlerImpl")
class AccountStatusEventHandlerImplTest {

    private val testDispatcher = StandardTestDispatcher()

    private lateinit var getCurrentUserProfileUseCase: GetCurrentUserProfileUseCase
    private lateinit var getLinkedProvidersUseCase: GetLinkedProvidersUseCase
    private lateinit var linkGoogleAccountUseCase: LinkGoogleAccountUseCase
    private lateinit var linkEmailPasswordUseCase: LinkEmailPasswordUseCase
    private lateinit var unlinkProviderUseCase: UnlinkProviderUseCase
    private lateinit var accountStatusUiMapper: AccountStatusUiMapper
    private lateinit var isUserAnonymousUseCase: IsUserAnonymousUseCase
    private lateinit var signOutUseCase: SignOutUseCase
    private lateinit var passwordValidationService: PasswordValidationService

    private lateinit var handler: AccountStatusEventHandlerImpl
    private lateinit var stateFlow: MutableStateFlow<AccountStatusUiState>
    private lateinit var actionsFlow: MutableSharedFlow<AccountStatusUiAction>

    private val testUser = User(
        userId = "user-123",
        email = "test@example.com",
        displayName = "Test User",
        profileImagePath = null,
        createdAt = LocalDateTime.of(2026, 6, 11, 14, 20)
    )

    @BeforeEach
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        getCurrentUserProfileUseCase = mockk()
        getLinkedProvidersUseCase = mockk()
        linkGoogleAccountUseCase = mockk()
        linkEmailPasswordUseCase = mockk()
        unlinkProviderUseCase = mockk()
        accountStatusUiMapper = mockk()
        isUserAnonymousUseCase = mockk()
        signOutUseCase = mockk()
        passwordValidationService = mockk()

        stateFlow = MutableStateFlow(AccountStatusUiState())
        actionsFlow = MutableSharedFlow()

        every { isUserAnonymousUseCase() } returns flowOf(false)
        every { passwordValidationService.validate(any()) } returns PasswordRequirementStatus()
        every { passwordValidationService.isValidPassword(any()) } returns true

        handler = AccountStatusEventHandlerImpl(
            getCurrentUserProfileUseCase = getCurrentUserProfileUseCase,
            getLinkedProvidersUseCase = getLinkedProvidersUseCase,
            linkGoogleAccountUseCase = linkGoogleAccountUseCase,
            linkEmailPasswordUseCase = linkEmailPasswordUseCase,
            unlinkProviderUseCase = unlinkProviderUseCase,
            isUserAnonymousUseCase = isUserAnonymousUseCase,
            signOutUseCase = signOutUseCase,
            accountStatusUiMapper = accountStatusUiMapper,
            passwordValidationService = passwordValidationService
        )

        handler.bind(stateFlow, actionsFlow, CoroutineScope(testDispatcher))

        every { accountStatusUiMapper.formatJoinDate(any()) } returns "June 11, 2026"
        every { accountStatusUiMapper.mapLoadAccountStatusError(any()) } returns
            UiText.StringResource(R.string.account_status_error_load_failed)
        every { accountStatusUiMapper.mapLinkGoogleError(any(), any()) } returns
            UiText.StringResource(R.string.account_status_link_google_error)
        every { accountStatusUiMapper.mapLinkEmailError(any(), any()) } returns
            LinkEmailErrorUiModel(generalError = UiText.StringResource(R.string.account_status_link_email_error))
        every { accountStatusUiMapper.mapUnlinkProviderError(any()) } returns
            UiText.StringResource(R.string.account_status_unlink_error)
        every { accountStatusUiMapper.mapSignOutError(any()) } returns
            UiText.StringResource(R.string.account_status_switch_account_error)
        every { accountStatusUiMapper.isAccountCollision(any()) } returns false
        coEvery { getCurrentUserProfileUseCase() } returns testUser
        coEvery { getLinkedProvidersUseCase() } returns Result.success(listOf(AuthProviderType.GOOGLE))
    }

    @AfterEach
    fun tearDown() {
        Dispatchers.resetMain()
        clearAllMocks()
        unmockkAll()
    }

    @Nested
    @DisplayName("InitialLoad")
    inner class InitialLoad {

        @Test
        fun `loads account status successfully`() = runTest(testDispatcher) {
            handler.loadAccountStatus()
            advanceUntilIdle()

            val state = stateFlow.value
            assertFalse(state.isLoading)
            assertEquals("test@example.com", state.email)
            assertEquals("June 11, 2026", state.joinDateText)
            assertEquals(1, state.linkedProviders.size)
            assertTrue(state.linkedProviders.contains(AuthProviderType.GOOGLE))
        }

        @Test
        fun `loads account status for anonymous user correctly`() = runTest(testDispatcher) {
            coEvery { getCurrentUserProfileUseCase() } returns null
            every { isUserAnonymousUseCase() } returns flowOf(true)

            handler.loadAccountStatus()
            advanceUntilIdle()

            val state = stateFlow.value
            assertFalse(state.isLoading)
            assertTrue(state.isAnonymous)
            assertEquals("", state.email)
            assertEquals("", state.joinDateText)
        }

        @Test
        fun `emits ShowError action when user profile is null`() = runTest(testDispatcher) {
            coEvery { getCurrentUserProfileUseCase() } returns null

            val emittedActions = mutableListOf<AccountStatusUiAction>()
            val collectJob = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                actionsFlow.collect { emittedActions.add(it) }
            }

            handler.loadAccountStatus()
            advanceUntilIdle()

            assertTrue(emittedActions.isNotEmpty())
            val firstAction = emittedActions.first()
            assertTrue(firstAction is AccountStatusUiAction.ShowError)
            assertEquals(
                R.string.account_status_error_user_not_found,
                ((firstAction as AccountStatusUiAction.ShowError).message as UiText.StringResource).resId
            )
            collectJob.cancel()
        }

        @Test
        fun `emits ShowError action when usecase throws exception`() = runTest(testDispatcher) {
            coEvery { getCurrentUserProfileUseCase() } throws RuntimeException("Network error")

            val emittedActions = mutableListOf<AccountStatusUiAction>()
            val collectJob = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                actionsFlow.collect { emittedActions.add(it) }
            }

            handler.loadAccountStatus()
            advanceUntilIdle()

            assertTrue(emittedActions.isNotEmpty())
            assertTrue(emittedActions.first() is AccountStatusUiAction.ShowError)
            collectJob.cancel()
        }
    }

    @Nested
    @DisplayName("LinkGoogle")
    inner class LinkGoogle {

        @Test
        fun `links Google account successfully and reloads`() = runTest(testDispatcher) {
            coEvery { linkGoogleAccountUseCase("google-token") } returns Result.success(Unit)
            coEvery { getLinkedProvidersUseCase() } returns
                Result.success(listOf(AuthProviderType.GOOGLE, AuthProviderType.EMAIL_PASSWORD))

            val emittedActions = mutableListOf<AccountStatusUiAction>()
            val collectJob = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                actionsFlow.collect { emittedActions.add(it) }
            }

            handler.handleLinkGoogle("google-token")
            advanceUntilIdle()

            assertFalse(stateFlow.value.isLinking)
            assertTrue(emittedActions.any { it is AccountStatusUiAction.ShowSuccess })
            coVerify(exactly = 1) { linkGoogleAccountUseCase("google-token") }
            collectJob.cancel()
        }

        @Test
        fun `fails to link Google account and records diagnostic telemetry`() = runTest(testDispatcher) {
            mockkStatic(::recordDiagnosticException)
            every { recordDiagnosticException(any(), any()) } returns Unit

            val exception = RuntimeException("Google error")
            coEvery {
                linkGoogleAccountUseCase("google-token")
            } returns Result.failure(exception)

            val emittedActions = mutableListOf<AccountStatusUiAction>()
            val collectJob = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                actionsFlow.collect { emittedActions.add(it) }
            }

            handler.handleLinkGoogle("google-token")
            advanceUntilIdle()

            assertFalse(stateFlow.value.isLinking)
            assertNull(stateFlow.value.guestCollisionError)
            assertTrue(emittedActions.any { it is AccountStatusUiAction.ShowError })
            verify(exactly = 1) {
                recordDiagnosticException(
                    throwable = exception,
                    customKeys = mapOf(
                        "auth_provider" to "google",
                        "credential_stage" to "link_google_use_case"
                    )
                )
            }
            collectJob.cancel()
        }

        @Test
        fun `guest hitting CredentialAlreadyInUseException sets guestCollisionError and ShowError`() =
            runTest(testDispatcher) {
                mockkStatic(::recordDiagnosticException)
                every { recordDiagnosticException(any(), any()) } returns Unit

                val collisionException = CredentialAlreadyInUseException()
                val mappedError = UiText.StringResource(R.string.account_status_error_google_already_in_use_guest)
                stateFlow.value = stateFlow.value.copy(isAnonymous = true)
                coEvery { linkGoogleAccountUseCase("google-token") } returns Result.failure(collisionException)
                every { accountStatusUiMapper.mapLinkGoogleError(collisionException, true) } returns mappedError
                every { accountStatusUiMapper.isAccountCollision(collisionException) } returns true

                val emittedActions = mutableListOf<AccountStatusUiAction>()
                val collectJob = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                    actionsFlow.collect { emittedActions.add(it) }
                }

                handler.handleLinkGoogle("google-token")
                advanceUntilIdle()

                assertFalse(stateFlow.value.isLinking)
                assertEquals(mappedError, stateFlow.value.guestCollisionError)
                val showError = emittedActions.first() as AccountStatusUiAction.ShowError
                assertEquals(mappedError, showError.message)
                verify(exactly = 1) {
                    recordDiagnosticException(
                        throwable = collisionException,
                        customKeys = mapOf(
                            "auth_provider" to "google",
                            "credential_stage" to "link_google_use_case"
                        )
                    )
                }
                collectJob.cancel()
            }

        @Test
        fun `authenticated user hitting CredentialAlreadyInUseException keeps guestCollisionError null`() =
            runTest(testDispatcher) {
                mockkStatic(::recordDiagnosticException)
                every { recordDiagnosticException(any(), any()) } returns Unit

                val collisionException = CredentialAlreadyInUseException()
                val mappedError = UiText.StringResource(R.string.account_status_error_google_already_in_use)
                stateFlow.value = stateFlow.value.copy(isAnonymous = false)
                coEvery { linkGoogleAccountUseCase("google-token") } returns Result.failure(collisionException)
                every { accountStatusUiMapper.mapLinkGoogleError(collisionException, false) } returns mappedError
                every { accountStatusUiMapper.isAccountCollision(collisionException) } returns true

                val emittedActions = mutableListOf<AccountStatusUiAction>()
                val collectJob = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                    actionsFlow.collect { emittedActions.add(it) }
                }

                handler.handleLinkGoogle("google-token")
                advanceUntilIdle()

                assertFalse(stateFlow.value.isLinking)
                assertNull(stateFlow.value.guestCollisionError)
                val showError = emittedActions.first() as AccountStatusUiAction.ShowError
                assertEquals(mappedError, showError.message)
                collectJob.cancel()
            }
    }

    @Nested
    @DisplayName("LinkEmailPassword")
    inner class LinkEmailPassword {

        @Test
        fun `shows and dismisses sheet`() = runTest(testDispatcher) {
            handler.handleLinkEmailSheetVisibility(true)
            assertTrue(stateFlow.value.showLinkEmailSheet)

            handler.handleLinkEmailSheetVisibility(false)
            assertFalse(stateFlow.value.showLinkEmailSheet)
        }

        @Test
        fun `updates input values and evaluates password requirements`() = runTest(testDispatcher) {
            val requirementStatus = PasswordRequirementStatus(isMinLengthValid = true)
            every { passwordValidationService.validate("pass123") } returns requirementStatus

            handler.handleLinkEmailChanged("user@example.com")
            handler.handleLinkPasswordChanged("pass123")
            handler.handleLinkConfirmPasswordChanged("pass456")

            assertEquals("user@example.com", stateFlow.value.linkEmailInput)
            assertEquals("pass123", stateFlow.value.linkPasswordInput)
            assertEquals(requirementStatus, stateFlow.value.linkPasswordRequirementStatus)
            assertEquals("pass456", stateFlow.value.linkConfirmPasswordInput)
        }

        @Test
        fun `submitting with empty fields sets error`() = runTest(testDispatcher) {
            stateFlow.value = stateFlow.value.copy(email = "test@example.com")
            handler.handleLinkEmailSheetVisibility(true)
            handler.handleSubmitLinkEmailPassword()

            assertNotNull(stateFlow.value.linkPasswordError)
            assertTrue(stateFlow.value.linkPasswordError is UiText.StringResource)
            assertEquals(
                R.string.account_status_link_email_sheet_error_empty,
                (stateFlow.value.linkPasswordError as UiText.StringResource).resId
            )
        }

        @Test
        fun `submitting with empty email for anonymous user sets linkEmailError`() = runTest(testDispatcher) {
            stateFlow.value = stateFlow.value.copy(isAnonymous = true, linkEmailInput = "")
            handler.handleLinkEmailSheetVisibility(true)
            handler.handleSubmitLinkEmailPassword()

            assertNotNull(stateFlow.value.linkEmailError)
            assertNull(stateFlow.value.linkPasswordError)
            assertEquals(
                R.string.account_status_link_email_sheet_error_email_empty,
                (stateFlow.value.linkEmailError as UiText.StringResource).resId
            )
        }

        @Test
        fun `submitting with failing password complexity sets error`() = runTest(testDispatcher) {
            stateFlow.value = stateFlow.value.copy(email = "test@example.com")
            every { passwordValidationService.isValidPassword("weak") } returns false

            handler.handleLinkPasswordChanged("weak")
            handler.handleLinkConfirmPasswordChanged("weak")
            handler.handleSubmitLinkEmailPassword()

            assertNotNull(stateFlow.value.linkPasswordError)
            assertTrue(stateFlow.value.linkPasswordError is UiText.StringResource)
            assertEquals(
                R.string.account_status_link_email_sheet_error_complexity,
                (stateFlow.value.linkPasswordError as UiText.StringResource).resId
            )
        }

        @Test
        fun `submitting with mismatched passwords sets linkConfirmPasswordError`() = runTest(testDispatcher) {
            stateFlow.value = stateFlow.value.copy(email = "test@example.com")
            handler.handleLinkPasswordChanged("Password123!")
            handler.handleLinkConfirmPasswordChanged("Password456!")
            handler.handleSubmitLinkEmailPassword()

            assertNotNull(stateFlow.value.linkConfirmPasswordError)
            assertNull(stateFlow.value.linkPasswordError)
            assertEquals(
                R.string.account_status_link_email_sheet_error_mismatch,
                (stateFlow.value.linkConfirmPasswordError as UiText.StringResource).resId
            )
        }

        @Test
        fun `submitting successful email password link clears state and reloads`() = runTest(testDispatcher) {
            stateFlow.value = stateFlow.value.copy(email = "test@example.com")
            coEvery { linkEmailPasswordUseCase("test@example.com", "Password123!") } returns Result.success(Unit)
            coEvery { getLinkedProvidersUseCase() } returns
                Result.success(listOf(AuthProviderType.GOOGLE, AuthProviderType.EMAIL_PASSWORD))

            val emittedActions = mutableListOf<AccountStatusUiAction>()
            val collectJob = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                actionsFlow.collect { emittedActions.add(it) }
            }

            handler.handleLinkPasswordChanged("Password123!")
            handler.handleLinkConfirmPasswordChanged("Password123!")
            handler.handleSubmitLinkEmailPassword()
            advanceUntilIdle()

            assertFalse(stateFlow.value.isLinking)
            assertFalse(stateFlow.value.showLinkEmailSheet)
            assertNull(stateFlow.value.linkEmailError)
            assertNull(stateFlow.value.linkPasswordError)
            assertNull(stateFlow.value.linkConfirmPasswordError)
            assertNull(stateFlow.value.linkGeneralError)
            assertTrue(emittedActions.any { it is AccountStatusUiAction.ShowSuccess })
            collectJob.cancel()
        }

        @Test
        fun `guest EmailAlreadyInUseException sets linkEmailError and collision CTA`() =
            runTest(testDispatcher) {
                val exception = EmailAlreadyInUseException()
                val mappedError = LinkEmailErrorUiModel(
                    emailError = UiText.StringResource(R.string.account_status_error_email_already_in_use_guest),
                    isAccountCollision = true
                )
                stateFlow.value = stateFlow.value.copy(
                    isAnonymous = true,
                    linkEmailInput = "existing@example.com"
                )
                coEvery {
                    linkEmailPasswordUseCase("existing@example.com", "Password123!")
                } returns Result.failure(exception)
                every { accountStatusUiMapper.mapLinkEmailError(exception, true) } returns mappedError

                handler.handleLinkPasswordChanged("Password123!")
                handler.handleLinkConfirmPasswordChanged("Password123!")
                handler.handleSubmitLinkEmailPassword()
                advanceUntilIdle()

                assertFalse(stateFlow.value.isLinking)
                assertEquals(mappedError.emailError, stateFlow.value.linkEmailError)
                assertNull(stateFlow.value.linkPasswordError)
                assertNull(stateFlow.value.linkGeneralError)
                assertTrue(stateFlow.value.showLinkEmailCollisionAction)
            }

        @Test
        fun `submitting email password link with AuthNetworkException sets linkGeneralError`() =
            runTest(testDispatcher) {
                val exception = AuthNetworkException()
                val mappedError = LinkEmailErrorUiModel(
                    generalError = UiText.StringResource(R.string.account_status_error_network)
                )
                stateFlow.value = stateFlow.value.copy(email = "test@example.com")
                coEvery {
                    linkEmailPasswordUseCase("test@example.com", "Password123!")
                } returns Result.failure(exception)
                every { accountStatusUiMapper.mapLinkEmailError(exception, false) } returns mappedError

                handler.handleLinkPasswordChanged("Password123!")
                handler.handleLinkConfirmPasswordChanged("Password123!")
                handler.handleSubmitLinkEmailPassword()
                advanceUntilIdle()

                assertFalse(stateFlow.value.isLinking)
                assertEquals(mappedError.generalError, stateFlow.value.linkGeneralError)
                assertNull(stateFlow.value.linkEmailError)
                assertNull(stateFlow.value.linkPasswordError)
                assertFalse(stateFlow.value.showLinkEmailCollisionAction)
            }

        @Test
        fun `handleLinkEmailChanged clears linkEmailError, linkGeneralError, and showLinkEmailCollisionAction`() {
            stateFlow.value = stateFlow.value.copy(
                linkEmailError = UiText.StringResource(R.string.account_status_error_email_already_in_use_guest),
                linkGeneralError = UiText.StringResource(R.string.account_status_error_network),
                showLinkEmailCollisionAction = true
            )

            handler.handleLinkEmailChanged("new@example.com")

            assertEquals("new@example.com", stateFlow.value.linkEmailInput)
            assertNull(stateFlow.value.linkEmailError)
            assertNull(stateFlow.value.linkGeneralError)
            assertFalse(stateFlow.value.showLinkEmailCollisionAction)
        }

        @Test
        fun `handleLinkConfirmPasswordChanged clears confirm and general errors`() {
            stateFlow.value = stateFlow.value.copy(
                linkConfirmPasswordError = UiText.StringResource(
                    R.string.account_status_link_email_sheet_error_mismatch
                ),
                linkGeneralError = UiText.StringResource(R.string.account_status_error_network)
            )

            handler.handleLinkConfirmPasswordChanged("Password123!")

            assertEquals("Password123!", stateFlow.value.linkConfirmPasswordInput)
            assertNull(stateFlow.value.linkConfirmPasswordError)
            assertNull(stateFlow.value.linkGeneralError)
        }

        @Test
        fun `handleLinkPasswordChanged clears password, confirm, and general errors`() {
            stateFlow.value = stateFlow.value.copy(
                linkPasswordError = UiText.StringResource(R.string.account_status_link_email_sheet_error_empty),
                linkConfirmPasswordError = UiText.StringResource(
                    R.string.account_status_link_email_sheet_error_mismatch
                ),
                linkGeneralError = UiText.StringResource(R.string.account_status_error_network)
            )

            handler.handleLinkPasswordChanged("Password123!")

            assertEquals("Password123!", stateFlow.value.linkPasswordInput)
            assertNull(stateFlow.value.linkPasswordError)
            assertNull(stateFlow.value.linkConfirmPasswordError)
            assertNull(stateFlow.value.linkGeneralError)
        }
    }

    @Nested
    @DisplayName("UnlinkProvider")
    inner class UnlinkProvider {

        @Test
        fun `unlinking last remaining provider returns error`() = runTest(testDispatcher) {
            // Setup only one linked provider
            stateFlow.value = stateFlow.value.copy(linkedProviders = listOf(AuthProviderType.GOOGLE).toImmutableList())

            val emittedActions = mutableListOf<AccountStatusUiAction>()
            val collectJob = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                actionsFlow.collect { emittedActions.add(it) }
            }

            handler.handleUnlinkProvider(AuthProviderType.GOOGLE)
            advanceUntilIdle()

            assertTrue(emittedActions.any { it is AccountStatusUiAction.ShowError })
            collectJob.cancel()
        }

        @Test
        fun `unlinking provider successfully reloads account status`() = runTest(testDispatcher) {
            // Setup two linked providers
            stateFlow.value = stateFlow.value.copy(
                linkedProviders = listOf(AuthProviderType.GOOGLE, AuthProviderType.EMAIL_PASSWORD).toImmutableList()
            )
            coEvery { getLinkedProvidersUseCase() } returnsMany listOf(
                Result.success(listOf(AuthProviderType.GOOGLE, AuthProviderType.EMAIL_PASSWORD)),
                Result.success(listOf(AuthProviderType.EMAIL_PASSWORD))
            )
            coEvery { unlinkProviderUseCase(AuthProviderType.GOOGLE) } returns Result.success(Unit)

            val emittedActions = mutableListOf<AccountStatusUiAction>()
            val collectJob = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                actionsFlow.collect { emittedActions.add(it) }
            }

            handler.handleUnlinkProvider(AuthProviderType.GOOGLE)
            advanceUntilIdle()

            assertFalse(stateFlow.value.isLinking)
            assertTrue(emittedActions.any { it is AccountStatusUiAction.ShowSuccess })
            coVerify(exactly = 1) { unlinkProviderUseCase(AuthProviderType.GOOGLE) }
            collectJob.cancel()
        }
    }

    @Nested
    @DisplayName("DeleteAccount")
    inner class DeleteAccount {

        @Test
        fun `shows and dismisses delete dialog`() = runTest(testDispatcher) {
            handler.handleDeleteAccountDialogVisibility(true)
            assertTrue(stateFlow.value.showDeleteAccountDialog)

            handler.handleDeleteAccountDialogVisibility(false)
            assertFalse(stateFlow.value.showDeleteAccountDialog)
        }

        @Test
        fun `confirming delete shows notification that it is out of scope`() = runTest(testDispatcher) {
            handler.handleDeleteAccountDialogVisibility(true)

            val emittedActions = mutableListOf<AccountStatusUiAction>()
            val collectJob = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                actionsFlow.collect { emittedActions.add(it) }
            }

            handler.handleConfirmDeleteAccount()
            advanceUntilIdle()

            assertFalse(stateFlow.value.showDeleteAccountDialog)
            assertTrue(emittedActions.any { it is AccountStatusUiAction.ShowSuccess })
            val action = emittedActions.first {
                it is AccountStatusUiAction.ShowSuccess
            } as AccountStatusUiAction.ShowSuccess
            assertEquals(
                R.string.account_status_delete_request_submitted,
                (action.message as UiText.StringResource).resId
            )
            collectJob.cancel()
        }
    }

    @Nested
    @DisplayName("SwitchToExistingAccount")
    inner class SwitchToExistingAccount {

        @Test
        fun `handleSwitchAccountDialogVisibility true opens dialog and clears errors`() {
            stateFlow.value = stateFlow.value.copy(
                showLinkEmailSheet = true,
                linkEmailError = UiText.StringResource(R.string.account_status_error_email_already_in_use_guest),
                linkPasswordError = UiText.StringResource(R.string.account_status_link_email_sheet_error_empty),
                linkConfirmPasswordError = UiText.StringResource(
                    R.string.account_status_link_email_sheet_error_mismatch
                ),
                linkGeneralError = UiText.StringResource(R.string.account_status_error_network),
                showLinkEmailCollisionAction = true,
                guestCollisionError = UiText.StringResource(
                    R.string.account_status_error_google_already_in_use_guest
                )
            )

            handler.handleSwitchAccountDialogVisibility(true)

            assertTrue(stateFlow.value.showSwitchAccountDialog)
            assertFalse(stateFlow.value.showLinkEmailSheet)
            assertNull(stateFlow.value.linkEmailError)
            assertNull(stateFlow.value.linkPasswordError)
            assertNull(stateFlow.value.linkConfirmPasswordError)
            assertNull(stateFlow.value.linkGeneralError)
            assertFalse(stateFlow.value.showLinkEmailCollisionAction)
            assertNull(stateFlow.value.guestCollisionError)
        }

        @Test
        fun `handleSwitchAccountDialogVisibility false dismisses dialog`() {
            stateFlow.value = stateFlow.value.copy(showSwitchAccountDialog = true)

            handler.handleSwitchAccountDialogVisibility(false)

            assertFalse(stateFlow.value.showSwitchAccountDialog)
        }

        @Test
        fun `handleConfirmSwitchAccount signs out and emits NavigateToLogin`() = runTest(testDispatcher) {
            stateFlow.value = stateFlow.value.copy(showSwitchAccountDialog = true)
            coEvery { signOutUseCase() } returns Result.success(Unit)

            val emittedActions = mutableListOf<AccountStatusUiAction>()
            val collectJob = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                actionsFlow.collect { emittedActions.add(it) }
            }

            handler.handleConfirmSwitchAccount()
            advanceUntilIdle()

            coVerify(exactly = 1) { signOutUseCase() }
            assertFalse(stateFlow.value.showSwitchAccountDialog)
            assertFalse(stateFlow.value.isSigningOut)
            assertEquals(listOf(AccountStatusUiAction.NavigateToLogin), emittedActions)
            collectJob.cancel()
        }

        @Test
        fun `handleConfirmSwitchAccount emits ShowError on signOutUseCase failure without NavigateToLogin`() =
            runTest(testDispatcher) {
                val exception = AuthNetworkException()
                val mappedError = UiText.StringResource(R.string.account_status_error_network)
                stateFlow.value = stateFlow.value.copy(showSwitchAccountDialog = true)
                coEvery { signOutUseCase() } returns Result.failure(exception)
                every { accountStatusUiMapper.mapSignOutError(exception) } returns mappedError

                val emittedActions = mutableListOf<AccountStatusUiAction>()
                val collectJob = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                    actionsFlow.collect { emittedActions.add(it) }
                }

                handler.handleConfirmSwitchAccount()
                advanceUntilIdle()

                coVerify(exactly = 1) { signOutUseCase() }
                assertFalse(stateFlow.value.isSigningOut)
                assertEquals(listOf(AccountStatusUiAction.ShowError(mappedError)), emittedActions)
                collectJob.cancel()
            }
    }
}
