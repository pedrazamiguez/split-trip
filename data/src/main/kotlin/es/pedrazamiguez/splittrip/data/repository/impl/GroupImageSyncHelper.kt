package es.pedrazamiguez.splittrip.data.repository.impl

import es.pedrazamiguez.splittrip.domain.datasource.cloud.CloudStorageDataSource
import es.pedrazamiguez.splittrip.domain.datasource.local.LocalGroupDataSource
import es.pedrazamiguez.splittrip.domain.model.Group
import es.pedrazamiguez.splittrip.domain.service.GroupImageStorageService
import kotlin.coroutines.cancellation.CancellationException
import timber.log.Timber

internal class GroupImageSyncHelper(
    private val groupImageStorageService: GroupImageStorageService,
    private val cloudStorageDataSource: CloudStorageDataSource,
    private val localGroupDataSource: LocalGroupDataSource
) {

    suspend fun commitTempImage(groupId: String, tempPath: String?): String? {
        if (tempPath.isNullOrBlank()) return null
        return try {
            groupImageStorageService.commitGroupImage(groupId, tempPath)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Timber.e(e, "Failed to commit group image $tempPath for group $groupId")
            null
        }
    }

    suspend fun uploadAndSaveLocalImage(
        groupId: String,
        group: Group,
        localImagePath: String
    ): String? {
        val uploadedUrl = try {
            cloudStorageDataSource.uploadGroupImage(groupId, localImagePath, "image/webp")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Timber.w(e, "GroupImageUpload: Failed to upload group image to cloud storage for group $groupId")
            null
        } ?: return null

        try {
            val updatedLocalGroup = group.copy(mainImagePath = uploadedUrl)
            localGroupDataSource.saveGroup(updatedLocalGroup)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Timber.w(e, "Failed to save updated local group with image url for group $groupId")
        }
        return uploadedUrl
    }

    suspend fun syncGroupImageToCloud(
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
            } catch (e: CancellationException) {
                throw e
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
}
