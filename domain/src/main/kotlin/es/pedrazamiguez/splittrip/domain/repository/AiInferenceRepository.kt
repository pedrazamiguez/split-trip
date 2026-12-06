package es.pedrazamiguez.splittrip.domain.repository

import es.pedrazamiguez.splittrip.domain.enums.AiEngineType

interface AiInferenceRepository {
    /**
     * Executes unconstrained text generation for [prompt] and returns raw model output.
     */
    suspend fun generateContent(prompt: String): Result<String>

    /**
     * Guides or constrains model output to a valid JSON object conforming to [jsonSchema]
     * (via native engine system instruction or constrained decoding when supported, or by
     * prepending a schema instruction to [prompt] when the underlying SDK lacks native schema
     * configuration) and returns JSON sanitized of reasoning blocks, markdown code fences,
     * and surrounding prose.
     */
    suspend fun generateStructuredOutput(prompt: String, jsonSchema: String): Result<String>

    fun getEngineType(): AiEngineType
}
