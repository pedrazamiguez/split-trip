package es.pedrazamiguez.splittrip.data.repository.impl

import es.pedrazamiguez.splittrip.core.performance.PerformanceMonitor
import es.pedrazamiguez.splittrip.core.performance.PerformanceTraces
import es.pedrazamiguez.splittrip.data.sync.KeyedSubscriptionTracker
import es.pedrazamiguez.splittrip.data.sync.SyncCreateParams
import es.pedrazamiguez.splittrip.data.sync.SyncReconciliationParams
import es.pedrazamiguez.splittrip.data.sync.SyncTeardownCoordinator
import es.pedrazamiguez.splittrip.data.sync.subscribeAndReconcile
import es.pedrazamiguez.splittrip.data.sync.syncCreateToCloud
import es.pedrazamiguez.splittrip.data.sync.trackSubscription
import es.pedrazamiguez.splittrip.data.worker.GroupDeletionRetryScheduler
import es.pedrazamiguez.splittrip.domain.datasource.cloud.CloudGroupDataSource
import es.pedrazamiguez.splittrip.domain.datasource.cloud.CloudStorageDataSource
import es.pedrazamiguez.splittrip.domain.datasource.local.LocalGroupDataSource
import es.pedrazamiguez.splittrip.domain.datasource.local.LocalUserDataSource
import es.pedrazamiguez.splittrip.domain.enums.GroupStatus
import es.pedrazamiguez.splittrip.domain.enums.SyncStatus
import es.pedrazamiguez.splittrip.domain.model.Group
import es.pedrazamiguez.splittrip.domain.model.MembershipRemovalEvent
import es.pedrazamiguez.splittrip.domain.model.User
import es.pedrazamiguez.splittrip.domain.repository.GroupRepository
import es.pedrazamiguez.splittrip.domain.service.AuthenticationService
import es.pedrazamiguez.splittrip.domain.service.GroupImageStorageService
import java.time.LocalDateTime
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch
import timber.log.Timber

/**
 * Offline-First implementation of GroupRepository.
 *
 * Pattern: Single Source of Truth
 * - The UI ALWAYS reads from the local database (Room)
 * - The repository syncs with the cloud in the background
 * - If sync fails (no internet), the user still sees local data
 */
