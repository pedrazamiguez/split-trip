package es.pedrazamiguez.splittrip.data.repository.impl

import com.google.ai.edge.aicore.GenerativeModel
import es.pedrazamiguez.splittrip.data.aicore.AICoreDownloadStateTracker
import es.pedrazamiguez.splittrip.data.aicore.AICoreErrorMapper
import es.pedrazamiguez.splittrip.data.service.JsonSanitizer
import es.pedrazamiguez.splittrip.domain.enums.AiEngineType
import es.pedrazamiguez.splittrip.domain.repository.AiInferenceRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import timber.log.Timber

internal class AICoreInferenceRepositoryImpl(
    private val generativeModel: GenerativeModel,
    private val downloadStateTracker: AICoreDownloadStateTracker = AICoreDownloadStateTracker(),
    private val defaultDispatcher: CoroutineDispatcher = Dispatchers.Default
) : AiInferenceRepository {

    @Volatile private var enginePrepared = false
    private val preparationMutex = Mutex()

    override suspend fun generateContent(prompt: String): Result<String> = withContext(defaultDispatcher) {
        try {
            ensureEngineReady()
            val response = generativeModel.generateContent(prompt)
            val text = response.text ?: ""
            Result.success(text)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (AICoreErrorMapper.shouldResetEnginePrepared(e)) {
                Timber.w("AICoreInferenceRepositoryImpl: resetting enginePrepared after recoverable failure")
                enginePrepared = false
            }
            val mapped = AICoreErrorMapper.mapThrowable(
                throwable = e,
                downloadState = downloadStateTracker.currentState()
            )
            Timber.e(mapped, "AICoreInferenceRepositoryImpl: generateContent failed")
            Result.failure(mapped)
        }
    }

    override suspend fun generateStructuredOutput(prompt: String, jsonSchema: String): Result<String> {
        val structuredPrompt = StructuredOutputPromptFormatter.prependSchemaInstruction(
            prompt = prompt,
            jsonSchema = jsonSchema
        )
        return generateContent(structuredPrompt).map { rawOutput ->
            JsonSanitizer.sanitize(rawOutput)
        }
    }

    override fun getEngineType(): AiEngineType = AiEngineType.AI_CORE_GEMMA_4

    private suspend fun ensureEngineReady() {
        if (enginePrepared) return
        preparationMutex.withLock {
            if (!enginePrepared) {
                downloadStateTracker.clearFailureState()
                Timber.d("AICoreInferenceRepositoryImpl: preparing inference engine (loading weights into NPU)…")
                val startMs = System.currentTimeMillis()
                generativeModel.prepareInferenceEngine()
                enginePrepared = true
                Timber.d(
                    "AICoreInferenceRepositoryImpl: inference engine ready in ${System.currentTimeMillis() - startMs}ms"
                )
            }
        }
    }
}
