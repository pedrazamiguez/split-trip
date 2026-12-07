package es.pedrazamiguez.splittrip.data.service

import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import java.io.ByteArrayInputStream
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.SocketTimeoutException
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir

class HttpModelPackDownloaderTest {

    @TempDir
    lateinit var tempDir: File

    @Test
    fun `rejects non-HTTPS download URLs`() = runTest {
        val downloader = HttpModelPackDownloader()
        val destFile = File(tempDir, "model.litertlm.part")

        val result = downloader.downloadToFile(
            url = "http://example.com/model.litertlm",
            destinationFile = destFile,
            expectedSizeBytes = 100L,
            onProgress = { _, _ -> }
        )

        assertTrue(result.isFailure)
        assertTrue(result.exceptionOrNull() is IllegalArgumentException)
    }

    @Test
    fun `streams payload to destination file and reports progress`() = runTest {
        val payload = "model-weights-binary-content".toByteArray()
        val connection = mockk<HttpURLConnection>(relaxed = true) {
            every { responseCode } returns HttpURLConnection.HTTP_OK
            every { contentLengthLong } returns payload.size.toLong()
            every { inputStream } returns ByteArrayInputStream(payload)
        }
        var currentTimeMs = 0L
        val downloader = HttpModelPackDownloader(
            connectionFactory = { connection },
            timeProvider = {
                currentTimeMs += 300L
                currentTimeMs
            }
        )
        val destFile = File(tempDir, "nested/model.litertlm.part")
        val progressEvents = mutableListOf<Long>()

        val result = downloader.downloadToFile(
            url = "https://example.com/model.litertlm",
            destinationFile = destFile,
            expectedSizeBytes = payload.size.toLong(),
            onProgress = { downloaded, _ -> progressEvents.add(downloaded) }
        )

        assertTrue(result.isSuccess)
        assertEquals(payload.size.toLong(), result.getOrThrow())
        assertEquals(payload.toList(), destFile.readBytes().toList())
        assertTrue(progressEvents.isNotEmpty())
        assertEquals(payload.size.toLong(), progressEvents.last())
    }

    @Test
    fun `returns failure on non-200 HTTP status`() = runTest {
        val connection = mockk<HttpURLConnection>(relaxed = true) {
            every { responseCode } returns HttpURLConnection.HTTP_NOT_FOUND
        }
        val downloader = HttpModelPackDownloader(connectionFactory = { connection })
        val destFile = File(tempDir, "model.litertlm.part")

        val result = downloader.downloadToFile(
            url = "https://example.com/missing.litertlm",
            destinationFile = destFile,
            expectedSizeBytes = 100L,
            onProgress = { _, _ -> }
        )

        assertTrue(result.isFailure)
        assertTrue(result.exceptionOrNull() is IOException)
    }

    @Test
    fun `returns failure when input stream throws IOException`() = runTest {
        val connection = mockk<HttpURLConnection>(relaxed = true) {
            every { responseCode } returns HttpURLConnection.HTTP_OK
            every { contentLengthLong } returns 100L
            every { inputStream } throws IOException("Connection reset")
        }
        val downloader = HttpModelPackDownloader(connectionFactory = { connection })
        val destFile = File(tempDir, "model.litertlm.part")

        val result = downloader.downloadToFile(
            url = "https://example.com/model.litertlm",
            destinationFile = destFile,
            expectedSizeBytes = 100L,
            onProgress = { _, _ -> }
        )

        assertTrue(result.isFailure)
        assertTrue(result.exceptionOrNull() is IOException)
    }

    @Test
    fun `applies shorter connect timeout distinct from read timeout and disables automatic redirects`() = runTest {
        val payload = "ok".toByteArray()
        val connection = mockk<HttpURLConnection>(relaxed = true) {
            every { responseCode } returns HttpURLConnection.HTTP_OK
            every { contentLengthLong } returns payload.size.toLong()
            every { inputStream } returns ByteArrayInputStream(payload)
        }
        val downloader = HttpModelPackDownloader(connectionFactory = { connection })
        val destFile = File(tempDir, "model.litertlm.part")

        val result = downloader.downloadToFile(
            url = "https://example.com/model.litertlm",
            destinationFile = destFile,
            expectedSizeBytes = payload.size.toLong(),
            onProgress = { _, _ -> }
        )

        assertTrue(result.isSuccess)
        assertTrue(HttpModelPackDownloader.DEFAULT_CONNECT_TIMEOUT_MS < HttpModelPackDownloader.DEFAULT_READ_TIMEOUT_MS)
        verify(exactly = 1) { connection.connectTimeout = HttpModelPackDownloader.DEFAULT_CONNECT_TIMEOUT_MS }
        verify(exactly = 1) { connection.readTimeout = HttpModelPackDownloader.DEFAULT_READ_TIMEOUT_MS }
        verify(exactly = 1) { connection.instanceFollowRedirects = false }
        verify(exactly = 1) { connection.disconnect() }
    }