@Suppress("TooManyFunctions")
class GroupRepositoryImpl(
    private val cloudGroupDataSource: CloudGroupDataSource,
    private val localGroupDataSource: LocalGroupDataSource,
    private val authenticationService: AuthenticationService,
    private val groupDeletionRetryScheduler: GroupDeletionRetryScheduler,
    private val groupImageStorageService: GroupImageStorageService,
    private val cloudStorageDataSource: CloudStorageDataSource,
    private val performanceMonitor: PerformanceMonitor,
    private val syncTeardownCoordinator: SyncTeardownCoordinator,
    private val localUserDataSource: LocalUserDataSource,
    ioDispatcher: CoroutineDispatcher = Dispatchers.IO
) : GroupRepository {

    private val syncScope = CoroutineScope(ioDispatcher)

    private val groupSubscriptionTracker = KeyedSubscriptionTracker()
    private val syncedArchivedGroupIds: MutableSet<String> = ConcurrentHashMap.newKeySet()

    init {
        syncTeardownCoordinator.registerAction {
            groupSubscriptionTracker.cancelAll()
            syncedArchivedGroupIds.clear()
        }
    }

    /**
     * Returns a Flow of groups from local storage.
     * On start, subscribes to real-time cloud changes for multi-user sync.
     * This is INSTANT because data comes from Room.
     *
     * Uses [KeyedSubscriptionTracker] so concurrent collectors share a single
     * listener and detach automatically after the grace period when backgrounded.
     */
    override fun getAllGroupsFlow(): Flow<List<Group>> = localGroupDataSource.getGroupsFlow()
        .trackSubscription(groupSubscriptionTracker, ALL_GROUPS_SUBSCRIPTION_KEY, syncScope) {
            subscribeAndReconcile(
                cloudFlow = cloudGroupDataSource.getAllGroupsFlow(),
                params = SyncReconciliationParams(
                    reconcileLocal = { groups ->
                        localGroupDataSource.replaceAllGroups(groups)
                        anonymizeDeletedMembersLocally(groups)
                    },
                    getPendingIds = localGroupDataSource::getPendingSyncGroupIds,
                    verifyOnServer = cloudGroupDataSource::verifyGroupOnServer,
                    markSynced = { id ->
                        localGroupDataSource.updateSyncStatus(id, SyncStatus.SYNCED)
                    },
                    entityLabel = "group",
                    logContext = "",
                    performanceMonitor = performanceMonitor
                )
            )
        }

    /**
     * Gets a group by ID.
     * First tries local, then falls back to cloud if not found locally.
     */
    override suspend fun getGroupById(groupId: String): Group? {
        // Try local first (instant)
        localGroupDataSource.getGroupById(groupId)?.let { return it }

        // If not found locally, try cloud and cache it
        return try {
            cloudGroupDataSource.getGroupById(groupId)?.also { group ->
                localGroupDataSource.saveGroup(group)
                anonymizeDeletedMembersLocally(listOf(group))
            }
        } catch (e: Exception) {
            Timber.e(e, "Error fetching group from cloud: $groupId")
            null
        }
    }

    override suspend fun getGroupByIdLocal(groupId: String): Group? {
        return localGroupDataSource.getGroupById(groupId)
    }

    override fun getGroupByIdFlow(groupId: String): Flow<Group?> =
        localGroupDataSource.getGroupByIdFlow(groupId)
            .trackSubscription(groupSubscriptionTracker, groupId, syncScope) {
                if (localGroupDataSource.getGroupById(groupId)?.status == GroupStatus.ARCHIVED) {
                    syncArchivedGroupOnce(groupId)
                } else {
                    subscribeToSingleGroupChanges(groupId)
                }
            }

    private suspend fun syncArchivedGroupOnce(groupId: String) {
        if (groupId in syncedArchivedGroupIds) return
        try {
            cloudGroupDataSource.getGroupById(groupId)?.let { remoteGroup ->
                localGroupDataSource.saveGroup(remoteGroup)
                anonymizeDeletedMembersLocally(listOf(remoteGroup))
            }
            syncedArchivedGroupIds.add(groupId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Timber.e(e, "Error fetching archived group: $groupId")
        }
    }

    private suspend fun subscribeToSingleGroupChanges(groupId: String) {
        try {
            cloudGroupDataSource.getGroupFlow(groupId).collect { remoteGroup ->
                if (remoteGroup != null) {
                    localGroupDataSource.saveGroup(remoteGroup)
                    anonymizeDeletedMembersLocally(listOf(remoteGroup))
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Timber.e(e, "Error subscribing to cloud group changes for: $groupId")
        }
    }

    /**
     * Creates a group locally first, then syncs to cloud.
     * Ensures offline support by saving to local database before cloud sync.
     *
     * The sync status transitions follow a two-phase verification:
     * 1. Cloud write: batch commit to Firestore (may resolve from local cache if offline)
     * 2. Server verification: Source.SERVER read to confirm the write reached the server
     *
     * - Online: both succeed → SYNCED
     * - Offline: write cached locally, verification fails → stays PENDING_SYNC
     * - Error: write rejected by Firestore (permissions, etc.) → SYNC_FAILED
     */
    override suspend fun createGroup(group: Group): String {
        return performanceMonitor.traceAsync(PerformanceTraces.GROUP_CREATE) {
            val groupId = UUID.randomUUID().toString()
            val currentTimestamp = LocalDateTime.now()
            val currentUserId = authenticationService.requireUserId()

            val finalLocalImagePath = commitTempImage(groupId, group.mainImagePath)
            val membersWithCreator = ensureCreatorInMembers(currentUserId, group.members)

            val createdGroup = group.copy(
                id = groupId,
                members = membersWithCreator,
                mainImagePath = finalLocalImagePath,
                createdAt = group.createdAt ?: currentTimestamp,
                lastUpdatedAt = currentTimestamp,
                syncStatus = SyncStatus.PENDING_SYNC,
                createdBy = currentUserId
            )

            // Save to local FIRST - UI updates instantly
            localGroupDataSource.saveGroup(createdGroup)

            // Sync to cloud in background with two-phase verification
            syncScope.launch {
                syncCreatedGroupToCloud(groupId, createdGroup, finalLocalImagePath)
            }

            groupId
        }
    }

    private suspend fun commitTempImage(groupId: String, tempPath: String?): String? {
        if (tempPath.isNullOrBlank()) return null
        return try {
            groupImageStorageService.commitGroupImage(groupId, tempPath)
        } catch (e: Exception) {
            Timber.e(e, "Failed to commit group image $tempPath for group $groupId")
            null
        }
    }

    private fun ensureCreatorInMembers(userId: String, members: List<String>): List<String> {
        return if (userId !in members) members + userId else members
    }

    private suspend fun <T> runCloudOp(
        tag: String = "CloudOp",
        message: String = "Operation failed",
        block: suspend () -> T
    ): T? {
        return try {
            block()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Timber.w(e, "$tag: $message")
            null
        }
    }

    private suspend fun uploadAndSaveLocalImage(
        groupId: String,
        createdGroup: Group,
        localImagePath: String
    ): String? {
        val uploadedUrl = runCloudOp(
            tag = "GroupImageUpload",
            message = "Failed to upload group image to cloud storage for group $groupId"
        ) {
            cloudStorageDataSource.uploadGroupImage(groupId, localImagePath, "image/webp")
        } ?: return null

        try {
            val updatedLocalGroup = createdGroup.copy(mainImagePath = uploadedUrl)
            localGroupDataSource.saveGroup(updatedLocalGroup)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Timber.w(e, "Failed to save updated local group with image url for group $groupId")
        }
        return uploadedUrl
    }

    private suspend fun createGroupInFirestore(
        groupToSync: Group
    ): Boolean {
        return runCloudOp(
            tag = "FirestoreSync",
            message = "Failed to sync group to cloud"
        ) {
            cloudGroupDataSource.createGroup(groupToSync)
            true
        } ?: false
    }

    private suspend fun verifyGroupSyncOnServer(groupId: String) {
        runCloudOp(
            tag = "FirestoreVerify",
            message = "Group saved to Firestore cache, pending server confirmation: $groupId"
        ) {
            cloudGroupDataSource.verifyGroupOnServer(groupId)
            localGroupDataSource.updateSyncStatus(groupId, SyncStatus.SYNCED)
            Timber.d("Group synced and confirmed on server: $groupId")
            true
        }
    }

    private suspend fun syncCreatedGroupToCloud(
        groupId: String,
        createdGroup: Group,
        localImagePath: String?
    ) {
        val remoteImageUrl = if (localImagePath != null) {
            uploadAndSaveLocalImage(groupId, createdGroup, localImagePath)
        } else {
            null
        }

        val groupToSync = if (remoteImageUrl != null) {
            createdGroup.copy(mainImagePath = remoteImageUrl)
        } else {
            createdGroup
        }

        val createdSuccessfully = createGroupInFirestore(groupToSync)
        if (!createdSuccessfully) {
            // Only downgrade to SYNC_FAILED if the snapshot listener has not already
            // confirmed the entity as SYNCED (guards against the ACK-loss race condition).
            val currentStatus = localGroupDataSource.getGroupById(groupId)?.syncStatus
            if (currentStatus == SyncStatus.PENDING_SYNC) {
                localGroupDataSource.updateSyncStatus(groupId, SyncStatus.SYNC_FAILED)
            }
            return
        }

        verifyGroupSyncOnServer(groupId)
    }

    /**
     * Deletes a group using a server-side cascading delete strategy.
     *
     * Flow:
     * 1. Delete group from Room — FK CASCADE handles all child entities locally.
     *    UI updates instantly.
     * 2. Signal Firestore via `requestGroupDeletion()` which atomically
     *    (WriteBatch) sets `deletionRequested = true` on the group document
     *    AND deletes the current user's member document.
     */
    override suspend fun deleteGroup(groupId: String) {
        // 1. Delete from Room immediately — FK CASCADE handles child entities.
        // UI updates instantly via the observed Room Flow.
        localGroupDataSource.deleteGroup(groupId)

        // Delete local permanent group image folder/file
        groupImageStorageService.deleteLocalGroupImage(groupId)

        // 2. Signal Firestore to initiate server-side cascading delete.
        // requestGroupDeletion() uses a WriteBatch that atomically sets
        // deletionRequested=true AND deletes the current user's member doc.
        // The member-doc deletion is critical to prevent brief entity resurrection
        // when MetadataChanges.INCLUDE fires the group_members snapshot listener.
        // Always queue the cloud deletion, even for PENDING_SYNC entities.
        syncScope.launch {
            try {
                cloudStorageDataSource.deleteGroupImage(groupId)
            } catch (e: Exception) {
                Timber.w(e, "Failed to delete remote group image for group: $groupId")
            }

            try {
                cloudGroupDataSource.requestGroupDeletion(groupId)
                Timber.d("Group deletion requested for cloud: $groupId")
            } catch (e: Exception) {
                Timber.e(e, "Failed to request cloud deletion for group: $groupId")
                groupDeletionRetryScheduler.scheduleRetry(groupId)
            }
        }
    }

    override suspend fun updateGroup(group: Group) {
        val groupId = group.id
        val oldGroup = localGroupDataSource.getGroupById(groupId)
        val imageChanged = oldGroup?.mainImagePath != group.mainImagePath
        val imageRemoved = group.mainImagePath.isNullOrBlank()

        val finalLocalImagePath = if (imageChanged) {
            if (imageRemoved) {
                groupImageStorageService.deleteLocalGroupImage(groupId)
                null
            } else {
                commitTempImage(groupId, group.mainImagePath)
            }
        } else {
            group.mainImagePath
        }

        val currentTimestamp = LocalDateTime.now()
        val updatedGroup = group.copy(
            mainImagePath = finalLocalImagePath,
            lastUpdatedAt = currentTimestamp,
            syncStatus = SyncStatus.PENDING_SYNC
        )

        localGroupDataSource.saveGroup(updatedGroup)

        syncUpdatedGroupToCloud(
            groupId = groupId,
            updatedGroup = updatedGroup,
            imageChanged = imageChanged,
            imageRemoved = imageRemoved,
            finalLocalImagePath = finalLocalImagePath
        )
    }

    private fun syncUpdatedGroupToCloud(
        groupId: String,
        updatedGroup: Group,
        imageChanged: Boolean,
        imageRemoved: Boolean,
        finalLocalImagePath: String?
    ) {
        syncCreateToCloud(
            scope = syncScope,
            entityId = groupId,
            params = SyncCreateParams(
                cloudWrite = {
                    val remoteUrl = syncGroupImageToCloud(
                        groupId = groupId,
                        imageChanged = imageChanged,
                        imageRemoved = imageRemoved,
                        localImagePath = finalLocalImagePath,
                        updatedGroup = updatedGroup
                    )
                    val groupToSync = updatedGroup.copy(mainImagePath = remoteUrl)
                    cloudGroupDataSource.updateGroup(groupToSync)
                },
                updateSyncStatus = { id, status ->
                    if (status == SyncStatus.SYNCED) {
                        verifyGroupSyncOnServer(id)
                    } else {
                        localGroupDataSource.updateSyncStatus(id, status)
                    }
                },
                getCurrentSyncStatus = { id ->
                    localGroupDataSource.getGroupById(id)?.syncStatus ?: SyncStatus.PENDING_SYNC
                },
                entityLabel = "group update",
                performanceMonitor = performanceMonitor
            )
        )
    }

    private suspend fun syncGroupImageToCloud(
        groupId: String,
        imageChanged: Boolean,
        imageRemoved: Boolean,
        localImagePath: String?,
        updatedGroup: Group
    ): String? {
        if (!imageChanged) return updatedGroup.mainImagePath
        if (imageRemoved) {
            try {
                cloudStorageDataSource.deleteGroupImage(groupId)
            } catch (e: Exception) {
                Timber.w(e, "Failed to delete remote group image for group: $groupId")
            }
            return null
        }
        if (localImagePath == null) return null
        val isLocalFile = !localImagePath.startsWith("http://") && !localImagePath.startsWith("https://")
        if (!isLocalFile) return localImagePath
        return uploadAndSaveLocalImage(groupId, updatedGroup, localImagePath)
    }

    override suspend fun leaveGroup(groupId: String) {
        val currentUserId = authenticationService.requireUserId()
        val group = localGroupDataSource.getGroupById(groupId) ?: return

        val leaveEventId = UUID.randomUUID().toString()
        val leaveEvent = MembershipRemovalEvent(
            id = leaveEventId,
            groupId = groupId,
            userId = currentUserId,
            createdAt = LocalDateTime.now(),
            processed = false,
            syncStatus = SyncStatus.PENDING_SYNC
        )

        val updatedMembers = group.members - currentUserId
        val updatedGroup = group.copy(
            members = updatedMembers,
            lastUpdatedAt = LocalDateTime.now(),
            syncStatus = SyncStatus.PENDING_SYNC
        )

        // Room write first — UI reflects the change instantly.
        localGroupDataSource.saveMembershipRemovalEvent(leaveEvent)
        localGroupDataSource.saveGroup(updatedGroup)

        // Background: upload event, cleanup subcollections, then group membership removal.
        syncScope.launch {
            try {
                // 1. Upload membership removal event to cloud (while user has access)
                cloudGroupDataSource.uploadMembershipRemovalEvent(groupId, leaveEvent)

                // 2. Remove user from all subunit memberIds BEFORE group-level removal.
                //    Prevents snapshot listeners from seeing stale subunit membership.
                cloudGroupDataSource.removeUserFromSubunits(groupId, currentUserId)

                // 3. Remove from group document + delete member document (existing batch).
                cloudGroupDataSource.leaveGroup(groupId, currentUserId)

                localGroupDataSource.updateSyncStatus(groupId, SyncStatus.SYNCED)
                localGroupDataSource.updateMembershipRemovalEventSyncStatus(leaveEventId, SyncStatus.SYNCED)
                Timber.d("Leave group synced for $groupId, leaveEventId=$leaveEventId")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Timber.e(e, "Failed to sync leave group $groupId to cloud (leaveEventId=$leaveEventId)")
                localGroupDataSource.updateSyncStatus(groupId, SyncStatus.SYNC_FAILED)
                localGroupDataSource.updateMembershipRemovalEventSyncStatus(leaveEventId, SyncStatus.SYNC_FAILED)
            }
        }
    }

    override suspend fun addMembers(groupId: String, newMemberIds: List<String>) {
        val group = localGroupDataSource.getGroupById(groupId) ?: return
        val trulyNewMemberIds = newMemberIds.filter { it !in group.members }
        if (trulyNewMemberIds.isEmpty()) return

        val updatedMembers = (group.members + trulyNewMemberIds).distinct()

        val updatedGroup = group.copy(
            members = updatedMembers,
            lastUpdatedAt = LocalDateTime.now(),
            syncStatus = SyncStatus.PENDING_SYNC
        )

        localGroupDataSource.saveGroup(updatedGroup)

        syncScope.launch {
            try {
                cloudGroupDataSource.addMembers(groupId, trulyNewMemberIds, authenticationService.requireUserId())
                localGroupDataSource.updateSyncStatus(groupId, SyncStatus.SYNCED)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Timber.e(e, "Failed to sync add members to cloud for group $groupId")
                localGroupDataSource.updateSyncStatus(groupId, SyncStatus.SYNC_FAILED)
            }
        }
    }

    override suspend fun removeMember(groupId: String, userId: String) {
        val group = localGroupDataSource.getGroupById(groupId) ?: return
        val updatedMembers = group.members - userId
        if (updatedMembers == group.members) return

        val updatedGroup = group.copy(
            members = updatedMembers,
            lastUpdatedAt = LocalDateTime.now(),
            syncStatus = SyncStatus.PENDING_SYNC
        )

        localGroupDataSource.saveGroup(updatedGroup)

        syncScope.launch {
            try {
                cloudGroupDataSource.removeMember(groupId, userId)
                localGroupDataSource.updateSyncStatus(groupId, SyncStatus.SYNCED)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Timber.e(e, "Failed to sync remove member $userId from group $groupId to cloud")
                localGroupDataSource.updateSyncStatus(groupId, SyncStatus.SYNC_FAILED)
            }
        }
    }

    override suspend fun reconcileUnregisteredUser(pendingUserId: String, activeUserId: String) {
        localGroupDataSource.reconcileUnregisteredUser(pendingUserId, activeUserId)
        try {
            cloudGroupDataSource.reconcileUnregisteredUser(pendingUserId, activeUserId)
        } catch (e: Exception) {
            Timber.e(e, "Failed to reconcile unregistered user in the cloud")
            throw e
        }
    }

    override suspend fun hasPendingGroups(pendingUserId: String): Boolean {
        return cloudGroupDataSource.hasPendingGroups(pendingUserId)
    }

    private suspend fun anonymizeDeletedMembersLocally(groups: List<Group>) {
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

    private companion object {
        const val ALL_GROUPS_SUBSCRIPTION_KEY = "__all_groups__"
    }
}
