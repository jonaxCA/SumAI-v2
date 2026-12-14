package com.stan.sumai.study

import com.google.gson.Gson
import com.stan.sumai.network.Content
import com.stan.sumai.network.GeminiRequest
import com.stan.sumai.network.GenerationConfig
import com.stan.sumai.network.Part
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class StudyContentTest {

    @Test
    fun `tarjetas validas, sin vacias ni repetidas`() {
        val json = """[
            {"front":"¿Qué es la célula?","back":"La unidad básica de la vida."},
            {"front":"  ","back":"sin frente"},
            {"front":"Qué es la CELULA?","back":"repetida sin acento"},
            {"front":"¿Qué produce la mitocondria?","back":""},
            {"front":"¿Qué produce la mitocondria?","back":"ATP"}
        ]"""
        val cards = StudyContent.parseCards(json)
        assertEquals(listOf("¿Qué es la célula?", "¿Qué produce la mitocondria?"), cards.map { it.front })
    }

    @Test
    fun `no repite tarjetas que ya existen y respeta el maximo`() {
        val many = (1..20).joinToString(",", "[", "]") { """{"front":"P$it","back":"R$it"}""" }
        val cards = StudyContent.parseCards(many, existingFronts = listOf("p1"))
        assertEquals(StudyContent.MAX_CARDS, cards.size)
        assertEquals("P2", cards.first().front)
    }

    @Test
    fun `acepta JSON envuelto en bloque de codigo y tolera basura`() {
        assertEquals(1, StudyContent.parseCards("```json\n[{\"front\":\"a\",\"back\":\"b\"}]\n```").size)
        assertTrue(StudyContent.parseCards("no es json").isEmpty())
        assertTrue(StudyContent.parseCards("""{"front":"a","back":"b"}""").isEmpty())
    }

    private fun question(options: String, correct: Int, text: String = "¿Pregunta?") =
        """{"question":"$text","options":$options,"correctIndex":$correct,"explanation":"Porque sí."}"""

    @Test
    fun `descarta preguntas mal formadas`() {
        val json = "[" + listOf(
            question("""["A","B","C","D"]""", 2, "válida"),
            question("""["A","B","C"]""", 0, "tres opciones"),
            question("""["A","B","C","D"]""", 4, "índice fuera"),
            question("""["A","a","C","D"]""", 0, "opciones repetidas"),
            question("""["A","","C","D"]""", 0, "opción vacía"),
            question("""["A","B","C","D"]""", 1, ""),
        ).joinToString(",") + "]"
        val quiz = StudyContent.parseQuiz(json, Random(1))
        assertEquals(listOf("válida"), quiz.map { it.question })
    }

    @Test
    fun `al mezclar opciones la correcta sigue siendo la misma`() {
        val json = "[" + question("""["Correcta","B","C","D"]""", 0) + "]"
        val positions = (1..30).map { seed ->
            val q = StudyContent.parseQuiz(json, Random(seed)).single()
            assertEquals("Correcta", q.options[q.correctIndex])
            assertEquals(setOf("Correcta", "B", "C", "D"), q.options.toSet())
            q.correctIndex
        }
        // Con la mezcla, la correcta no queda siempre en la misma posición.
        assertTrue(positions.toSet().size > 1)
    }

    @Test
    fun `el quiz se limita a 5 preguntas`() {
        val json = (1..8).joinToString(",", "[", "]") { question("""["A$it","B","C","D"]""", 0, "P$it") }
        assertEquals(StudyContent.QUIZ_QUESTIONS, StudyContent.parseQuiz(json, Random(3)).size)
    }

    @Test
    fun `cantidad sugerida de tarjetas segun el largo`() {
        assertEquals(4, StudyContent.suggestedCardCount(100))
        assertEquals(6, StudyContent.suggestedCardCount(1_500))
        assertEquals(10, StudyContent.suggestedCardCount(50_000))
    }

    @Test
    fun `la peticion con esquema pide JSON y sin esquema no cambia`() {
        val gson = Gson()
        val plain = gson.toJson(GeminiRequest(listOf(Content(listOf(Part(text = "hola"))))))
        assertFalse(plain.contains("generationConfig"))

        val structured = gson.toJson(
            GeminiRequest(
                listOf(Content(listOf(Part(text = "hola")))),
                GenerationConfig("application/json", StudyContent.cardsSchema, 0.4)
            )
        )
        assertTrue(structured.contains(""""responseMimeType":"application/json""""))
        assertTrue(structured.contains(""""type":"ARRAY""""))
        assertTrue(structured.contains(""""required":["front","back"]"""))
    }

    @Test
    fun `los prompts incluyen el apunte y la cantidad pedida`() {
        val prompt = StudyContent.cardsPrompt("Célula", "Contenido del apunte", 6)
        assertTrue(prompt.contains("6 flashcards"))
        assertTrue(prompt.endsWith("Contenido del apunte"))
        assertTrue(StudyContent.quizPrompt("Célula", "x", 5).contains("exactamente 4 opciones"))
    }
}
