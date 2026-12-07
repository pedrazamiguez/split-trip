package es.pedrazamiguez.splittrip.features.settings.presentation.viewmodel.handler

import es.pedrazamiguez.splittrip.core.common.presentation.UiText
import es.pedrazamiguez.splittrip.core.logging.recordDiagnosticException
import es.pedrazamiguez.splittrip.domain.enums.AuthProviderType
import es.pedrazamiguez.splittrip.domain.exception.AuthNetworkException
import es.pedrazamiguez.splittrip.domain.exception.InvalidCredentialsException
import es.pedrazamiguez.splittrip.domain.exception.RecentLoginRequiredException
import es.pedrazamiguez.splittrip.domain.exception.UserMismatchException
import es.pedrazamiguez.splittrip.domain.usecase.auth.DeleteAccountUseCase
import es.pedrazamiguez.splittrip.domain.usecase.auth.ReauthenticateWithEmailPasswordUseCase
import es.pedrazamiguez.splittrip.domain.usecase.auth.ReauthenticateWithGoogleUseCase
import es.pedrazamiguez.splittrip.features.settings.R
import es.pedrazamiguez.splittrip.features.settings.presentation.mapper.AccountStatusUiMapper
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
import kotlinx.collections.immutable.persistentListOf
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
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
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test

@OptIn(ExperimentalCoroutinesApi::class)
class AccountDeletionEventHandlerImplTest {

    private val testDispatcher = StandardTestDispatcher()

    private lateinit var deleteAccountUseCase: DeleteAccountUseCase
    private lateinit var reauthenticateWithEmailPasswordUseCase: ReauthenticateWithEmailPasswordUseCase
    private lateinit var reauthenticateWithGoogleUseCase: ReauthenticateWithGoogleUseCase
    private lateinit var accountStatusUiMapper: AccountStatusUiMapper

    private lateinit var handler: AccountDeletionEventHandlerImpl
    private lateinit var stateFlow: MutableStateFlow<AccountStatusUiState>
    private lateinit var actionsFlow: MutableSharedFlow<AccountStatusUiAction>

    @BeforeEach
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        deleteAccountUseCase = mockk()
        reauthenticateWithEmailPasswordUseCase = mockk()
        reauthenticateWithGoogleUseCase = mockk()
        accountStatusUiMapper = mockk()

        stateFlow = MutableStateFlow(
            AccountStatusUiState(
                isLoading = false,
                email = "alice@example.com",
                linkedProviders = persistentListOf(
                    AuthProviderType.EMAIL_PASSWORD,
                    AuthProviderType.GOOGLE
                )
            )
        )
        actionsFlow = MutableSharedFlow()

