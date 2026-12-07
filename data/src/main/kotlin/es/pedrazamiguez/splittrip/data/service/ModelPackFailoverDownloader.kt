package es.pedrazamiguez.splittrip.data.service

import java.io.File
import java.io.IOException
import java.net.URI
import kotlin.coroutines.cancellation.CancellationException
import timber.log.Timber

internal class ModelPackFailoverDownloader(
    private val downloader: ModelPackDownloader
) {

    suspend fun downloadWithFailover(
        primaryUrl: String,
        fallbackUrls: List<String>,
        destinationFile: File,
        expectedSizeBytes: Long,
        onAttemptCleanup: () -> Unit,
        onProgress: suspend (downloadedBytes: Long, totalBytes: Long) -> Unit
    ): Result<Long> {
        val trimmedPrimaryUrl = primaryUrl.trim()
        if (trimmedPrimaryUrl.isBlank()) {
            return Result.failure(IllegalArgumentException("Primary download URL must not be blank"))
        }

        val candidateUrls = buildCandidateUrls(trimmedPrimaryUrl, fallbackUrls)
        for ((index, candidateUrl) in candidateUrls.withIndex()) {
            if (index > 0) {
                onProgress(0L, expectedSizeBytes)
            }
            val result = downloader.downloadToFile(
                url = candidateUrl,
                destinationFile = destinationFile,
                expectedSizeBytes = expectedSizeBytes,
                onProgress = onProgress
            )
            if (result.isSuccess) {
                logFallbackSuccessIfNeeded(index, candidateUrl)
                return result
            }
            val failure = result.exceptionOrNull() ?: IOException("Unknown download failure")
            if (failure is CancellationException) throw failure
            if (!isRetryableNetworkFailure(failure) || index == candidateUrls.lastIndex) {
                return Result.failure(failure)
            }
            Timber.w(
                failure,
                "ModelPackFailoverDownloader: Mirror #%d (%s) failed; cleaning up before next mirror",
                index,
                extractHostForLog(candidateUrl)
            )
            onAttemptCleanup()
        }
        return Result.failure(IOException("No download mirrors available"))
    }

    private fun buildCandidateUrls(primaryUrl: String, fallbackUrls: List<String>): List<String> {
        val validFallbacks = fallbackUrls
            .map { it.trim() }
            .filter { url ->
                url.startsWith(HTTPS_SCHEME, ignoreCase = true) &&
                    url.substring(HTTPS_SCHEME.length).isNotBlank()
            }
        return (listOf(primaryUrl) + validFallbacks).distinct()
    }

    private fun isRetryableNetworkFailure(failure: Throwable): Boolean =
        failure is IOException && !isStorageFullError(failure)

    private fun logFallbackSuccessIfNeeded(index: Int, candidateUrl: String) {
        if (index > 0) {
            Timber.i(
                "ModelPackFailoverDownloader: Mirror #%d (%s) succeeded",
                index,
                extractHostForLog(candidateUrl)
            )
        }
    }

    private fun extractHostForLog(url: String): String =
        runCatching { URI(url).host }
            .getOrNull()
            ?.takeIf { it.isNotBlank() }
            ?: UNKNOWN_HOST

    companion object {
        private const val HTTPS_SCHEME = "https://"
        private const val UNKNOWN_HOST = "unknown"

        fun isStorageFullError(error: Throwable): Boolean =
            generateSequence(error) { it.cause }.any { cause ->
                val message = cause.message.orEmpty().lowercase()
                message.contains("enospc") || message.contains("no space")
            }
    }
}
