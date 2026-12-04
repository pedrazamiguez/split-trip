package es.pedrazamiguez.splittrip.domain.usecase.user.impl

import es.pedrazamiguez.splittrip.domain.model.User
import es.pedrazamiguez.splittrip.domain.repository.GroupRepository
import es.pedrazamiguez.splittrip.domain.repository.UserRepository
import es.pedrazamiguez.splittrip.domain.usecase.user.CheckPendingReconciliationUseCase
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.withTimeout

private const val DEFAULT_RECONCILIATION_TIMEOUT_MS = 5_000L

class CheckPendingReconciliationUseCaseImpl(
    private val userRepository: UserRepository,
    private val groupRepository: GroupRepository,
    private val timeoutMs: Long = DEFAULT_RECONCILIATION_TIMEOUT_MS
) : CheckPendingReconciliationUseCase {
    @Suppress("TooGenericExceptionCaught")
    override suspend operator fun invoke(email: String): Result<Boolean> {
        val candidatePendingUserIds = User.generateCandidatePendingUserIds(email)
        return try {
            val hasPendingGroups = withTimeout(timeoutMs) {
                evaluatePendingReconciliation(candidatePendingUserIds)
            }
            Result.success(hasPendingGroups)
        } catch (e: TimeoutCancellationException) {
            Result.failure(e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private suspend fun evaluatePendingReconciliation(candidatePendingUserIds: List<String>): Boolean {
        val hasMatchingGroup = candidatePendingUserIds.any { pendingUserId ->
            groupRepository.hasPendingGroups(pendingUserId)
        }
        if (hasMatchingGroup) {
            return true
        }
        cleanupOrphanedPendingUsers(candidatePendingUserIds)
        return false
    }

    @Suppress("TooGenericExceptionCaught")
    private suspend fun cleanupOrphanedPendingUsers(candidatePendingUserIds: List<String>) {
        val existingPendingUsers = try {
            userRepository.getUsersByIds(candidatePendingUserIds)
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            return
        }

        existingPendingUsers.keys.forEach { orphanedUserId ->
            try {
                userRepository.deletePendingUser(orphanedUserId)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                // Best-effort cleanup: ignore failures so orphaned placeholder errors never block login.
            }
        }
    }
}
