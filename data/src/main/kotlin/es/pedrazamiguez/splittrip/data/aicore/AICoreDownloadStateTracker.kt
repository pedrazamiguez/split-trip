package es.pedrazamiguez.splittrip.data.aicore

import com.google.ai.edge.aicore.DownloadCallback
import com.google.ai.edge.aicore.GenerativeAIException
import java.util.concurrent.atomic.AtomicReference
import timber.log.Timber

internal sealed interface AICoreDownloadState {
    data object Idle : AICoreDownloadState
    data object Pending : AICoreDownloadState
    data class Downloading(
        val totalBytesDownloaded: Long,
        val bytesToDownload: Long?
    ) : AICoreDownloadState
    data object Completed : AICoreDownloadState
    data class Failed(
        val failureStatus: String?,
        val errorCode: Int
    ) : AICoreDownloadState
}

internal class AICoreDownloadStateTracker : DownloadCallback {

    private val stateRef = AtomicReference<AICoreDownloadState>(AICoreDownloadState.Idle)
    private val totalBytesToDownloadRef = AtomicReference<Long?>(null)
    private val lastLoggedProgressBytesRef = AtomicReference<Long>(0L)

    fun currentState(): AICoreDownloadState = stateRef.get()

    fun clearFailureState() {
        stateRef.updateAndGet { current ->
            if (current is AICoreDownloadState.Failed) AICoreDownloadState.Idle else current
        }
    }

    override fun onDownloadPending() {
        stateRef.set(AICoreDownloadState.Pending)
        Timber.i("AICoreDownloadStateTracker: model download pending")
    }

    override fun onDownloadStarted(bytesToDownload: Long) {
        totalBytesToDownloadRef.set(bytesToDownload)
        lastLoggedProgressBytesRef.set(0L)
        stateRef.set(
            AICoreDownloadState.Downloading(
                totalBytesDownloaded = 0L,
                bytesToDownload = bytesToDownload
            )
        )
        Timber.i("AICoreDownloadStateTracker: model download started (%d bytes)", bytesToDownload)
    }

    override fun onDownloadProgress(totalBytesDownloaded: Long) {
        val totalBytes = totalBytesToDownloadRef.get()
        stateRef.set(
            AICoreDownloadState.Downloading(
                totalBytesDownloaded = totalBytesDownloaded,
                bytesToDownload = totalBytes
            )
        )
        val lastLogged = lastLoggedProgressBytesRef.get()
        if (totalBytesDownloaded - lastLogged >= PROGRESS_LOG_STEP_BYTES &&
            lastLoggedProgressBytesRef.compareAndSet(lastLogged, totalBytesDownloaded)
        ) {
            Timber.d(
                "AICoreDownloadStateTracker: download progress %d / %s bytes",
                totalBytesDownloaded,
                totalBytes?.toString() ?: "unknown"
            )
        }
    }

    override fun onDownloadCompleted() {
        stateRef.set(AICoreDownloadState.Completed)
        Timber.i("AICoreDownloadStateTracker: model download completed")
    }

    override fun onDownloadDidNotStart(e: GenerativeAIException) {
        stateRef.set(
            AICoreDownloadState.Failed(
                failureStatus = null,
                errorCode = e.errorCode
            )
        )
        Timber.w(e, "AICoreDownloadStateTracker: model download did not start (errorCode=%d)", e.errorCode)
    }

    override fun onDownloadFailed(failureStatus: String, e: GenerativeAIException) {
        stateRef.set(
            AICoreDownloadState.Failed(
                failureStatus = failureStatus,
                errorCode = e.errorCode
            )
        )
        Timber.w(
            e,
            "AICoreDownloadStateTracker: model download failed (status=%s, errorCode=%d)",
            failureStatus,
            e.errorCode
        )
    }

    companion object {
        const val FAILURE_STATUS_NOT_ENOUGH_DISK_SPACE = "NOT_ENOUGH_DISK_SPACE"
        const val FAILURE_STATUS_INVALID_FEATURE = "INVALID_FEATURE"
        private const val PROGRESS_LOG_STEP_BYTES = 10_485_760L
    }
}
