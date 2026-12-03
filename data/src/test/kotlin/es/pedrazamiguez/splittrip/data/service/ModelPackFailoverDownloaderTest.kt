package es.pedrazamiguez.splittrip.data.service

import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import java.io.File
import java.io.IOException
import java.net.SocketTimeoutException
import java.security.MessageDigest
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.junit.jupiter.api.io.TempDir

class ModelPackFailoverDownloaderTest {

    @TempDir
    lateinit var tempDir: File

    @Test
    fun `succeeds on primary URL without calling fallback mirrors or cleanup`() = runTest {
        val downloader = mockk<ModelPackDownloader>()
        val failoverDownloader = ModelPackFailoverDownloader(downloader)
        val destFile = File(tempDir, "model.litertlm.part")
        var cleanupCount = 0

        coEvery {
            downloader.downloadToFile(
                url = PRIMARY_URL,
                destinationFile = destFile,
                expectedSizeBytes = 1024L,
                onProgress = any()
            )
        } returns Result.success(1024L)

        val result = failoverDownloader.downloadWithFailover(
            primaryUrl = PRIMARY_URL,
            fallbackUrls = listOf(MIRROR_1_URL, MIRROR_2_URL),
            destinationFile = destFile,
            expectedSizeBytes = 1024L,
            onAttemptCleanup = { cleanupCount++ },
            onProgress = { _, _ -> }
        )

        assertEquals(Result.success(1024L), result)
        assertEquals(0, cleanupCount)
        coVerify(exactly = 1) { downloader.downloadToFile(PRIMARY_URL, destFile, 1024L, any()) }
        coVerify(exactly = 0) { downloader.downloadToFile(MIRROR_1_URL, any(), any(), any()) }
        coVerify(exactly = 0) { downloader.downloadToFile(MIRROR_2_URL, any(), any(), any()) }
    }

    @Test
    fun `falls back to mirror on SocketTimeoutException, cleans partial file, and resets progress`() =
        runTest {
            val attemptedUrls = mutableListOf<String>()
            val progressEvents = mutableListOf<Pair<Long, Long>>()
            var cleanupCount = 0
            val fakeDownloader = object : ModelPackDownloader {
                override suspend fun downloadToFile(
                    url: String,
                    destinationFile: File,
                    expectedSizeBytes: Long,
                    onProgress: suspend (downloadedBytes: Long, totalBytes: Long) -> Unit
                ): Result<Long> {
                    attemptedUrls.add(url)
                    return if (url == PRIMARY_URL) {
                        onProgress(256L, expectedSizeBytes)
                        Result.failure(SocketTimeoutException("connect timed out"))
                    } else {
                        onProgress(2048L, expectedSizeBytes)
                        Result.success(2048L)
                    }
                }
            }
            val failoverDownloader = ModelPackFailoverDownloader(fakeDownloader)
            val destFile = File(tempDir, "model.litertlm.part")

            val result = failoverDownloader.downloadWithFailover(
                primaryUrl = PRIMARY_URL,
                fallbackUrls = listOf(MIRROR_1_URL),
                destinationFile = destFile,
                expectedSizeBytes = 2048L,
                onAttemptCleanup = { cleanupCount++ },
                onProgress = { downloaded, total -> progressEvents.add(downloaded to total) }
            )

            assertEquals(Result.success(2048L), result)
            assertEquals(listOf(PRIMARY_URL, MIRROR_1_URL), attemptedUrls)
            assertEquals(1, cleanupCount)
            assertEquals(
                listOf(256L to 2048L, 0L to 2048L, 2048L to 2048L),
                progressEvents
            )
        }