        handler = AccountDeletionEventHandlerImpl(
            deleteAccountUseCase = deleteAccountUseCase,
            reauthenticateWithEmailPasswordUseCase = reauthenticateWithEmailPasswordUseCase,
            reauthenticateWithGoogleUseCase = reauthenticateWithGoogleUseCase,
            accountStatusUiMapper = accountStatusUiMapper
        )
        handler.bind(stateFlow, actionsFlow, CoroutineScope(testDispatcher))
    }

    @AfterEach
    fun tearDown() {
        Dispatchers.resetMain()
        clearAllMocks()
        unmockkAll()
    }

    @Test
    fun `shows and dismisses delete account confirmation dialog`() {
        handler.handleDeleteAccountDialogVisibility(true)
        assertTrue(stateFlow.value.showDeleteAccountDialog)

        handler.handleDeleteAccountDialogVisibility(false)
        assertFalse(stateFlow.value.showDeleteAccountDialog)
    }

    @Test
    fun `ignores dialog visibility toggle while deletion is in progress`() {
        stateFlow.value = stateFlow.value.copy(isDeletingAccount = true, showDeleteAccountDialog = false)

        handler.handleDeleteAccountDialogVisibility(true)

        assertFalse(stateFlow.value.showDeleteAccountDialog)
    }

    @Test
    fun `handleConfirmDeleteAccount succeeds, clears state, emits ShowSuccess and NavigateToLogin`() =
        runTest(testDispatcher) {
            stateFlow.value = stateFlow.value.copy(showDeleteAccountDialog = true)
            coEvery { deleteAccountUseCase() } returns Result.success(Unit)

            val emittedActions = mutableListOf<AccountStatusUiAction>()
            val collectJob = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                actionsFlow.collect { emittedActions.add(it) }
            }

            handler.handleConfirmDeleteAccount()
            advanceUntilIdle()

            assertFalse(stateFlow.value.showDeleteAccountDialog)
            assertFalse(stateFlow.value.isDeletingAccount)
            assertFalse(stateFlow.value.showReauthenticateSheet)
            assertEquals(
                listOf(
                    AccountStatusUiAction.ShowSuccess(
                        UiText.StringResource(R.string.account_status_delete_account_success)
                    ),
                    AccountStatusUiAction.NavigateToLogin
                ),
                emittedActions
            )
            collectJob.cancel()
        }

    @Test
    fun `handleConfirmDeleteAccount is ignored while already deleting`() = runTest(testDispatcher) {
        stateFlow.value = stateFlow.value.copy(isDeletingAccount = true)

        handler.handleConfirmDeleteAccount()
        advanceUntilIdle()

        coVerify(exactly = 0) { deleteAccountUseCase() }
    }

    @Test
    fun `handleConfirmDeleteAccount opens reauth sheet on RecentLoginRequiredException`() = runTest(testDispatcher) {
        val error = RecentLoginRequiredException()
        coEvery { deleteAccountUseCase() } returns Result.failure(error)
        every { accountStatusUiMapper.isRecentLoginRequired(error) } returns true

        val emittedActions = mutableListOf<AccountStatusUiAction>()
        val collectJob = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            actionsFlow.collect { emittedActions.add(it) }
        }

        handler.handleConfirmDeleteAccount()
        advanceUntilIdle()

        assertFalse(stateFlow.value.isDeletingAccount)
        assertTrue(stateFlow.value.showReauthenticateSheet)
        assertEquals("", stateFlow.value.reauthPasswordInput)
        assertNull(stateFlow.value.reauthPasswordError)
        assertNull(stateFlow.value.reauthGeneralError)
        assertTrue(emittedActions.isEmpty())
        collectJob.cancel()
    }

    @Test
    fun `handleConfirmDeleteAccount emits ShowError when RecentLoginRequiredException has no providers`() =
        runTest(testDispatcher) {
            val error = RecentLoginRequiredException()
            val mappedError = UiText.StringResource(R.string.account_status_delete_reauth_required)
            stateFlow.value = stateFlow.value.copy(linkedProviders = persistentListOf())
            coEvery { deleteAccountUseCase() } returns Result.failure(error)
            every { accountStatusUiMapper.isRecentLoginRequired(error) } returns true
            every { accountStatusUiMapper.mapDeleteAccountError(error) } returns mappedError

            val emittedActions = mutableListOf<AccountStatusUiAction>()
            val collectJob = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                actionsFlow.collect { emittedActions.add(it) }
            }

            handler.handleConfirmDeleteAccount()
            advanceUntilIdle()

            assertFalse(stateFlow.value.isDeletingAccount)
            assertFalse(stateFlow.value.showReauthenticateSheet)
            assertEquals(listOf(AccountStatusUiAction.ShowError(mappedError)), emittedActions)
            collectJob.cancel()
        }

    @Test
    fun `handleConfirmDeleteAccount emits ShowError on network or generic failure without NavigateToLogin`() =
        runTest(testDispatcher) {
            val error = AuthNetworkException()
            val mappedError = UiText.StringResource(R.string.account_status_error_network)
            coEvery { deleteAccountUseCase() } returns Result.failure(error)
            every { accountStatusUiMapper.isRecentLoginRequired(error) } returns false
            every { accountStatusUiMapper.mapDeleteAccountError(error) } returns mappedError

            val emittedActions = mutableListOf<AccountStatusUiAction>()
            val collectJob = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                actionsFlow.collect { emittedActions.add(it) }
            }

            handler.handleConfirmDeleteAccount()
            advanceUntilIdle()

            assertFalse(stateFlow.value.isDeletingAccount)
            assertEquals(listOf(AccountStatusUiAction.ShowError(mappedError)), emittedActions)
            collectJob.cancel()
        }

    @Test
    fun `handleDismissReauthenticateSheet closes sheet and clears inputs and errors`() {
        stateFlow.value = stateFlow.value.copy(
            showReauthenticateSheet = true,
            reauthPasswordInput = "secret",
            reauthPasswordError = UiText.StringResource(R.string.account_status_reauth_error_password_empty),
            reauthGeneralError = UiText.StringResource(R.string.account_status_reauth_error_generic)
        )

        handler.handleDismissReauthenticateSheet()

        assertFalse(stateFlow.value.showReauthenticateSheet)
        assertEquals("", stateFlow.value.reauthPasswordInput)
        assertNull(stateFlow.value.reauthPasswordError)
        assertNull(stateFlow.value.reauthGeneralError)
    }

    @Test
    fun `handleReauthPasswordChanged updates password and clears password and general errors`() {
        stateFlow.value = stateFlow.value.copy(
            reauthPasswordError = UiText.StringResource(R.string.account_status_reauth_error_password_empty),
            reauthGeneralError = UiText.StringResource(R.string.account_status_reauth_error_generic)
        )

        handler.handleReauthPasswordChanged("new-pass")

        assertEquals("new-pass", stateFlow.value.reauthPasswordInput)
        assertNull(stateFlow.value.reauthPasswordError)
        assertNull(stateFlow.value.reauthGeneralError)
    }

    @Test
    fun `handleSubmitReauthenticateWithPassword sets reauthPasswordError when password is blank`() {
        stateFlow.value = stateFlow.value.copy(showReauthenticateSheet = true, reauthPasswordInput = "   ")

        handler.handleSubmitReauthenticateWithPassword()

        assertEquals(
            UiText.StringResource(R.string.account_status_reauth_error_password_empty),
            stateFlow.value.reauthPasswordError
        )
        coVerify(exactly = 0) { reauthenticateWithEmailPasswordUseCase(any(), any()) }
    }

    @Test
    fun `handleSubmitReauthenticateWithPassword reauthenticates then deletes account`() = runTest(testDispatcher) {
        stateFlow.value = stateFlow.value.copy(
            showReauthenticateSheet = true,
            reauthPasswordInput = "secret123"
        )
        coEvery {
            reauthenticateWithEmailPasswordUseCase("alice@example.com", "secret123")
        } returns Result.success(Unit)
        coEvery { deleteAccountUseCase() } returns Result.success(Unit)

        val emittedActions = mutableListOf<AccountStatusUiAction>()
        val collectJob = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            actionsFlow.collect { emittedActions.add(it) }
        }

        handler.handleSubmitReauthenticateWithPassword()
        advanceUntilIdle()

        assertFalse(stateFlow.value.isReauthenticating)
        assertFalse(stateFlow.value.isDeletingAccount)
        assertFalse(stateFlow.value.showReauthenticateSheet)
        assertEquals("", stateFlow.value.reauthPasswordInput)
        assertEquals(
            listOf(
                AccountStatusUiAction.ShowSuccess(
                    UiText.StringResource(R.string.account_status_delete_account_success)
                ),
                AccountStatusUiAction.NavigateToLogin
            ),
            emittedActions
        )
        collectJob.cancel()
    }

    @Test
    fun `handleSubmitReauthenticateWithPassword sets reauthPasswordError on InvalidCredentialsException`() =
        runTest(testDispatcher) {
            val error = InvalidCredentialsException()
            val mappedError = UiText.StringResource(R.string.account_status_reauth_error_invalid_credentials)
            stateFlow.value = stateFlow.value.copy(
                showReauthenticateSheet = true,
                reauthPasswordInput = "wrong"
            )
            coEvery {
                reauthenticateWithEmailPasswordUseCase("alice@example.com", "wrong")
            } returns Result.failure(error)
            every { accountStatusUiMapper.isInvalidCredentialsError(error) } returns true
            every { accountStatusUiMapper.mapReauthenticateError(error) } returns mappedError

            handler.handleSubmitReauthenticateWithPassword()
            advanceUntilIdle()

            assertFalse(stateFlow.value.isReauthenticating)
            assertEquals(mappedError, stateFlow.value.reauthPasswordError)
            assertNull(stateFlow.value.reauthGeneralError)
        }

    @Test
    fun `handleSubmitReauthenticateWithPassword sets reauthGeneralError on AuthNetworkException`() =
        runTest(testDispatcher) {
            val error = AuthNetworkException()
            val mappedError = UiText.StringResource(R.string.account_status_error_network)
            stateFlow.value = stateFlow.value.copy(
                showReauthenticateSheet = true,
                reauthPasswordInput = "secret123"
            )
            coEvery {
                reauthenticateWithEmailPasswordUseCase("alice@example.com", "secret123")
            } returns Result.failure(error)
            every { accountStatusUiMapper.isInvalidCredentialsError(error) } returns false
            every { accountStatusUiMapper.mapReauthenticateError(error) } returns mappedError

            handler.handleSubmitReauthenticateWithPassword()
            advanceUntilIdle()

            assertFalse(stateFlow.value.isReauthenticating)
            assertNull(stateFlow.value.reauthPasswordError)
            assertEquals(mappedError, stateFlow.value.reauthGeneralError)
        }

    @Test
    fun `handleSubmitReauthenticateWithPassword sets reauthGeneralError when post-reauth deletion fails`() =
        runTest(testDispatcher) {
            val deleteError = AuthNetworkException()
            val mappedError = UiText.StringResource(R.string.account_status_error_network)
            stateFlow.value = stateFlow.value.copy(
                showReauthenticateSheet = true,
                reauthPasswordInput = "secret123"
            )
            coEvery {
                reauthenticateWithEmailPasswordUseCase("alice@example.com", "secret123")
            } returns Result.success(Unit)
            coEvery { deleteAccountUseCase() } returns Result.failure(deleteError)
            every { accountStatusUiMapper.mapDeleteAccountError(deleteError) } returns mappedError

            val emittedActions = mutableListOf<AccountStatusUiAction>()
            val collectJob = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                actionsFlow.collect { emittedActions.add(it) }
            }

            handler.handleSubmitReauthenticateWithPassword()
            advanceUntilIdle()

            assertFalse(stateFlow.value.isDeletingAccount)
            assertFalse(stateFlow.value.isReauthenticating)
            assertTrue(stateFlow.value.showReauthenticateSheet)
            assertEquals(mappedError, stateFlow.value.reauthGeneralError)
            assertTrue(emittedActions.isEmpty())
            collectJob.cancel()
        }

    @Test
    fun `handleReauthenticateGoogle reauthenticates then deletes account and emits ShowSuccess and NavigateToLogin`() =
        runTest(testDispatcher) {
            stateFlow.value = stateFlow.value.copy(showReauthenticateSheet = true)
            coEvery { reauthenticateWithGoogleUseCase("google-id-token") } returns Result.success(Unit)
            coEvery { deleteAccountUseCase() } returns Result.success(Unit)

            val emittedActions = mutableListOf<AccountStatusUiAction>()
            val collectJob = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                actionsFlow.collect { emittedActions.add(it) }
            }

            handler.handleReauthenticateGoogle("google-id-token")
            advanceUntilIdle()

            assertFalse(stateFlow.value.isReauthenticating)
            assertFalse(stateFlow.value.isDeletingAccount)
            assertFalse(stateFlow.value.showReauthenticateSheet)
            assertEquals(
                listOf(
                    AccountStatusUiAction.ShowSuccess(
                        UiText.StringResource(R.string.account_status_delete_account_success)
                    ),
                    AccountStatusUiAction.NavigateToLogin
                ),
                emittedActions
            )
            collectJob.cancel()
        }

    @Test
    fun `handleReauthenticateGoogle records telemetry and sets reauthGeneralError on UserMismatchException`() =
        runTest(testDispatcher) {
            mockkStatic(::recordDiagnosticException)
            every { recordDiagnosticException(any(), any()) } returns Unit

            val error = UserMismatchException()
            val mappedError = UiText.StringResource(R.string.account_status_reauth_error_user_mismatch)
            stateFlow.value = stateFlow.value.copy(showReauthenticateSheet = true)
            coEvery { reauthenticateWithGoogleUseCase("wrong-token") } returns Result.failure(error)
            every { accountStatusUiMapper.mapReauthenticateError(error) } returns mappedError

            handler.handleReauthenticateGoogle("wrong-token")
            advanceUntilIdle()

            assertFalse(stateFlow.value.isReauthenticating)
            assertEquals(mappedError, stateFlow.value.reauthGeneralError)
            verify(exactly = 1) {
                recordDiagnosticException(
                    throwable = error,
                    customKeys = mapOf(
                        "auth_provider" to "google",
                        "credential_stage" to "reauth_google_use_case"
                    )
                )
            }
        }
}
