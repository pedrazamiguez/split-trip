package es.pedrazamiguez.splittrip.domain.repository

import es.pedrazamiguez.splittrip.domain.model.Group
import es.pedrazamiguez.splittrip.domain.model.User
import kotlinx.coroutines.flow.Flow

interface GroupRepository {
    /**
     * Creates a new group.
     *
     * Offline-first: saves [pendingUsers] non-destructively and the group to
     * Room immediately, then persists the group, members, and [pendingUsers]
     * atomically inside a single Firestore write batch.
     *
     * @param group The group to create.
     * @param pendingUsers Unregistered pending user placeholders referenced by [group].
     * @return The generated group ID.
     */
    suspend fun createGroup(
        group: Group,
        pendingUsers: List<User> = emptyList()
    ): String
    suspend fun getGroupById(groupId: String): Group?
    suspend fun getGroupByIdLocal(groupId: String): Group?
    fun getGroupByIdFlow(groupId: String): Flow<Group?>
    suspend fun updateGroup(group: Group)
    suspend fun deleteGroup(groupId: String)
    fun getAllGroupsFlow(): Flow<List<Group>>
    suspend fun reconcileUnregisteredUser(pendingUserId: String, activeUserId: String)

    /**
     * Removes the current user from the group.
     *
     * Offline-first: saves the updated group (with the user removed from members) to
     * Room immediately, then syncs to Firestore in the background.
     *
     * @param groupId The ID of the group to leave.
     */
    suspend fun leaveGroup(groupId: String)

    /**
     * Adds new members to an existing group.
     *
     * Offline-first: saves [pendingUsers] non-destructively and the updated group
     * (with new members appended) to Room immediately, then persists member additions
     * and [pendingUsers] atomically inside a single Firestore write batch.
     *
     * @param groupId The ID of the group to add members to.
     * @param newMemberIds The IDs of the new members to add.
     * @param pendingUsers Unregistered pending user placeholders among [newMemberIds].
     */
    suspend fun addMembers(
        groupId: String,
        newMemberIds: List<String>,
        pendingUsers: List<User> = emptyList()
    )

    /**
     * Removes a member from a group.
     *
     * Offline-first: saves the updated group (with the user removed from members) to
     * Room immediately, then syncs to Firestore in the background.
     *
     * @param groupId The ID of the group to remove the member from.
     * @param userId The ID of the user to remove.
     */
    suspend fun removeMember(groupId: String, userId: String)

    /**
     * Checks whether at least one remote group in Firestore currently references
     * [pendingUserId] in its `memberIds` array.
     *
     * Remote-only check: local Room cache only tracks groups for the active
     * authenticated user, never unregistered pending user placeholders.
     * Propagates remote/network exceptions to the caller.
     *
     * @param pendingUserId Deterministic pending user ID (`pending_<sha256>`).
     * @return `true` if one or more groups reference [pendingUserId], `false` otherwise.
     */
    suspend fun hasPendingGroups(pendingUserId: String): Boolean
}
