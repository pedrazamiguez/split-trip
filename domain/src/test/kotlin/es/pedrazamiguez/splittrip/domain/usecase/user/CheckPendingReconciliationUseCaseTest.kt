package es.pedrazamiguez.splittrip.domain.usecase.user

import es.pedrazamiguez.splittrip.domain.model.User
import es.pedrazamiguez.splittrip.domain.repository.GroupRepository
import es.pedrazamiguez.splittrip.domain.repository.UserRepository
import es.pedrazamiguez.splittrip.domain.usecase.user.impl.CheckPendingReconciliationUseCaseImpl
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

class CheckPendingReconciliationUseCaseTest {

    private lateinit var userRepository: UserRepository
    private lateinit var groupRepository: GroupRepository
    private lateinit var useCase: CheckPendingReconciliationUseCase

    @BeforeEach
    fun setUp() {
        userRepository = mockk()
        groupRepository = mockk()
        useCase = CheckPendingReconciliationUseCaseImpl(
            userRepository = userRepository,
            groupRepository = groupRepository
        )
    }

    @Nested
    inner class Invoke {

        @Test
        fun `returns true when pending user has at least one matching group`() = runTest {
            // Given
            val email = "pending@example.com"
            val pendingUserId = User.generatePendingUserId(email)
            coEvery { groupRepository.hasPendingGroups(pendingUserId) } returns true

            // When
            val result = useCase(email)

            // Then
            assertTrue(result.isSuccess)
            assertEquals(true, result.getOrNull())
            coVerify(exactly = 0) { userRepository.getUsersByIds(any()) }
            coVerify(exactly = 0) { userRepository.deletePendingUser(any()) }
        }

        @Test
        fun `returns true when canonical Gmail variant has a matching group even if exact pending ID has none`() =
            runTest {
                // Given
                val email = "pedraza.miguez@gmail.com"
                val exactId = User.generatePendingUserId(email)
                val canonicalId = User.generatePendingUserId(User.canonicalizeEmail(email))
                coEvery { groupRepository.hasPendingGroups(exactId) } returns false
                coEvery { groupRepository.hasPendingGroups(canonicalId) } returns true

                // When
                val result = useCase(email)

                // Then
                assertTrue(result.isSuccess)
                assertEquals(true, result.getOrNull())
                coVerify(exactly = 0) { userRepository.getUsersByIds(any()) }
                coVerify(exactly = 0) { userRepository.deletePendingUser(any()) }
            }

        @Test
        fun `returns false and silently deletes orphaned pending user when no groups match`() = runTest {
            // Given
            val email = "orphaned@example.com"
            val pendingUserId = User.generatePendingUserId(email)
            val mockUser: User = mockk()
            coEvery { groupRepository.hasPendingGroups(pendingUserId) } returns false
            coEvery { userRepository.getUsersByIds(listOf(pendingUserId)) } returns mapOf(pendingUserId to mockUser)
            coEvery { userRepository.deletePendingUser(pendingUserId) } returns Result.success(Unit)

            // When
            val result = useCase(email)

            // Then
            assertTrue(result.isSuccess)
            assertEquals(false, result.getOrNull())
            coVerify(exactly = 1) { userRepository.deletePendingUser(pendingUserId) }
        }

        @Test
        fun `returns false and silently deletes orphaned exact and canonical pending users when no groups match`() =
            runTest {
                // Given
                val email = "pedraza.miguez@gmail.com"
                val exactId = User.generatePendingUserId(email)
                val canonicalId = User.generatePendingUserId(User.canonicalizeEmail(email))
                val mockExactUser: User = mockk()
                val mockCanonicalUser: User = mockk()
                coEvery { groupRepository.hasPendingGroups(exactId) } returns false
                coEvery { groupRepository.hasPendingGroups(canonicalId) } returns false
                coEvery { userRepository.getUsersByIds(listOf(exactId, canonicalId)) } returns mapOf(
                    exactId to mockExactUser,
                    canonicalId to mockCanonicalUser
                )
                coEvery { userRepository.deletePendingUser(exactId) } returns Result.success(Unit)
                coEvery { userRepository.deletePendingUser(canonicalId) } returns Result.success(Unit)

                // When
                val result = useCase(email)

                // Then
                assertTrue(result.isSuccess)
                assertEquals(false, result.getOrNull())
                coVerify(exactly = 1) { userRepository.deletePendingUser(exactId) }
                coVerify(exactly = 1) { userRepository.deletePendingUser(canonicalId) }
            }

        @Test
        fun `returns false without deleting when no groups and no pending user profile exist`() = runTest {
            // Given
            val email = "no_pending@example.com"
            val pendingUserId = User.generatePendingUserId(email)
            coEvery { groupRepository.hasPendingGroups(pendingUserId) } returns false
            coEvery { userRepository.getUsersByIds(listOf(pendingUserId)) } returns emptyMap()

            // When
            val result = useCase(email)

            // Then
            assertTrue(result.isSuccess)
            assertEquals(false, result.getOrNull())
            coVerify(exactly = 0) { userRepository.deletePendingUser(any()) }
        }

        @Test
        fun `returns false even if best-effort orphaned pending user deletion fails`() = runTest {
            // Given
            val email = "delete_error@example.com"
            val pendingUserId = User.generatePendingUserId(email)
            val mockUser: User = mockk()
            coEvery { groupRepository.hasPendingGroups(pendingUserId) } returns false
            coEvery { userRepository.getUsersByIds(listOf(pendingUserId)) } returns mapOf(pendingUserId to mockUser)
            coEvery { userRepository.deletePendingUser(pendingUserId) } throws RuntimeException("delete failed")

            // When
            val throwingResult = useCase(email)

            // Then
            assertTrue(throwingResult.isSuccess)
            assertEquals(false, throwingResult.getOrNull())

            // Given Result.failure return
            coEvery { userRepository.deletePendingUser(pendingUserId) } returns
                Result.failure(RuntimeException("delete failure result"))

            // When
            val failureResult = useCase(email)

            // Then
            assertTrue(failureResult.isSuccess)
            assertEquals(false, failureResult.getOrNull())
        }

        @Test
        fun `returns false even if best-effort orphaned pending user lookup fails`() = runTest {
            // Given
            val email = "lookup_error@example.com"
            val pendingUserId = User.generatePendingUserId(email)
            coEvery { groupRepository.hasPendingGroups(pendingUserId) } returns false
            coEvery { userRepository.getUsersByIds(listOf(pendingUserId)) } throws RuntimeException("lookup failed")

            // When
            val result = useCase(email)

            // Then
            assertTrue(result.isSuccess)
            assertEquals(false, result.getOrNull())
            coVerify(exactly = 0) { userRepository.deletePendingUser(any()) }
        }

        @Test
        fun `returns failure when group repository check fails`() = runTest {
            // Given
            val email = "error@example.com"
            val pendingUserId = User.generatePendingUserId(email)
            val exception = RuntimeException("Firestore lookup failed")
            coEvery { groupRepository.hasPendingGroups(pendingUserId) } throws exception

            // When
            val result = useCase(email)

            // Then
            assertTrue(result.isFailure)
            assertTrue(result.exceptionOrNull() is RuntimeException)
            assertEquals(exception.message, result.exceptionOrNull()?.message)
            coVerify(exactly = 0) { userRepository.deletePendingUser(any()) }
        }

        @Test
        fun `returns failure with TimeoutCancellationException when group repository check exceeds timeout`() =
            runTest {
                // Given
                val email = "timeout@example.com"
                val pendingUserId = User.generatePendingUserId(email)
                val timedUseCase = CheckPendingReconciliationUseCaseImpl(
                    userRepository = userRepository,
                    groupRepository = groupRepository,
                    timeoutMs = 1_000L
                )
                coEvery { groupRepository.hasPendingGroups(pendingUserId) } coAnswers {
                    delay(10_000L)
                    false
                }

                // When
                val result = timedUseCase(email)

                // Then
                assertTrue(result.isFailure)
                assertTrue(result.exceptionOrNull() is TimeoutCancellationException)
            }

        @Test
        fun `rethrows CancellationException when caller coroutine is cancelled`() = runTest {
            // Given
            val email = "cancelled@example.com"
            val pendingUserId = User.generatePendingUserId(email)
            val started = CompletableDeferred<Unit>()
            coEvery { groupRepository.hasPendingGroups(pendingUserId) } coAnswers {
                started.complete(Unit)
                awaitCancellation()
            }
            var returnedResult: Result<Boolean>? = null

            // When
            val job = launch {
                returnedResult = useCase(email)
            }
            started.await()
            job.cancelAndJoin()

            // Then
            assertTrue(job.isCancelled)
            assertNull(returnedResult)
        }
    }
}