    @Test
    fun `tries multiple fallback mirrors sequentially until one succeeds`() = runTest {
        val downloader = mockk<ModelPackDownloader>()
        val failoverDownloader = ModelPackFailoverDownloader(downloader)
        val destFile = File(tempDir, "model.litertlm.part")
        var cleanupCount = 0
        val progressEvents = mutableListOf<Pair<Long, Long>>()

        coEvery {
            downloader.downloadToFile(PRIMARY_URL, destFile, 4096L, any())
        } returns Result.failure(SocketTimeoutException("primary timeout"))
        coEvery {
            downloader.downloadToFile(MIRROR_1_URL, destFile, 4096L, any())
        } returns Result.failure(IOException("HTTP 503"))
        coEvery {
            downloader.downloadToFile(MIRROR_2_URL, destFile, 4096L, any())
        } returns Result.success(4096L)

        val result = failoverDownloader.downloadWithFailover(
            primaryUrl = PRIMARY_URL,
            fallbackUrls = listOf(MIRROR_1_URL, MIRROR_2_URL),
            destinationFile = destFile,
            expectedSizeBytes = 4096L,
            onAttemptCleanup = { cleanupCount++ },
            onProgress = { downloaded, total -> progressEvents.add(downloaded to total) }
        )

        assertEquals(Result.success(4096L), result)
        assertEquals(2, cleanupCount)
        assertEquals(listOf(0L to 4096L, 0L to 4096L), progressEvents)
        coVerify(exactly = 1) { downloader.downloadToFile(PRIMARY_URL, destFile, 4096L, any()) }
        coVerify(exactly = 1) { downloader.downloadToFile(MIRROR_1_URL, destFile, 4096L, any()) }
        coVerify(exactly = 1) { downloader.downloadToFile(MIRROR_2_URL, destFile, 4096L, any()) }
    }

    @Test
    fun `returns final IOException when primary and all fallback mirrors fail`() = runTest {
        val downloader = mockk<ModelPackDownloader>()
        val failoverDownloader = ModelPackFailoverDownloader(downloader)
        val destFile = File(tempDir, "model.litertlm.part")
        var cleanupCount = 0

        coEvery {
            downloader.downloadToFile(PRIMARY_URL, destFile, 1024L, any())
        } returns Result.failure(SocketTimeoutException("primary timed out"))
        coEvery {
            downloader.downloadToFile(MIRROR_1_URL, destFile, 1024L, any())
        } returns Result.failure(IOException("mirror 1 down"))

        val result = failoverDownloader.downloadWithFailover(
            primaryUrl = PRIMARY_URL,
            fallbackUrls = listOf(MIRROR_1_URL),
            destinationFile = destFile,
            expectedSizeBytes = 1024L,
            onAttemptCleanup = { cleanupCount++ },
            onProgress = { _, _ -> }
        )

        assertTrue(result.isFailure)
        assertEquals("mirror 1 down", result.exceptionOrNull()?.message)
        assertEquals(1, cleanupCount)
    }

    @Test
    fun `stops immediately without trying fallbacks when primary fails with ENOSPC storage-full IOException`() =
        runTest {
            val downloader = mockk<ModelPackDownloader>()
            val failoverDownloader = ModelPackFailoverDownloader(downloader)
            val destFile = File(tempDir, "model.litertlm.part")
            val directEnospc = IOException("write failed: ENOSPC (No space left on device)")
            val wrappedEnospc = IOException("write failed", IOException("No space left on device"))

            coEvery {
                downloader.downloadToFile(PRIMARY_URL, destFile, 1024L, any())
            } returnsMany listOf(Result.failure(directEnospc), Result.failure(wrappedEnospc))

            val firstResult = failoverDownloader.downloadWithFailover(
                primaryUrl = PRIMARY_URL,
                fallbackUrls = listOf(MIRROR_1_URL),
                destinationFile = destFile,
                expectedSizeBytes = 1024L,
                onAttemptCleanup = {},
                onProgress = { _, _ -> }
            )
            val secondResult = failoverDownloader.downloadWithFailover(
                primaryUrl = PRIMARY_URL,
                fallbackUrls = listOf(MIRROR_1_URL),
                destinationFile = destFile,
                expectedSizeBytes = 1024L,
                onAttemptCleanup = {},
                onProgress = { _, _ -> }
            )

            assertTrue(firstResult.isFailure)
            assertTrue(ModelPackFailoverDownloader.isStorageFullError(directEnospc))
            assertTrue(secondResult.isFailure)
            assertTrue(ModelPackFailoverDownloader.isStorageFullError(wrappedEnospc))
            assertFalse(ModelPackFailoverDownloader.isStorageFullError(IOException("Connection reset")))
            coVerify(exactly = 0) { downloader.downloadToFile(MIRROR_1_URL, any(), any(), any()) }
        }