    @Test
    fun `follows cross-host HTTPS 302 redirect to 200 OK and streams payload`() = runTest {
        val payload = "redirected-model-binary".toByteArray()
        val initialUrl = "https://huggingface.co/litert-community/Qwen3-0.6B/resolve/main/model.litertlm"
        val redirectedUrl = "https://us.aws.cdn.hf.co/signed/model.litertlm"

        val redirectConnection = mockk<HttpURLConnection>(relaxed = true) {
            every { responseCode } returns HttpURLConnection.HTTP_MOVED_TEMP
            every { getHeaderField("Location") } returns redirectedUrl
        }
        val cdnConnection = mockk<HttpURLConnection>(relaxed = true) {
            every { responseCode } returns HttpURLConnection.HTTP_OK
            every { contentLengthLong } returns payload.size.toLong()
            every { inputStream } returns ByteArrayInputStream(payload)
        }
        val requestedUrls = mutableListOf<String>()
        val downloader = HttpModelPackDownloader(
            connectionFactory = { targetUrl ->
                requestedUrls.add(targetUrl.toString())
                when (targetUrl.toString()) {
                    initialUrl -> redirectConnection
                    redirectedUrl -> cdnConnection
                    else -> error("Unexpected URL: $targetUrl")
                }
            }
        )
        val destFile = File(tempDir, "model.litertlm.part")

        val result = downloader.downloadToFile(
            url = initialUrl,
            destinationFile = destFile,
            expectedSizeBytes = payload.size.toLong(),
            onProgress = { _, _ -> }
        )

        assertTrue(result.isSuccess)
        assertEquals(listOf(initialUrl, redirectedUrl), requestedUrls)
        assertEquals(payload.toList(), destFile.readBytes().toList())
        verify(exactly = 1) { redirectConnection.connectTimeout = HttpModelPackDownloader.DEFAULT_CONNECT_TIMEOUT_MS }
        verify(exactly = 1) { redirectConnection.readTimeout = HttpModelPackDownloader.DEFAULT_READ_TIMEOUT_MS }
        verify(exactly = 1) { cdnConnection.connectTimeout = HttpModelPackDownloader.DEFAULT_CONNECT_TIMEOUT_MS }
        verify(exactly = 1) { cdnConnection.readTimeout = HttpModelPackDownloader.DEFAULT_READ_TIMEOUT_MS }
        verify(exactly = 1) { redirectConnection.disconnect() }
        verify(exactly = 1) { cdnConnection.disconnect() }
    }

    @Test
    fun `follows HTTPS 307 temporary redirect and relative Location redirects`() = runTest {
        val payload = "relative-redirect-payload".toByteArray()
        val initialUrl = "https://example.com/models/model.litertlm"
        val resolvedUrl = "https://example.com/cdn/model.litertlm"

        val redirectConnection = mockk<HttpURLConnection>(relaxed = true) {
            every { responseCode } returns 307
            every { getHeaderField("Location") } returns "/cdn/model.litertlm"
        }
        val finalConnection = mockk<HttpURLConnection>(relaxed = true) {
            every { responseCode } returns HttpURLConnection.HTTP_OK
            every { contentLengthLong } returns payload.size.toLong()
            every { inputStream } returns ByteArrayInputStream(payload)
        }
        val requestedUrls = mutableListOf<String>()
        val downloader = HttpModelPackDownloader(
            connectionFactory = { targetUrl ->
                requestedUrls.add(targetUrl.toString())
                when (targetUrl.toString()) {
                    initialUrl -> redirectConnection
                    resolvedUrl -> finalConnection
                    else -> error("Unexpected URL: $targetUrl")
                }
            }
        )
        val destFile = File(tempDir, "model.litertlm.part")

        val result = downloader.downloadToFile(
            url = initialUrl,
            destinationFile = destFile,
            expectedSizeBytes = payload.size.toLong(),
            onProgress = { _, _ -> }
        )

        assertTrue(result.isSuccess)
        assertEquals(listOf(initialUrl, resolvedUrl), requestedUrls)
        assertEquals(payload.toList(), destFile.readBytes().toList())
    }

