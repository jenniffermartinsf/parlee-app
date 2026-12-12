package com.parlee.app.data.ai

import com.google.firebase.ai.FirebaseAI
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig

/** Modelo do Gemini usado pelo juiz. */
const val GEMINI_MODEL = "gemini-3.5-flash"

/**
 * O que o [GeminiJudge] precisa de um modelo: mandar instruções, pedido e esquema e
 * receber o texto JSON. Separado do Firebase para o juiz ser testado sem rede.
 */
fun interface JsonModel {
    suspend fun generate(system: String, prompt: String, schema: Schema): String
}

/**
 * Gemini pelo Firebase AI Logic: a chamada passa pelo projeto Firebase (com App Check),
 * então nenhuma chave da API do Gemini fica no APK.
 */
class FirebaseJsonModel(
    private val ai: FirebaseAI,
    private val modelName: String = GEMINI_MODEL,
) : JsonModel {

    override suspend fun generate(system: String, prompt: String, schema: Schema): String {
        // Instrução de sistema e esquema são da instância; criar uma por pedido é barato.
        val model = ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                temperature = 0.3f
                maxOutputTokens = 4096
                responseMimeType = "application/json"
                responseSchema = schema
            },
            systemInstruction = content { text(system) },
        )
        return model.generateContent(prompt).text.orEmpty().ifBlank { error("Resposta vazia do Gemini") }
    }
}