    @Test
    fun `rethrows CancellationException immediately without attempting fallback mirrors`() = runTest {
        val downloader = mockk<ModelPackDownloader>()
        val failoverDownloader = ModelPackFailoverDownloader(downloader)
        val destFile = File(tempDir, "model.litertlm.part")

        coEvery {
            downloader.downloadToFile(PRIMARY_URL, destFile, 1024L, any())
        } throws CancellationException("cancelled")

        assertThrows<CancellationException> {
            failoverDownloader.downloadWithFailover(
                primaryUrl = PRIMARY_URL,
                fallbackUrls = listOf(MIRROR_1_URL),
                destinationFile = destFile,
                expectedSizeBytes = 1024L,
                onAttemptCleanup = {},
                onProgress = { _, _ -> }
            )
        }

        coEvery {
            downloader.downloadToFile(PRIMARY_URL, destFile, 1024L, any())
        } returns Result.failure(CancellationException("cancelled"))

        assertThrows<CancellationException> {
            failoverDownloader.downloadWithFailover(
                primaryUrl = PRIMARY_URL,
                fallbackUrls = listOf(MIRROR_1_URL),
                destinationFile = destFile,
                expectedSizeBytes = 1024L,
                onAttemptCleanup = {},
                onProgress = { _, _ -> }
            )
        }

        coVerify(exactly = 0) { downloader.downloadToFile(MIRROR_1_URL, any(), any(), any()) }
    }

    @Test
    fun `stops immediately without trying fallbacks on non-IOException failure`() = runTest {
        val downloader = mockk<ModelPackDownloader>()
        val failoverDownloader = ModelPackFailoverDownloader(downloader)
        val destFile = File(tempDir, "model.litertlm.part")

        coEvery {
            downloader.downloadToFile("http://models.splittrip.eu/a.litertlm", destFile, 1024L, any())
        } returns Result.failure(IllegalArgumentException("Model download URL must use HTTPS"))

        val result = failoverDownloader.downloadWithFailover(
            primaryUrl = "http://models.splittrip.eu/a.litertlm",
            fallbackUrls = listOf(MIRROR_1_URL),
            destinationFile = destFile,
            expectedSizeBytes = 1024L,
            onAttemptCleanup = {},
            onProgress = { _, _ -> }
        )

        assertTrue(result.isFailure)
        assertTrue(result.exceptionOrNull() is IllegalArgumentException)
        coVerify(exactly = 0) { downloader.downloadToFile(MIRROR_1_URL, any(), any(), any()) }

        val blankResult = failoverDownloader.downloadWithFailover(
            primaryUrl = "   ",
            fallbackUrls = listOf(MIRROR_1_URL),
            destinationFile = destFile,
            expectedSizeBytes = 1024L,
            onAttemptCleanup = {},
            onProgress = { _, _ -> }
        )
        assertTrue(blankResult.isFailure)
        assertTrue(blankResult.exceptionOrNull() is IllegalArgumentException)
    }

