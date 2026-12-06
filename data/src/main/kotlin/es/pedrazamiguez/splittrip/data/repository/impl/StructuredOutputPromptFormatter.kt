package es.pedrazamiguez.splittrip.data.repository.impl

internal object StructuredOutputPromptFormatter {

    fun buildSchemaInstruction(jsonSchema: String): String {
        return "Respond ONLY with a valid JSON object conforming strictly to this schema. " +
            "Do not include markdown fences or commentary.\nSchema:\n$jsonSchema"
    }

    fun prependSchemaInstruction(prompt: String, jsonSchema: String): String {
        if (jsonSchema.isBlank()) return prompt
        return "${buildSchemaInstruction(jsonSchema)}\n\n$prompt"
    }
}
