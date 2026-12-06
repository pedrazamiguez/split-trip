package es.pedrazamiguez.splittrip.data.repository.impl

import es.pedrazamiguez.splittrip.domain.datasource.cloud.CloudStorageDataSource
import es.pedrazamiguez.splittrip.domain.datasource.local.LocalGroupDataSource
import es.pedrazamiguez.splittrip.domain.model.Group
import es.pedrazamiguez.splittrip.domain.service.GroupImageStorageService
import io.mockk.Runs
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.just
import io.mockk.mockk
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows

class GroupImageSyncHelperTest {

    private lateinit var groupImageStorageService: GroupImageStorageService
    private lateinit var cloudStorageDataSource: CloudStorageDataSource
    private lateinit var localGroupDataSource: LocalGroupDataSource
    private lateinit var helper: GroupImageSyncHelper

    private val testGroup = Group(
        id = "group-1",
        name = "Test Group",
        currency = "EUR",
        mainImagePath = "https://cdn.example/existing.webp"
    )

    @BeforeEach
    fun setUp() {
        groupImageStorageService = mockk(relaxed = true)
        cloudStorageDataSource = mockk(relaxed = true)
        localGroupDataSource = mockk(relaxed = true)
        helper = GroupImageSyncHelper(
            groupImageStorageService = groupImageStorageService,
            cloudStorageDataSource = cloudStorageDataSource,
            localGroupDataSource = localGroupDataSource
        )
    }

    @Test
    fun `commitTempImage returns null when tempPath is null or blank`() = runTest {
        assertNull(helper.commitTempImage("group-1", null))
        assertNull(helper.commitTempImage("group-1", "   "))
        coVerify(exactly = 0) { groupImageStorageService.commitGroupImage(any(), any()) }
    }

    @Test
    fun `commitTempImage returns committed path on success and null on non-cancellation error`() = runTest {
        coEvery { groupImageStorageService.commitGroupImage("group-1", "/tmp/a.webp") } returns "/perm/a.webp"
        coEvery {
            groupImageStorageService.commitGroupImage("group-1", "/tmp/bad.webp")
        } throws IllegalStateException("Disk full")

        assertEquals("/perm/a.webp", helper.commitTempImage("group-1", "/tmp/a.webp"))
        assertNull(helper.commitTempImage("group-1", "/tmp/bad.webp"))
    }

    @Test
    fun `commitTempImage rethrows CancellationException`() = runTest {
        coEvery {
            groupImageStorageService.commitGroupImage("group-1", "/tmp/cancel.webp")
        } throws CancellationException("Cancelled")

        assertThrows<CancellationException> {
            helper.commitTempImage("group-1", "/tmp/cancel.webp")
        }
    }

    @Test
    fun `uploadAndSaveLocalImage returns remote URL even if saving local group throws`() = runTest {
        coEvery {
            cloudStorageDataSource.uploadGroupImage("group-1", "/perm/a.webp", "image/webp")
        } returns "https://cdn.example/a.webp"
        coEvery { localGroupDataSource.saveGroup(any()) } throws IllegalStateException("DB error")

        val result = helper.uploadAndSaveLocalImage("group-1", testGroup, "/perm/a.webp")

        assertEquals("https://cdn.example/a.webp", result)
    }

    @Test
    fun `uploadAndSaveLocalImage returns null when cloud upload fails and rethrows cancellation`() = runTest {
        coEvery {
            cloudStorageDataSource.uploadGroupImage("group-1", "/perm/fail.webp", "image/webp")
        } throws RuntimeException("Upload error")
        assertNull(helper.uploadAndSaveLocalImage("group-1", testGroup, "/perm/fail.webp"))

        coEvery {
            cloudStorageDataSource.uploadGroupImage("group-1", "/perm/cancel.webp", "image/webp")
        } throws CancellationException("Cancelled")
        assertThrows<CancellationException> {
            helper.uploadAndSaveLocalImage("group-1", testGroup, "/perm/cancel.webp")
        }
    }

    @Test
    fun `syncGroupImageToCloud returns existing path when image has not changed`() = runTest {
        val result = helper.syncGroupImageToCloud(
            groupId = "group-1",
            imageChanged = false,
            imageRemoved = false,
            localImagePath = null,
            updatedGroup = testGroup
        )

        assertEquals("https://cdn.example/existing.webp", result)
        coVerify(exactly = 0) { cloudStorageDataSource.deleteGroupImage(any()) }
    }

    @Test
    fun `syncGroupImageToCloud deletes remote image when removed and tolerates non-cancellation failure`() = runTest {
        coEvery { cloudStorageDataSource.deleteGroupImage("group-1") } throws RuntimeException("Delete error")

        val result = helper.syncGroupImageToCloud(
            groupId = "group-1",
            imageChanged = true,
            imageRemoved = true,
            localImagePath = null,
            updatedGroup = testGroup
        )

        assertNull(result)
    }

    @Test
    fun `syncGroupImageToCloud returns remote url as-is when localImagePath is http or null`() = runTest {
        assertNull(
            helper.syncGroupImageToCloud(
                groupId = "group-1",
                imageChanged = true,
                imageRemoved = false,
                localImagePath = null,
                updatedGroup = testGroup
            )
        )
        assertEquals(
            "https://cdn.example/already-remote.webp",
            helper.syncGroupImageToCloud(
                groupId = "group-1",
                imageChanged = true,
                imageRemoved = false,
                localImagePath = "https://cdn.example/already-remote.webp",
                updatedGroup = testGroup
            )
        )
    }

    @Test
    fun `syncGroupImageToCloud uploads local file when imageChanged and path is local`() = runTest {
        coEvery {
            cloudStorageDataSource.uploadGroupImage("group-1", "/perm/local.webp", "image/webp")
        } returns "https://cdn.example/uploaded.webp"
        coEvery { localGroupDataSource.saveGroup(any()) } just Runs

        val result = helper.syncGroupImageToCloud(
            groupId = "group-1",
            imageChanged = true,
            imageRemoved = false,
            localImagePath = "/perm/local.webp",
            updatedGroup = testGroup
        )

        assertEquals("https://cdn.example/uploaded.webp", result)
    }
}