    @Test
    fun `rejects HTTPS to HTTP redirect downgrade with IOException`() = runTest {
        val initialUrl = "https://example.com/model.litertlm"
        val insecureTarget = "http://insecure.cdn.example.com/model.litertlm"

        val redirectConnection = mockk<HttpURLConnection>(relaxed = true) {
            every { responseCode } returns HttpURLConnection.HTTP_MOVED_TEMP
            every { getHeaderField("Location") } returns insecureTarget
        }
        val requestedUrls = mutableListOf<String>()
        val downloader = HttpModelPackDownloader(
            connectionFactory = { targetUrl ->
                requestedUrls.add(targetUrl.toString())
                redirectConnection
            }
        )
        val destFile = File(tempDir, "model.litertlm.part")

        val result = downloader.downloadToFile(
            url = initialUrl,
            destinationFile = destFile,
            expectedSizeBytes = 100L,
            onProgress = { _, _ -> }
        )

        assertTrue(result.isFailure)
        assertTrue(result.exceptionOrNull() is IOException)
        assertEquals(listOf(initialUrl), requestedUrls)
        verify(exactly = 1) { redirectConnection.disconnect() }
    }

    @Test
    fun `returns IOException when redirect response is missing Location header`() = runTest {
        val redirectConnection = mockk<HttpURLConnection>(relaxed = true) {
            every { responseCode } returns HttpURLConnection.HTTP_MOVED_TEMP
            every { getHeaderField("Location") } returns null
        }
        val downloader = HttpModelPackDownloader(connectionFactory = { redirectConnection })
        val destFile = File(tempDir, "model.litertlm.part")

        val result = downloader.downloadToFile(
            url = "https://example.com/model.litertlm",
            destinationFile = destFile,
            expectedSizeBytes = 100L,
            onProgress = { _, _ -> }
        )

        assertTrue(result.isFailure)
        assertTrue(result.exceptionOrNull() is IOException)
        verify(exactly = 1) { redirectConnection.disconnect() }
    }

    @Test
    fun `returns IOException when redirect hops exceed MAX_REDIRECTS`() = runTest {
        val connections = mutableListOf<HttpURLConnection>()
        val downloader = HttpModelPackDownloader(
            connectionFactory = {
                mockk<HttpURLConnection>(relaxed = true) {
                    every { responseCode } returns HttpURLConnection.HTTP_MOVED_TEMP
                    every { getHeaderField("Location") } returns "https://cdn.example.com/hop"
                }.also { connections.add(it) }
            }
        )
        val destFile = File(tempDir, "model.litertlm.part")

        val result = downloader.downloadToFile(
            url = "https://example.com/model.litertlm",
            destinationFile = destFile,
            expectedSizeBytes = 100L,
            onProgress = { _, _ -> }
        )

        assertTrue(result.isFailure)
        assertTrue(result.exceptionOrNull() is IOException)
        assertEquals(HttpModelPackDownloader.MAX_REDIRECTS + 1, connections.size)
        connections.forEach { conn ->
            verify(exactly = 1) { conn.disconnect() }
        }
    }

    @Test
    fun `returns SocketTimeoutException failure and disconnects when connect times out`() = runTest {
        val connection = mockk<HttpURLConnection>(relaxed = true) {
            every { responseCode } throws SocketTimeoutException("failed to connect")
        }
        val downloader = HttpModelPackDownloader(connectionFactory = { connection })
        val destFile = File(tempDir, "model.litertlm.part")

        val result = downloader.downloadToFile(
            url = "https://models.splittrip.eu/model.litertlm",
            destinationFile = destFile,
            expectedSizeBytes = 100L,
            onProgress = { _, _ -> }
        )

        assertTrue(result.isFailure)
        assertTrue(result.exceptionOrNull() is SocketTimeoutException)
        verify(exactly = 1) { connection.disconnect() }
    }
}
