package com.stan.sumai.study

import com.stan.sumai.network.Content
import com.stan.sumai.network.GeminiApiService
import com.stan.sumai.network.GeminiRequest
import com.stan.sumai.network.GenerationConfig
import com.stan.sumai.network.Part
import java.io.IOException
import kotlin.random.Random

/** Error al generar material de estudio, con un mensaje listo para mostrar. */
class StudyException(message: String) : Exception(message)

/**
 * Pide a Gemini tarjetas o un quiz con salida JSON estructurada y devuelve
 * solo lo que pasa la validación de [StudyContent].
 */
class StudyGenerator(private val service: GeminiApiService) {

    suspend fun cards(title: String, content: String, existingFronts: Collection<String>): List<CardDraft> {
        val count = StudyContent.suggestedCardCount(content.length)
        val json = ask(StudyContent.cardsPrompt(title, content, count), StudyContent.cardsSchema)
        return StudyContent.parseCards(json, existingFronts).ifEmpty {
            throw StudyException("Gemini no devolvió tarjetas nuevas. Intenta de nuevo.")
        }
    }

    suspend fun quiz(title: String, content: String, random: Random = Random.Default): List<QuizQuestion> {
        val json = ask(StudyContent.quizPrompt(title, content, StudyContent.QUIZ_QUESTIONS), StudyContent.quizSchema)
        return StudyContent.parseQuiz(json, random).ifEmpty {
            throw StudyException("Gemini no devolvió preguntas válidas. Intenta de nuevo.")
        }
    }

    private suspend fun ask(prompt: String, schema: Map<String, Any>): String {
        val request = GeminiRequest(
            contents = listOf(Content(parts = listOf(Part(text = prompt)))),
            generationConfig = GenerationConfig("application/json", schema, temperature = 0.4)
        )
        val response = try {
            service.generateContent(request)
        } catch (e: IOException) {
            throw StudyException("Sin conexión con Gemini. Revisa tu internet.")
        }
        if (!response.isSuccessful) {
            throw StudyException(
                when (response.code()) {
                    429 -> "Llegaste al límite de peticiones de Gemini. Espera un minuto."
                    400, 403 -> "Gemini rechazó la petición. Revisa la API key."
                    in 500..599 -> "Gemini no está disponible ahora. Intenta más tarde."
                    else -> "Error ${response.code()} de Gemini."
                }
            )
        }
        return response.body()?.candidates?.firstOrNull()?.content?.parts?.firstNotNullOfOrNull { it.text }
            ?: throw StudyException("Gemini no devolvió respuesta.")
    }
}
