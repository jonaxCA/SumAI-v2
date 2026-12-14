package com.stan.sumai.study

import com.google.gson.JsonArray
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import com.stan.sumai.ui.notes.TextMatch
import kotlin.random.Random

/** Tarjeta propuesta por Gemini, antes de guardarse. */
data class CardDraft(val front: String, val back: String)

/** Pregunta de opción múltiple ya validada y con las opciones mezcladas. */
data class QuizQuestion(
    val question: String,
    val options: List<String>,
    val correctIndex: Int,
    val explanation: String,
)

/**
 * Prompts, esquemas JSON y validación de lo que devuelve Gemini para la fase
 * de estudio. Todo puro: StudyContentTest lo prueba sin red.
 *
 * Aunque se pide JSON con esquema, la respuesta se revisa igual: se descartan
 * tarjetas vacías o repetidas y preguntas mal formadas, y las opciones se
 * mezclan aquí porque los modelos tienden a poner la correcta primero.
 */
object StudyContent {

    const val MAX_CARDS = 12
    const val QUIZ_QUESTIONS = 5
    const val OPTIONS = 4

    /** Más texto, más tarjetas: entre 4 y 10. */
    fun suggestedCardCount(contentLength: Int): Int = (contentLength / 250).coerceIn(4, 10)

    fun cardsPrompt(title: String, content: String, count: Int): String = listOf(
        "Eres un asistente de estudio. Crea $count flashcards en español a partir del apunte.",
        "Cada tarjeta tiene un frente (pregunta o concepto breve) y un reverso (respuesta clara de una o dos oraciones).",
        "Cubre las ideas más importantes, sin repetir tarjetas y sin inventar datos que no estén en el apunte.",
        "",
        "Título: $title",
        "",
        "Apunte:",
        content
    ).joinToString("\n")

    fun quizPrompt(title: String, content: String, count: Int): String = listOf(
        "Eres un asistente de estudio. Crea un quiz de $count preguntas de opción múltiple en español sobre el apunte.",
        "Cada pregunta tiene exactamente $OPTIONS opciones distintas y solo una correcta; las incorrectas deben ser plausibles.",
        "Indica el índice (0 a ${OPTIONS - 1}) de la correcta y una explicación breve basada en el apunte.",
        "No inventes datos que no estén en el apunte.",
        "",
        "Título: $title",
        "",
        "Apunte:",
        content
    ).joinToString("\n")

    /** Esquema para Gemini: arreglo de {front, back}. */
    val cardsSchema: Map<String, Any> = mapOf(
        "type" to "ARRAY",
        "items" to mapOf(
            "type" to "OBJECT",
            "properties" to mapOf(
                "front" to mapOf("type" to "STRING"),
                "back" to mapOf("type" to "STRING"),
            ),
            "required" to listOf("front", "back"),
        ),
    )

    /** Esquema para Gemini: arreglo de {question, options[], correctIndex, explanation}. */
    val quizSchema: Map<String, Any> = mapOf(
        "type" to "ARRAY",
        "items" to mapOf(
            "type" to "OBJECT",
            "properties" to mapOf(
                "question" to mapOf("type" to "STRING"),
                "options" to mapOf("type" to "ARRAY", "items" to mapOf("type" to "STRING")),
                "correctIndex" to mapOf("type" to "INTEGER"),
                "explanation" to mapOf("type" to "STRING"),
            ),
            "required" to listOf("question", "options", "correctIndex", "explanation"),
        ),
    )

    /**
     * Tarjetas válidas del JSON de Gemini: sin vacías, sin repetidas (también
     * contra [existingFronts], sin distinguir acentos) y como máximo [MAX_CARDS].
     */
    fun parseCards(json: String, existingFronts: Collection<String> = emptyList()): List<CardDraft> {
        val seen = existingFronts.map { key(it) }.toMutableSet()
        return array(json).mapNotNull { element ->
            val obj = element as? JsonObject ?: return@mapNotNull null
            val front = obj.string("front")
            val back = obj.string("back")
            if (front.isEmpty() || back.isEmpty() || !seen.add(key(front))) null else CardDraft(front, back)
        }.take(MAX_CARDS)
    }

    /**
     * Preguntas válidas: texto no vacío, exactamente [OPTIONS] opciones
     * distintas y un índice correcto en rango. Las opciones se mezclan con
     * [random] y el índice se recalcula.
     */
    fun parseQuiz(json: String, random: Random = Random.Default): List<QuizQuestion> =
        array(json).mapNotNull { element ->
            val obj = element as? JsonObject ?: return@mapNotNull null
            val question = obj.string("question")
            val options = (obj.get("options") as? JsonArray)
                ?.mapNotNull { runCatching { it.asString.trim() }.getOrNull() }
                .orEmpty()
            val correct = runCatching { obj.get("correctIndex").asInt }.getOrDefault(-1)
            val valid = question.isNotEmpty() && options.size == OPTIONS && options.none { it.isEmpty() } &&
                options.map(::key).toSet().size == OPTIONS && correct in options.indices
            if (!valid) return@mapNotNull null

            val order = options.indices.shuffled(random)
            QuizQuestion(
                question = question,
                options = order.map { options[it] },
                correctIndex = order.indexOf(correct),
                explanation = obj.string("explanation"),
            )
        }.take(QUIZ_QUESTIONS)

    /** Acepta el JSON directo o envuelto en ```json … ``` por si el modelo lo agrega. */
    private fun array(json: String): JsonArray {
        val clean = json.trim().removePrefix("```json").removePrefix("```").removeSuffix("```").trim()
        return runCatching { JsonParser.parseString(clean).asJsonArray }.getOrElse { JsonArray() }
    }

    private fun JsonObject.string(name: String): String =
        runCatching { get(name).asString.trim() }.getOrDefault("")

    /** Clave para detectar repetidas: sin acentos, mayúsculas, espacios ni signos ("¿Qué…?" = "que…"). */
    private fun key(text: String) = TextMatch.fold(text).filter { it.isLetterOrDigit() }
}
