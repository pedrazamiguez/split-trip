package es.pedrazamiguez.splittrip.domain.usecase.auth

import es.pedrazamiguez.splittrip.domain.exception.AuthNetworkException
import es.pedrazamiguez.splittrip.domain.exception.RecentLoginRequiredException
import es.pedrazamiguez.splittrip.domain.repository.UserPreferenceRepository
import es.pedrazamiguez.splittrip.domain.service.AuthenticationService
import es.pedrazamiguez.splittrip.domain.service.LocalDatabaseCleanerService
import es.pedrazamiguez.splittrip.domain.service.ProfileImageStorageService
import es.pedrazamiguez.splittrip.domain.service.SyncTeardownService
import es.pedrazamiguez.splittrip.domain.usecase.auth.impl.DeleteAccountUseCaseImpl
import es.pedrazamiguez.splittrip.domain.usecase.notification.UnregisterDeviceTokenUseCase
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.coVerifyOrder
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test

class DeleteAccountUseCaseTest {

    private lateinit var unregisterDeviceTokenUseCase: UnregisterDeviceTokenUseCase
    private lateinit var localDatabaseCleaner: LocalDatabaseCleanerService
    private lateinit var authenticationService: AuthenticationService
    private lateinit var userPreferenceRepository: UserPreferenceRepository
    private lateinit var syncTeardownService: SyncTeardownService
    private lateinit var profileImageStorageService: ProfileImageStorageService
    private lateinit var useCase: DeleteAccountUseCase

    @BeforeEach
    fun setUp() {
        unregisterDeviceTokenUseCase = mockk(relaxed = true)
        localDatabaseCleaner = mockk(relaxed = true)
        authenticationService = mockk()
        userPreferenceRepository = mockk(relaxed = true)
        syncTeardownService = mockk(relaxed = true)
        profileImageStorageService = mockk(relaxed = true)
        useCase = DeleteAccountUseCaseImpl(
            unregisterDeviceTokenUseCase = unregisterDeviceTokenUseCase,
            localDatabaseCleaner = localDatabaseCleaner,
            authenticationService = authenticationService,
            userPreferenceRepository = userPreferenceRepository,
            syncTeardownService = syncTeardownService,
            profileImageStorageService = profileImageStorageService
        )
    }

    @Test
    fun `executes delete, pref clear, sign-out flag, teardown, avatar delete, and Room clear in order`() =
        runTest {
            every { authenticationService.currentUserId() } returns "user-123"
            coEvery { authenticationService.deleteAccount() } returns Result.success(Unit)

            val result = useCase()

            assertTrue(result.isSuccess)
            coVerify(exactly = 0) { unregisterDeviceTokenUseCase() }
            coVerifyOrder {
                authenticationService.currentUserId()
                authenticationService.deleteAccount()
                userPreferenceRepository.clearForUser("user-123")
                userPreferenceRepository.setHasSignedOut(true)
                syncTeardownService.teardownAll()
                profileImageStorageService.deleteLocalAvatar("user-123")
                localDatabaseCleaner.clearAll()
            }
        }

    @Test
    fun `returns failure without modifying local state when deleteAccount fails with RecentLoginRequiredException`() =
        runTest {
            val error = RecentLoginRequiredException()
            every { authenticationService.currentUserId() } returns "user-123"
            coEvery { authenticationService.deleteAccount() } returns Result.failure(error)

            val result = useCase()

            assertTrue(result.isFailure)
            assertEquals(error, result.exceptionOrNull())
            coVerify(exactly = 0) { unregisterDeviceTokenUseCase() }
            coVerify(exactly = 0) { userPreferenceRepository.clearForUser(any()) }
            coVerify(exactly = 0) { userPreferenceRepository.setHasSignedOut(any()) }
            coVerify(exactly = 0) { syncTeardownService.teardownAll() }
            coVerify(exactly = 0) { profileImageStorageService.deleteLocalAvatar(any()) }
            coVerify(exactly = 0) { localDatabaseCleaner.clearAll() }
        }

    @Test
    fun `returns failure without modifying local state when deleteAccount fails with AuthNetworkException`() =
        runTest {
            val error = AuthNetworkException()
            every { authenticationService.currentUserId() } returns "user-123"
            coEvery { authenticationService.deleteAccount() } returns Result.failure(error)

            val result = useCase()

            assertTrue(result.isFailure)
            assertEquals(error, result.exceptionOrNull())
            coVerify(exactly = 0) { userPreferenceRepository.clearForUser(any()) }
            coVerify(exactly = 0) { userPreferenceRepository.setHasSignedOut(any()) }
            coVerify(exactly = 0) { syncTeardownService.teardownAll() }
            coVerify(exactly = 0) { profileImageStorageService.deleteLocalAvatar(any()) }
            coVerify(exactly = 0) { localDatabaseCleaner.clearAll() }
        }

    @Test
    fun `completes Room teardown even if clearForUser or deleteLocalAvatar throws`() = runTest {
        every { authenticationService.currentUserId() } returns "user-123"
        coEvery { authenticationService.deleteAccount() } returns Result.success(Unit)
        coEvery { userPreferenceRepository.clearForUser("user-123") } throws RuntimeException("DataStore error")
        coEvery { profileImageStorageService.deleteLocalAvatar("user-123") } throws RuntimeException("Disk error")

        val result = useCase()

        assertTrue(result.isSuccess)
        coVerify(exactly = 1) { userPreferenceRepository.setHasSignedOut(true) }
        coVerify(exactly = 1) { syncTeardownService.teardownAll() }
        coVerify(exactly = 1) { localDatabaseCleaner.clearAll() }
    }

    @Test
    fun `returns failure if localDatabaseCleaner throws after deleteAccount succeeds`() = runTest {
        every { authenticationService.currentUserId() } returns "user-123"
        coEvery { authenticationService.deleteAccount() } returns Result.success(Unit)
        coEvery { localDatabaseCleaner.clearAll() } throws RuntimeException("Room error")

        val result = useCase()

        assertTrue(result.isFailure)
        assertEquals("Room error", result.exceptionOrNull()?.message)
    }

    @Test
    fun `skips clearForUser and deleteLocalAvatar when currentUserId is null before delete`() = runTest {
        every { authenticationService.currentUserId() } returns null
        coEvery { authenticationService.deleteAccount() } returns Result.success(Unit)

        val result = useCase()

        assertTrue(result.isSuccess)
        coVerify(exactly = 0) { userPreferenceRepository.clearForUser(any()) }
        coVerify(exactly = 0) { profileImageStorageService.deleteLocalAvatar(any()) }
        coVerify(exactly = 1) { userPreferenceRepository.setHasSignedOut(true) }
        coVerify(exactly = 1) { syncTeardownService.teardownAll() }
        coVerify(exactly = 1) { localDatabaseCleaner.clearAll() }
    }
}
