package es.pedrazamiguez.splittrip.domain.datasource.cloud

import es.pedrazamiguez.splittrip.domain.model.Group
import es.pedrazamiguez.splittrip.domain.model.MembershipRemovalEvent
import es.pedrazamiguez.splittrip.domain.model.User
import kotlinx.coroutines.flow.Flow

@Suppress("TooManyFunctions")
interface CloudGroupDataSource {
    /**
     * Creates a group in Firestore along with member documents and any unregistered
     * [pendingUsers] inside a single atomic WriteBatch.
     *
     * Pending user documents use non-destructive merge semantics so existing non-blank
     * `displayName` and `createdAt` metadata are preserved while `isPending = true` is set.
     *
     * @param group The group to create.
     * @param pendingUsers Unregistered pending user placeholders referenced by [group].
     * @return The created group ID.
     */
    suspend fun createGroup(
        group: Group,
        pendingUsers: List<User> = emptyList()
    ): String
    suspend fun getGroupById(groupId: String): Group?
    suspend fun updateGroup(group: Group)
    suspend fun deleteGroup(groupId: String)

    /**
     * Signals Firestore to initiate a server-side cascading group deletion.
     *
     * Atomically (via WriteBatch):
     * 1. Sets `deletionRequested = true` on the group document — triggers the
     *    `onGroupDeletionRequested` Cloud Function to delete all subcollections
     *    and the group document itself.
     * 2. Deletes the current user's member document — prevents entity resurrection
     *    when the `group_members` snapshot listener (with `MetadataChanges.INCLUDE`)
     *    fires after the group creation batch is confirmed on reconnect.
     *
     * The operation is idempotent: calling this on a group that already has
     * `deletionRequested = true` is a safe no-op for the Cloud Function trigger
     * (its guard condition prevents re-execution). The Cloud Function handles
     * missing member docs gracefully.
     *
     * @param groupId The ID of the group to request deletion for.
     * @throws Exception if the Firestore batch commit fails. The caller
     *   should schedule a retry via [GroupDeletionRetryScheduler].
     */
    suspend fun requestGroupDeletion(groupId: String)

    /**
     * One-shot fetch of all groups for sync purposes.
     * Backed by a Firestore .get().await() call that uses the default source
     * (server when available, but may fall back to the local cache).
     * Exceptions propagate to the caller; use this for background sync operations
     * instead of the reactive Flow.
     */
    fun getGroupFlow(groupId: String): Flow<Group?>

    suspend fun fetchAllGroups(): List<Group>

    /**
     * Reactive stream of groups for real-time UI observers.
     * Emits local cache first, then server data as it arrives.
     */
    fun getAllGroupsFlow(): Flow<List<Group>>

    /**
     * Verifies that a group document exists on the Firestore server (not just local cache).
     * Forces a server round-trip — throws if the device is offline.
     *
     * Used by repositories to confirm that a locally-created group has been
     * successfully persisted to the server, enabling the PENDING_SYNC → SYNCED transition.
     *
     * @param groupId The ID of the group to verify.
     * @return true if the group exists on the server.
     * @throws Exception if the server is unreachable (e.g., airplane mode).
     */
    suspend fun verifyGroupOnServer(groupId: String): Boolean

    /**
     * Replaces pending user IDs with active user IDs across group memberships, expenses, splits, contributions, and withdrawals in Firestore.
     */
    suspend fun reconcileUnregisteredUser(pendingUserId: String, activeUserId: String)

    /**
     * Removes a user from a group in Firestore.
     *
     * Uses a WriteBatch to atomically:
     * 1. Remove [userId] from the group document's `memberIds` array
     * 2. Delete the user's member document from `groups/{groupId}/members/{userId}`
     *
     * The member-doc deletion is critical: the `getAllGroupsFlow()` snapshot listener
     * uses `collectionGroup("members")` to determine group membership. Without deleting
     * the member doc, the listener would continue to push the group to the leaving user,
     * causing sync delegates to upsert the stale cloud data back into Room.
     *
     * @param groupId The ID of the group to leave.
     * @param userId The ID of the user leaving the group.
     */
    suspend fun leaveGroup(groupId: String, userId: String)

    /**
     * Removes [userId] from the `memberIds` field of every subunit document
     * in the group's subunits subcollection.
     *
     * Must be called BEFORE [leaveGroup] to prevent active snapshot listeners
     * from seeing stale subunit membership after the user is removed from the group.
     *
     * @param groupId The ID of the group.
     * @param userId The ID of the departing member to remove from all subunits.
     */
    suspend fun removeUserFromSubunits(groupId: String, userId: String)

    /**
     * Adds new members to a group in Firestore.
     *
     * Uses a WriteBatch to atomically:
     * 1. `FieldValue.arrayUnion(...)` on the group document's `memberIds` array
     * 2. Creates a [GroupMemberDocument] for each new member
     * 3. Updates `lastUpdatedAt` with a server timestamp
     * 4. Upserts `users/{pendingUserId}` with non-destructive merge semantics for [pendingUsers]
     *
     * @param groupId The ID of the group to add members to.
     * @param newMemberIds The IDs of the new members to add.
     * @param addedBy The ID of the user who is adding the members.
     * @param pendingUsers Unregistered pending user placeholders among [newMemberIds].
     */
    suspend fun addMembers(
        groupId: String,
        newMemberIds: List<String>,
        addedBy: String,
        pendingUsers: List<User> = emptyList()
    )

    /**
     * Removes a member from a group in Firestore.
     *
     * Uses a WriteBatch to atomically:
     * 1. `FieldValue.arrayRemove(userId)` on the group document's `memberIds` array
     * 2. Deletes the user's member document from `groups/{groupId}/members/{userId}`
     * 3. Updates `lastUpdatedAt` with a server timestamp
     *
     * @param groupId The ID of the group to remove the member from.
     * @param userId The ID of the user to remove.
     */
    suspend fun removeMember(groupId: String, userId: String)

    /**
     * Uploads a membership removal event to Firestore.
     * Stored at `groups/{groupId}/membership_removal_events/{eventId}`.
     *
     * @param groupId The ID of the group.
     * @param event The membership removal event to upload.
     */
    suspend fun uploadMembershipRemovalEvent(
        groupId: String,
        event: MembershipRemovalEvent
    )

    /**
     * Returns `true` if at least one group document in Firestore contains
     * [pendingUserId] in its `memberIds` array (`limit(1)` query).
     *
     * Propagates Firestore exceptions so callers can distinguish a confirmed
     * "no pending groups" result from transient network/permission failures.
     *
     * @param pendingUserId Deterministic pending user ID (`pending_<sha256>`).
     */
    suspend fun hasPendingGroups(pendingUserId: String): Boolean
}
