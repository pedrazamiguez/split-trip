package es.pedrazamiguez.splittrip.data.repository.impl

import android.util.Log
import es.pedrazamiguez.splittrip.data.local.datastore.UserPreferences
import es.pedrazamiguez.splittrip.domain.datasource.cloud.CloudNotificationDataSource
import es.pedrazamiguez.splittrip.domain.service.AuthenticationService
import io.mockk.Ordering
import io.mockk.Runs
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.just
import io.mockk.mockk
import java.io.IOException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import timber.log.Timber

@OptIn(ExperimentalCoroutinesApi::class)
@DisplayName("NotificationRepositoryImpl")
class NotificationRepositoryImplTest {

    private val testDispatcher = StandardTestDispatcher()

    private lateinit var cloudDataSource: CloudNotificationDataSource
    private lateinit var userPreferences: UserPreferences
    private lateinit var authenticationService: AuthenticationService
    private lateinit var repository: NotificationRepositoryImpl

    private data class LogEntry(val priority: Int, val message: String, val throwable: Throwable?)
    private val logEntries = mutableListOf<LogEntry>()
    private val testTree = object : Timber.Tree() {
        override fun log(priority: Int, tag: String?, message: String, t: Throwable?) {
            logEntries.add(LogEntry(priority, message, t))
        }
    }

    @BeforeEach
    fun setUp() {
        cloudDataSource = mockk(relaxed = true)
        userPreferences = mockk(relaxed = true)
        authenticationService = mockk()
        every { authenticationService.currentUserId() } returns "user-123"
        repository = NotificationRepositoryImpl(
            cloudNotificationDataSource = cloudDataSource,
            userPreferences = userPreferences,
            authenticationService = authenticationService,
            ioDispatcher = testDispatcher
        )
        Timber.plant(testTree)
    }

    @AfterEach
    fun tearDown() {
        Timber.uproot(testTree)
        logEntries.clear()
    }

    @Nested
    @DisplayName("registerDeviceToken")
    inner class RegisterDeviceToken {

        @Test
        fun `delegates registration to cloud data source`() = runTest(testDispatcher) {
            coEvery { cloudDataSource.registerDeviceToken("token-1") } just Runs

            repository.registerDeviceToken("token-1")

            coVerify { cloudDataSource.registerDeviceToken("token-1") }
        }

        @Test
        fun `clears pending token after successful registration`() = runTest(testDispatcher) {
            coEvery { cloudDataSource.registerDeviceToken(any()) } just Runs

            repository.registerDeviceToken("token-1")

            coVerify { userPreferences.setPendingFcmToken(null) }
        }

        @Test
        fun `triggers fire-and-forget stale cleanup after registration`() = runTest(testDispatcher) {
            coEvery { cloudDataSource.registerDeviceToken(any()) } just Runs
            coEvery { cloudDataSource.removeStaleDevices() } just Runs

            repository.registerDeviceToken("token-1")
            advanceUntilIdle()

            coVerify(exactly = 1) { cloudDataSource.removeStaleDevices() }
        }

        @Test
        fun `stale cleanup failure does not propagate`() = runTest(testDispatcher) {
            coEvery { cloudDataSource.registerDeviceToken(any()) } just Runs
            coEvery { cloudDataSource.removeStaleDevices() } throws RuntimeException("Cleanup failed")

            repository.registerDeviceToken("token-1")
            advanceUntilIdle()

            // Registration succeeded, cleanup failure was caught silently
            coVerify { cloudDataSource.registerDeviceToken("token-1") }
            coVerify { cloudDataSource.removeStaleDevices() }
        }
    }

