package es.pedrazamiguez.splittrip.domain.exception

sealed class AiCoreException(
    message: String,
    cause: Throwable? = null
) : Exception(message, cause)

class AiCoreModelUnavailableException(
    message: String = "On-device AI model is currently unavailable or still downloading",
    cause: Throwable? = null
) : AiCoreException(message, cause)

class AiCoreInsufficientStorageException(
    message: String = "Not enough device storage to prepare or download the on-device AI model",
    cause: Throwable? = null
) : AiCoreException(message, cause)

class AiCoreUpdateRequiredException(
    message: String = "A system or Android AICore update is required for on-device AI",
    cause: Throwable? = null
) : AiCoreException(message, cause)

class AiCoreBusyException(
    message: String = "On-device AI service is currently busy",
    cause: Throwable? = null
) : AiCoreException(message, cause)

class AiCoreServiceDisconnectedException(
    message: String = "On-device AI service disconnected unexpectedly",
    cause: Throwable? = null
) : AiCoreException(message, cause)

class AiCoreInferenceException(
    message: String = "On-device AI inference failed",
    cause: Throwable? = null
) : AiCoreException(message, cause)