    @Test
    fun `defensively filters non-HTTPS, blank, and duplicate fallback URLs before failover`() = runTest {
        val attemptedUrls = mutableListOf<String>()
        val fakeDownloader = object : ModelPackDownloader {
            override suspend fun downloadToFile(
                url: String,
                destinationFile: File,
                expectedSizeBytes: Long,
                onProgress: suspend (downloadedBytes: Long, totalBytes: Long) -> Unit
            ): Result<Long> {
                attemptedUrls.add(url)
                return if (url == PRIMARY_URL) {
                    Result.failure(SocketTimeoutException("timeout"))
                } else {
                    Result.success(512L)
                }
            }
        }
        val failoverDownloader = ModelPackFailoverDownloader(fakeDownloader)
        val destFile = File(tempDir, "model.litertlm.part")

        val result = failoverDownloader.downloadWithFailover(
            primaryUrl = PRIMARY_URL,
            fallbackUrls = listOf(
                "http://bad",
                "  ",
                "https://",
                PRIMARY_URL,
                MIRROR_1_URL,
                "  $MIRROR_1_URL  "
            ),
            destinationFile = destFile,
            expectedSizeBytes = 512L,
            onAttemptCleanup = {},
            onProgress = { _, _ -> }
        )

        assertEquals(Result.success(512L), result)
        assertEquals(listOf(PRIMARY_URL, MIRROR_1_URL), attemptedUrls)
    }

    @Test
    fun `fallback mirror integrates with ModelPackStorageManager SHA-256 verification`() =
        runTest {
            val storageManager = ModelPackStorageManager(tempDir)
            val validPayload = "verified-litertlm-model-bytes".toByteArray()
            val tamperedPayload = "tampered-litertlm-model-bytes".toByteArray()
            val expectedSha256 = MessageDigest.getInstance("SHA-256")
                .digest(validPayload)
                .joinToString(separator = "") { "%02x".format(it) }

            val packId = "qwen3-0.6b-litert-v1"
            val version = "1.0.0"
            val tempFile = storageManager.getTempFile(packId, version)
            val targetFile = storageManager.getTargetFile(packId, version)

            var serveValidPayload = true
            val fakeDownloader = object : ModelPackDownloader {
                override suspend fun downloadToFile(
                    url: String,
                    destinationFile: File,
                    expectedSizeBytes: Long,
                    onProgress: suspend (downloadedBytes: Long, totalBytes: Long) -> Unit
                ): Result<Long> {
                    if (url == PRIMARY_URL) {
                        destinationFile.parentFile?.mkdirs()
                        destinationFile.writeBytes("partial-r2-bytes".toByteArray())
                        return Result.failure(SocketTimeoutException("primary blackholed"))
                    }
                    val bytes = if (serveValidPayload) validPayload else tamperedPayload
                    destinationFile.parentFile?.mkdirs()
                    destinationFile.writeBytes(bytes)
                    return Result.success(bytes.size.toLong())
                }
            }
            val failoverDownloader = ModelPackFailoverDownloader(fakeDownloader)

            val validResult = failoverDownloader.downloadWithFailover(
                primaryUrl = PRIMARY_URL,
                fallbackUrls = listOf(MIRROR_1_URL),
                destinationFile = tempFile,
                expectedSizeBytes = validPayload.size.toLong(),
                onAttemptCleanup = { storageManager.deleteTempFiles(packId, version) },
                onProgress = { _, _ -> }
            )

            assertTrue(validResult.isSuccess)
            assertEquals(expectedSha256, storageManager.computeSha256(tempFile))
            assertTrue(storageManager.promoteTempToFinal(tempFile, targetFile))
            assertTrue(targetFile.exists())

            serveValidPayload = false
            val tamperedResult = failoverDownloader.downloadWithFailover(
                primaryUrl = PRIMARY_URL,
                fallbackUrls = listOf(MIRROR_1_URL),
                destinationFile = tempFile,
                expectedSizeBytes = tamperedPayload.size.toLong(),
                onAttemptCleanup = { storageManager.deleteTempFiles(packId, version) },
                onProgress = { _, _ -> }
            )

            assertTrue(tamperedResult.isSuccess)
            assertFalse(storageManager.computeSha256(tempFile).equals(expectedSha256, ignoreCase = true))
            storageManager.deleteTempFiles(packId, version)
            assertFalse(tempFile.exists())
        }

    private companion object {
        private const val PRIMARY_URL = "https://models.splittrip.eu/a.litertlm"
        private const val MIRROR_1_URL = "https://hf.co/a.litertlm"
        private const val MIRROR_2_URL = "https://backup.example.com/a.litertlm"
    }
}