    @Nested
    @DisplayName("registerDeviceTokenWithRetry")
    inner class RegisterDeviceTokenWithRetry {

        @Test
        fun `persists token immediately before attempting registration`() = runTest(testDispatcher) {
            coEvery { cloudDataSource.registerDeviceToken("token-1") } just Runs

            repository.registerDeviceTokenWithRetry("token-1")
            advanceUntilIdle()

            // savePendingToken called first, then cleared on success
            coVerify(ordering = Ordering.ORDERED) {
                userPreferences.setPendingFcmToken("token-1")
                cloudDataSource.registerDeviceToken("token-1")
                userPreferences.setPendingFcmToken(null)
            }
        }

        @Test
        fun `succeeds on first attempt and clears pending token`() = runTest(testDispatcher) {
            coEvery { cloudDataSource.registerDeviceToken("token-1") } just Runs

            repository.registerDeviceTokenWithRetry("token-1")
            advanceUntilIdle()

            coVerify(exactly = 1) { cloudDataSource.registerDeviceToken("token-1") }
            coVerify { userPreferences.setPendingFcmToken(null) }
        }

        @Test
        fun `succeeds after transient failure with retry`() = runTest(testDispatcher) {
            var callCount = 0
            coEvery { cloudDataSource.registerDeviceToken("token-1") } answers {
                callCount++
                if (callCount < 3) throw IOException("Network error")
            }

            repository.registerDeviceTokenWithRetry("token-1")
            advanceUntilIdle()

            coVerify(exactly = 3) { cloudDataSource.registerDeviceToken("token-1") }
            coVerify { userPreferences.setPendingFcmToken(null) }
        }

        @Test
        fun `preserves pending token after all retries exhausted`() = runTest(testDispatcher) {
            coEvery { cloudDataSource.registerDeviceToken(any()) } throws IOException("Persistent failure")

            repository.registerDeviceTokenWithRetry("token-1")
            advanceUntilIdle()

            coVerify(exactly = NotificationRepositoryImpl.MAX_RETRIES) {
                cloudDataSource.registerDeviceToken("token-1")
            }
            // Token was persisted first and never cleared (no successful registration)
            coVerify(exactly = 1) { userPreferences.setPendingFcmToken("token-1") }
            coVerify(exactly = 0) { userPreferences.setPendingFcmToken(null) }
            assertEquals(NotificationRepositoryImpl.MAX_RETRIES, logEntries.count { it.priority == Log.WARN })
            assertEquals(1, logEntries.count { it.priority == Log.ERROR })
        }

        @Test
        fun `does not delay after final failed attempt`() = runTest(testDispatcher) {
            coEvery { cloudDataSource.registerDeviceToken(any()) } throws RuntimeException("Failure")

            repository.registerDeviceTokenWithRetry("token-1")
            advanceUntilIdle()

            // All retries attempted, token persisted — no hanging delay at the end
            coVerify(exactly = NotificationRepositoryImpl.MAX_RETRIES) {
                cloudDataSource.registerDeviceToken("token-1")
            }
        }

        @Test
        fun `saves pending token and skips cloud registration when user is not logged in`() = runTest(testDispatcher) {
            every { authenticationService.currentUserId() } returns null

            repository.registerDeviceTokenWithRetry("token-1")
            advanceUntilIdle()

            coVerify(exactly = 1) { userPreferences.setPendingFcmToken("token-1") }
            coVerify(exactly = 0) { userPreferences.setPendingFcmToken(null) }
            coVerify(exactly = 0) { cloudDataSource.registerDeviceToken(any()) }
            coVerify(exactly = 0) { cloudDataSource.removeStaleDevices() }
        }

        @Test
        fun `does not emit warn or error logs when user is not logged in`() = runTest(testDispatcher) {
            every { authenticationService.currentUserId() } returns null

            repository.registerDeviceTokenWithRetry("token-1")
            advanceUntilIdle()

            assertTrue(logEntries.none { it.priority >= Log.WARN })
            assertTrue(logEntries.any { it.priority == Log.DEBUG })
        }

        @Test
        fun `stops retrying without error log if user signs out during backoff delay`() = runTest(testDispatcher) {
            every { authenticationService.currentUserId() } returnsMany listOf("user-123", null)
            coEvery { cloudDataSource.registerDeviceToken("token-1") } throws IOException("Transient network error")

            repository.registerDeviceTokenWithRetry("token-1")
            advanceUntilIdle()

            coVerify(exactly = 1) { userPreferences.setPendingFcmToken("token-1") }
            coVerify(exactly = 1) { cloudDataSource.registerDeviceToken("token-1") }
            coVerify(exactly = 0) { userPreferences.setPendingFcmToken(null) }
            assertTrue(logEntries.count { it.priority == Log.WARN } == 1)
            assertTrue(logEntries.none { it.priority >= Log.ERROR })
        }

        @Test
        fun `emits warn and error logs when authenticated registration exhausts all retries`() = runTest(
            testDispatcher
        ) {
            every { authenticationService.currentUserId() } returns "user-123"
            coEvery { cloudDataSource.registerDeviceToken(any()) } throws IOException("Persistent failure")

            repository.registerDeviceTokenWithRetry("token-1")
            advanceUntilIdle()

            assertEquals(NotificationRepositoryImpl.MAX_RETRIES, logEntries.count { it.priority == Log.WARN })
            assertEquals(1, logEntries.count { it.priority == Log.ERROR })
        }
    }

    @Nested
    @DisplayName("unregisterCurrentDevice")
    inner class UnregisterCurrentDevice {

        @Test
        fun `delegates to cloud data source`() = runTest(testDispatcher) {
            coEvery { cloudDataSource.unregisterCurrentDevice() } just Runs

            repository.unregisterCurrentDevice()

            coVerify { cloudDataSource.unregisterCurrentDevice() }
        }
    }

    @Nested
    @DisplayName("removeStaleDevices")
    inner class RemoveStaleDevices {

        @Test
        fun `delegates to cloud data source`() = runTest(testDispatcher) {
            coEvery { cloudDataSource.removeStaleDevices() } just Runs

            repository.removeStaleDevices()

            coVerify { cloudDataSource.removeStaleDevices() }
        }

        @Test
        fun `propagates exceptions on direct invocation`() = runTest(testDispatcher) {
            coEvery { cloudDataSource.removeStaleDevices() } throws RuntimeException("Error")

            assertThrows<RuntimeException> {
                repository.removeStaleDevices()
            }

            coVerify { cloudDataSource.removeStaleDevices() }
        }
    }

    @Nested
    @DisplayName("pending token persistence")
    inner class PendingTokenPersistence {

        @Test
        fun `savePendingToken delegates to UserPreferences`() = runTest(testDispatcher) {
            repository.savePendingToken("token-1")

            coVerify { userPreferences.setPendingFcmToken("token-1") }
        }

        @Test
        fun `clearPendingToken sets null in UserPreferences`() = runTest(testDispatcher) {
            repository.clearPendingToken()

            coVerify { userPreferences.setPendingFcmToken(null) }
        }

        @Test
        fun `getPendingTokenFlow returns flow from UserPreferences`() = runTest(testDispatcher) {
            every { userPreferences.pendingFcmToken } returns flowOf("pending-token")

            val result = mutableListOf<String?>()
            repository.getPendingTokenFlow().collect { result.add(it) }

            assertEquals(listOf("pending-token"), result)
        }
    }
}
