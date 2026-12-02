package es.pedrazamiguez.splittrip.data.aicore

import com.google.ai.edge.aicore.GenerativeAIException.ErrorCode
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class AICoreDownloadStateTrackerTest {

    private val tracker = AICoreDownloadStateTracker()

    @Test
    fun `initial state is Idle`() {
        assertEquals(AICoreDownloadState.Idle, tracker.currentState())
    }

    @Test
    fun `onDownloadPending transitions state to Pending`() {
        tracker.onDownloadPending()

        assertEquals(AICoreDownloadState.Pending, tracker.currentState())
    }

    @Test
    fun `onDownloadStarted and onDownloadProgress track bytes accurately`() {
        tracker.onDownloadStarted(1_000_000L)
        assertEquals(
            AICoreDownloadState.Downloading(
                totalBytesDownloaded = 0L,
                bytesToDownload = 1_000_000L
            ),
            tracker.currentState()
        )

        tracker.onDownloadProgress(500_000L)
        assertEquals(
            AICoreDownloadState.Downloading(
                totalBytesDownloaded = 500_000L,
                bytesToDownload = 1_000_000L
            ),
            tracker.currentState()
        )
    }

    @Test
    fun `onDownloadCompleted transitions state to Completed`() {
        tracker.onDownloadCompleted()

        assertEquals(AICoreDownloadState.Completed, tracker.currentState())
    }

    @Test
    fun `onDownloadDidNotStart records Failed state with errorCode and null failureStatus`() {
        tracker.onDownloadDidNotStart(downloadException("blocked", null, ErrorCode.NOT_AVAILABLE))

        assertEquals(
            AICoreDownloadState.Failed(
                failureStatus = null,
                errorCode = ErrorCode.NOT_AVAILABLE
            ),
            tracker.currentState()
        )
    }

    @Test
    fun `onDownloadFailed records Failed state with failureStatus and errorCode`() {
        tracker.onDownloadFailed(
            AICoreDownloadStateTracker.FAILURE_STATUS_NOT_ENOUGH_DISK_SPACE,
            downloadException("disk full", null, ErrorCode.UNKNOWN)
        )

        assertEquals(
            AICoreDownloadState.Failed(
                failureStatus = AICoreDownloadStateTracker.FAILURE_STATUS_NOT_ENOUGH_DISK_SPACE,
                errorCode = ErrorCode.UNKNOWN
            ),
            tracker.currentState()
        )
    }

    @Test
    fun `clearFailureState resets Failed to Idle without clearing active Downloading or Completed states`() {
        tracker.onDownloadFailed(
            AICoreDownloadStateTracker.FAILURE_STATUS_NOT_ENOUGH_DISK_SPACE,
            downloadException("disk full", null, ErrorCode.UNKNOWN)
        )
        tracker.clearFailureState()
        assertEquals(AICoreDownloadState.Idle, tracker.currentState())

        tracker.onDownloadStarted(1_000_000L)
        tracker.onDownloadProgress(250_000L)
        tracker.clearFailureState()
        assertEquals(
            AICoreDownloadState.Downloading(
                totalBytesDownloaded = 250_000L,
                bytesToDownload = 1_000_000L
            ),
            tracker.currentState()
        )

        tracker.onDownloadCompleted()
        tracker.clearFailureState()
        assertEquals(AICoreDownloadState.Completed, tracker.currentState())
    }
}
