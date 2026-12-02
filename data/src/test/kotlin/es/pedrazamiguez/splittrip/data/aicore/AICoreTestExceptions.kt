package es.pedrazamiguez.splittrip.data.aicore

import com.google.ai.edge.aicore.ConnectionException
import com.google.ai.edge.aicore.DownloadException
import com.google.ai.edge.aicore.GenerativeAIException
import com.google.ai.edge.aicore.InferenceException
import com.google.ai.edge.aicore.PreparationException

private inline fun <reified T : GenerativeAIException> newAiCoreException(
    message: String,
    cause: Throwable?,
    errorCode: Int
): T = T::class.java
    .getConstructor(String::class.java, Throwable::class.java, Int::class.javaPrimitiveType)
    .newInstance(message, cause, errorCode)

internal fun downloadException(
    message: String,
    cause: Throwable? = null,
    errorCode: Int
): DownloadException = newAiCoreException(message, cause, errorCode)

internal fun connectionException(
    message: String,
    cause: Throwable? = null,
    errorCode: Int
): ConnectionException = newAiCoreException(message, cause, errorCode)

internal fun preparationException(
    message: String,
    cause: Throwable? = null,
    errorCode: Int
): PreparationException = newAiCoreException(message, cause, errorCode)

internal fun inferenceException(
    message: String,
    cause: Throwable? = null,
    errorCode: Int
): InferenceException = newAiCoreException(message, cause, errorCode)
