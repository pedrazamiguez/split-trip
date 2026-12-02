package es.pedrazamiguez.splittrip.data.aicore

import com.google.ai.edge.aicore.ConnectionException
import com.google.ai.edge.aicore.DownloadException
import com.google.ai.edge.aicore.GenerativeAIException
import com.google.ai.edge.aicore.GenerativeAIException.ErrorCode
import com.google.ai.edge.aicore.PreparationException
import es.pedrazamiguez.splittrip.domain.exception.AiCoreBusyException
import es.pedrazamiguez.splittrip.domain.exception.AiCoreException
import es.pedrazamiguez.splittrip.domain.exception.AiCoreInferenceException
import es.pedrazamiguez.splittrip.domain.exception.AiCoreInsufficientStorageException
import es.pedrazamiguez.splittrip.domain.exception.AiCoreModelUnavailableException
import es.pedrazamiguez.splittrip.domain.exception.AiCoreServiceDisconnectedException
import es.pedrazamiguez.splittrip.domain.exception.AiCoreUpdateRequiredException

internal object AICoreErrorMapper {

    private const val MAX_CAUSE_CHAIN_DEPTH = 5

    private val RESET_ENGINE_ERROR_CODES = setOf(
        ErrorCode.IPC_ERROR,
        ErrorCode.NOT_AVAILABLE,
        ErrorCode.NOT_ENOUGH_DISK_SPACE,
        ErrorCode.BINDING_FAILURE,
        ErrorCode.SERVICE_DISCONNECTED,
        ErrorCode.BINDING_DIED,
        ErrorCode.NEEDS_SYSTEM_UPDATE,
        ErrorCode.NULL_BINDING
    )

    fun shouldResetEnginePrepared(throwable: Throwable): Boolean {
        val aiException = throwable.findGenerativeAIException() ?: return false
        return aiException.errorCode in RESET_ENGINE_ERROR_CODES ||
            aiException is ConnectionException ||
            aiException is PreparationException ||
            aiException is DownloadException
    }

    fun mapThrowable(
        throwable: Throwable,
        downloadState: AICoreDownloadState = AICoreDownloadState.Idle
    ): Throwable {
        val aiException = throwable.findGenerativeAIException() ?: return throwable
        return mapByErrorCode(aiException)
            ?: mapFromDownloadState(aiException, downloadState)
            ?: mapByExceptionSubclass(aiException)
            ?: AiCoreInferenceException(
                message = aiException.message?.takeIf { it.isNotBlank() }
                    ?: formatDiagnostic("On-device AI inference failed", aiException),
                cause = aiException
            )
    }

    private fun mapByErrorCode(aiException: GenerativeAIException): AiCoreException? {
        return when (aiException.errorCode) {
            ErrorCode.NOT_ENOUGH_DISK_SPACE -> AiCoreInsufficientStorageException(
                message = formatDiagnostic("Not enough disk space for on-device AI model", aiException),
                cause = aiException
            )
            ErrorCode.NEEDS_SYSTEM_UPDATE -> AiCoreUpdateRequiredException(
                message = formatDiagnostic("System or Android AICore update required", aiException),
                cause = aiException
            )
            ErrorCode.NOT_AVAILABLE -> AiCoreModelUnavailableException(
                message = formatDiagnostic("On-device AI model unavailable or downloading", aiException),
                cause = aiException
            )
            ErrorCode.BUSY -> AiCoreBusyException(
                message = formatDiagnostic("On-device AI service is busy", aiException),
                cause = aiException
            )
            ErrorCode.BINDING_FAILURE,
            ErrorCode.SERVICE_DISCONNECTED,
            ErrorCode.BINDING_DIED,
            ErrorCode.NULL_BINDING,
            ErrorCode.IPC_ERROR -> AiCoreServiceDisconnectedException(
                message = formatDiagnostic("On-device AI service disconnected", aiException),
                cause = aiException
            )
            else -> null
        }
    }

    private fun mapFromDownloadState(
        aiException: GenerativeAIException,
        downloadState: AICoreDownloadState
    ): AiCoreException? {
        val isDownloadOrGenericFailure = aiException is DownloadException ||
            aiException is PreparationException ||
            aiException.errorCode == ErrorCode.UNKNOWN
        if (!isDownloadOrGenericFailure) return null

        return when (downloadState) {
            is AICoreDownloadState.Failed -> mapDownloadFailureState(aiException, downloadState)
            AICoreDownloadState.Pending,
            is AICoreDownloadState.Downloading -> AiCoreModelUnavailableException(
                message = formatDiagnostic("On-device AI model is currently downloading", aiException),
                cause = aiException
            )
            AICoreDownloadState.Idle,
            AICoreDownloadState.Completed -> null
        }
    }

    private fun mapDownloadFailureState(
        aiException: GenerativeAIException,
        downloadState: AICoreDownloadState.Failed
    ): AiCoreException {
        return when {
            downloadState.failureStatus == AICoreDownloadStateTracker.FAILURE_STATUS_NOT_ENOUGH_DISK_SPACE ||
                downloadState.errorCode == ErrorCode.NOT_ENOUGH_DISK_SPACE ->
                AiCoreInsufficientStorageException(
                    message = formatDiagnostic("Not enough disk space for on-device AI model", aiException),
                    cause = aiException
                )
            downloadState.errorCode == ErrorCode.NEEDS_SYSTEM_UPDATE ->
                AiCoreUpdateRequiredException(
                    message = formatDiagnostic("System or Android AICore update required", aiException),
                    cause = aiException
                )
            else ->
                AiCoreModelUnavailableException(
                    message = formatDiagnostic("On-device AI model download failed", aiException),
                    cause = aiException
                )
        }
    }

    private fun mapByExceptionSubclass(aiException: GenerativeAIException): AiCoreException? {
        return when (aiException) {
            is DownloadException -> AiCoreModelUnavailableException(
                message = formatDiagnostic("On-device AI model download failed", aiException),
                cause = aiException
            )
            is PreparationException -> AiCoreModelUnavailableException(
                message = formatDiagnostic("On-device AI model preparation failed", aiException),
                cause = aiException
            )
            is ConnectionException -> AiCoreServiceDisconnectedException(
                message = formatDiagnostic("On-device AI service connection failed", aiException),
                cause = aiException
            )
            else -> null
        }
    }

    private fun Throwable.findGenerativeAIException(): GenerativeAIException? {
        return generateSequence(this) { it.cause }
            .take(MAX_CAUSE_CHAIN_DEPTH)
            .filterIsInstance<GenerativeAIException>()
            .firstOrNull()
    }

    private fun formatDiagnostic(summary: String, aiException: GenerativeAIException): String {
        val sdkMessage = aiException.message?.takeIf { it.isNotBlank() }
        return if (sdkMessage != null) {
            "$summary (errorCode=${aiException.errorCode}): $sdkMessage"
        } else {
            "$summary (errorCode=${aiException.errorCode})"
        }
    }
}
