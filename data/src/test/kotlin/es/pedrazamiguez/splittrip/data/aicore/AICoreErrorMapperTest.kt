package es.pedrazamiguez.splittrip.data.aicore

import com.google.ai.edge.aicore.GenerativeAIException.ErrorCode
import es.pedrazamiguez.splittrip.domain.exception.AiCoreBusyException
import es.pedrazamiguez.splittrip.domain.exception.AiCoreInferenceException
import es.pedrazamiguez.splittrip.domain.exception.AiCoreInsufficientStorageException
import es.pedrazamiguez.splittrip.domain.exception.AiCoreModelUnavailableException
import es.pedrazamiguez.splittrip.domain.exception.AiCoreServiceDisconnectedException
import es.pedrazamiguez.splittrip.domain.exception.AiCoreUpdateRequiredException
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertSame
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class AICoreErrorMapperTest {

    @Test
    fun `maps NOT_ENOUGH_DISK_SPACE to AiCoreInsufficientStorageException and requests engine reset`() {
        val sdkError = downloadException("disk full", null, ErrorCode.NOT_ENOUGH_DISK_SPACE)

        assertTrue(AICoreErrorMapper.shouldResetEnginePrepared(sdkError))
        val mapped = AICoreErrorMapper.mapThrowable(sdkError)
        assertTrue(mapped is AiCoreInsufficientStorageException)
        assertSame(sdkError, mapped.cause)
    }

    @Test
    fun `maps NEEDS_SYSTEM_UPDATE to AiCoreUpdateRequiredException and requests engine reset`() {
        val sdkError = preparationException("update required", null, ErrorCode.NEEDS_SYSTEM_UPDATE)

        assertTrue(AICoreErrorMapper.shouldResetEnginePrepared(sdkError))
        val mapped = AICoreErrorMapper.mapThrowable(sdkError)
        assertTrue(mapped is AiCoreUpdateRequiredException)
        assertSame(sdkError, mapped.cause)
    }

    @Test
    fun `maps NOT_AVAILABLE to AiCoreModelUnavailableException and requests engine reset`() {
        val sdkError = preparationException("not available", null, ErrorCode.NOT_AVAILABLE)

        assertTrue(AICoreErrorMapper.shouldResetEnginePrepared(sdkError))
        val mapped = AICoreErrorMapper.mapThrowable(sdkError)
        assertTrue(mapped is AiCoreModelUnavailableException)
        assertSame(sdkError, mapped.cause)
    }

    @Test
    fun `maps BUSY to AiCoreBusyException without resetting engine`() {
        val sdkError = inferenceException("busy", null, ErrorCode.BUSY)

        assertFalse(AICoreErrorMapper.shouldResetEnginePrepared(sdkError))
        val mapped = AICoreErrorMapper.mapThrowable(sdkError)
        assertTrue(mapped is AiCoreBusyException)
        assertSame(sdkError, mapped.cause)
    }

    @Test
    fun `maps disconnect and binding error codes to AiCoreServiceDisconnectedException and requests engine reset`() {
        val codes = listOf(
            ErrorCode.SERVICE_DISCONNECTED,
            ErrorCode.BINDING_DIED,
            ErrorCode.BINDING_FAILURE,
            ErrorCode.NULL_BINDING,
            ErrorCode.IPC_ERROR
        )

        codes.forEach { code ->
            val sdkError = inferenceException("disconnect $code", null, code)
            assertTrue(AICoreErrorMapper.shouldResetEnginePrepared(sdkError))
            val mapped = AICoreErrorMapper.mapThrowable(sdkError)
            assertTrue(mapped is AiCoreServiceDisconnectedException)
            assertSame(sdkError, mapped.cause)
        }
    }

    @Test
    fun `maps ConnectionException UNKNOWN to AiCoreServiceDisconnectedException and resets engine`() {
        val sdkError = connectionException("conn", null, ErrorCode.UNKNOWN)

        assertTrue(AICoreErrorMapper.shouldResetEnginePrepared(sdkError))
        val mapped = AICoreErrorMapper.mapThrowable(sdkError)
        assertTrue(mapped is AiCoreServiceDisconnectedException)
        assertSame(sdkError, mapped.cause)
    }

    @Test
    fun `maps PreparationException and DownloadException UNKNOWN to unavailable and resets engine`() {
        val prepError = preparationException("prep", null, ErrorCode.UNKNOWN)
        val downloadError = downloadException("download", null, ErrorCode.UNKNOWN)

        assertTrue(AICoreErrorMapper.shouldResetEnginePrepared(prepError))
        assertTrue(AICoreErrorMapper.mapThrowable(prepError) is AiCoreModelUnavailableException)

        assertTrue(AICoreErrorMapper.shouldResetEnginePrepared(downloadError))
        assertTrue(AICoreErrorMapper.mapThrowable(downloadError) is AiCoreModelUnavailableException)
    }

    @Test
    fun `enriches DownloadException UNKNOWN with Failed disk space state to insufficient storage`() {
        val sdkError = downloadException("unknown", null, ErrorCode.UNKNOWN)
        val downloadState = AICoreDownloadState.Failed(
            failureStatus = AICoreDownloadStateTracker.FAILURE_STATUS_NOT_ENOUGH_DISK_SPACE,
            errorCode = ErrorCode.UNKNOWN
        )

        val mapped = AICoreErrorMapper.mapThrowable(sdkError, downloadState)
        assertTrue(mapped is AiCoreInsufficientStorageException)
        assertSame(sdkError, mapped.cause)
    }

    @Test
    fun `enriches UNKNOWN errorCode during active Downloading or Pending state to AiCoreModelUnavailableException`() {
        val sdkError = inferenceException("unknown", null, ErrorCode.UNKNOWN)

        val pendingMapped = AICoreErrorMapper.mapThrowable(sdkError, AICoreDownloadState.Pending)
        assertTrue(pendingMapped is AiCoreModelUnavailableException)

        val downloadingMapped = AICoreErrorMapper.mapThrowable(
            sdkError,
            AICoreDownloadState.Downloading(totalBytesDownloaded = 100L, bytesToDownload = 1_000L)
        )
        assertTrue(downloadingMapped is AiCoreModelUnavailableException)
    }

    @Test
    fun `maps REQUEST_TOO_LARGE and COMPUTE_ERROR to AiCoreInferenceException without engine reset`() {
        val tooLarge = inferenceException("too large", null, ErrorCode.REQUEST_TOO_LARGE)
        val computeError = inferenceException("compute", null, ErrorCode.COMPUTE_ERROR)

        assertFalse(AICoreErrorMapper.shouldResetEnginePrepared(tooLarge))
        val mappedTooLarge = AICoreErrorMapper.mapThrowable(tooLarge)
        assertTrue(mappedTooLarge is AiCoreInferenceException)
        assertEquals("too large", mappedTooLarge.message)

        assertFalse(AICoreErrorMapper.shouldResetEnginePrepared(computeError))
        val mappedCompute = AICoreErrorMapper.mapThrowable(computeError)
        assertTrue(mappedCompute is AiCoreInferenceException)
        assertEquals("compute", mappedCompute.message)
    }

    @Test
    fun `unwraps GenerativeAIException nested in cause chain`() {
        val rootSdkError = connectionException("disconnected", null, ErrorCode.SERVICE_DISCONNECTED)
        val wrapped = IllegalStateException("wrapper", rootSdkError)

        assertTrue(AICoreErrorMapper.shouldResetEnginePrepared(wrapped))
        val mapped = AICoreErrorMapper.mapThrowable(wrapped)
        assertTrue(mapped is AiCoreServiceDisconnectedException)
        assertSame(rootSdkError, mapped.cause)
    }

    @Test
    fun `returns non-AICore RuntimeException unchanged without resetting engine`() {
        val plainError = RuntimeException("plain failure")

        assertFalse(AICoreErrorMapper.shouldResetEnginePrepared(plainError))
        assertSame(plainError, AICoreErrorMapper.mapThrowable(plainError))
    }
}
