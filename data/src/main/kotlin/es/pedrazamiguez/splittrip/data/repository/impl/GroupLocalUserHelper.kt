package es.pedrazamiguez.splittrip.data.repository.impl

import es.pedrazamiguez.splittrip.domain.datasource.local.LocalUserDataSource
import es.pedrazamiguez.splittrip.domain.model.Group
import es.pedrazamiguez.splittrip.domain.model.User

internal class GroupLocalUserHelper(
    private val localUserDataSource: LocalUserDataSource
) {

    suspend fun savePendingUsersNonDestructively(pendingUsers: List<User>) {
        val distinctPending = pendingUsers
            .filter { it.isPending }
            .distinctBy { it.userId }
        if (distinctPending.isEmpty()) return

        val existingById = localUserDataSource
            .getUsersByIds(distinctPending.map { it.userId })
            .associateBy { it.userId }

        val mergedUsers = distinctPending.map { incoming ->
            val existing = existingById[incoming.userId]
            if (existing != null) {
                existing.copy(
                    email = incoming.email.ifBlank { existing.email },
                    displayName = existing.displayName?.takeIf { it.isNotBlank() }
                        ?: incoming.displayName?.takeIf { it.isNotBlank() },
                    createdAt = existing.createdAt ?: incoming.createdAt,
                    isPending = true
                )
            } else {
                incoming
            }
        }

        localUserDataSource.saveUsers(mergedUsers)
    }

    suspend fun anonymizeDeletedMembers(groups: List<Group>) {
        val deletedIds = groups.flatMap { it.deletedMemberIds }.distinct()
        if (deletedIds.isEmpty()) return
        val placeholders = deletedIds.map { userId ->
            User(
                userId = userId,
                email = "",
                displayName = null,
                profileImagePath = null,
                bio = null,
                isPending = false,
                isDeleted = true
            )
        }
        localUserDataSource.saveUsers(placeholders)
    }
}
