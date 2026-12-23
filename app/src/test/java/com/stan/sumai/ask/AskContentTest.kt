package com.stan.sumai.ask

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class AskContentTest {

    private val fragments = listOf(
        Fragment(10, "Célula", "La mitocondria produce ATP.\nEs el   organelo de la energía.", floatArrayOf(1f)),
        Fragment(20, "Historia", "La independencia inició en 1810.", floatArrayOf(1f)),
    )

    private fun json(vararg parts: String) = """{"answered":true,"parts":[${parts.joinToString(",")}]}"""
    private fun part(text: String, vararg citations: Pair<Int, String>) =
        """{"text":"$text","citations":[${citations.joinToString(",") { """{"source":${it.first},"quote":"${it.second}"}""" }}]}"""

    @Test
    fun `la cita muestra el texto literal del apunte aunque Gemini cambie espacios o acentos`() {
        val answer = AskContent.parse(json(part("Produce energía.", 1 to "es el ORGANELO de la energia")), fragments)!!
        assertEquals(Citation(10, "Célula", "Es el   organelo de la energía"), answer.citations.single())
        assertEquals(listOf(0), answer.parts.single().citations)
    }

    @Test
    fun `descarta citas inventadas o de un fragmento que no existe`() {
        val answer = AskContent.parse(
            json(
                part("Con respaldo.", 2 to "inició en 1810"),
                part("Inventada.", 1 to "la mitocondria tiene ADN propio", 9 to "produce ATP", 0 to "produce ATP"),
                part("Fragmento equivocado.", 2 to "produce ATP"),
            ), fragments
        )!!
        assertEquals(1, answer.citations.size)
        assertEquals(listOf(listOf(0), emptyList(), emptyList<Int>()), answer.parts.map { it.citations })
    }

    @Test
    fun `la misma cita repetida lleva el mismo numero`() {
        val answer = AskContent.parse(
            json(part("Uno.", 1 to "produce ATP"), part("Dos.", 1 to "Produce ATP.", 2 to "1810")), fragments
        )!!
        assertEquals(listOf(listOf(0), listOf(0, 1)), answer.parts.map { it.citations })
    }

    @Test
    fun `sin respuesta o sin una sola cita comprobada no hay respuesta`() {
        assertNull(AskContent.parse("""{"answered":false,"parts":[]}""", fragments))
        assertNull(AskContent.parse(json(part("De memoria.")), fragments))
        assertNull(AskContent.parse(json(part("Falsa.", 1 to "no aparece en ningún lado")), fragments))
        assertNull(AskContent.parse("""{"answered":true}""", fragments))
    }

    @Test
    fun `un JSON ilegible es un error y no un no encontrado`() {
        listOf("", "hola", "[1,2]", """{"answered":tr""").forEach {
            assertThrows(it, AskException::class.java) { AskContent.parse(it, fragments) }
        }
    }

    @Test
    fun `el prompt numera los fragmentos y lleva la pregunta`() {
        val prompt = AskContent.prompt("¿Cuándo inició?", fragments)
        assertTrue("[Fragmento 1] Apunte: Célula\nLa mitocondria" in prompt)
        assertTrue("[Fragmento 2] Apunte: Historia" in prompt)
        assertTrue(prompt.endsWith("Pregunta: ¿Cuándo inició?"))
    }

    @Test
    fun `localiza la cita y rechaza las demasiado cortas`() {
        val text = "Uno.\n«Dos, tres»; cuatro."
        assertEquals("Dos, tres»; cuatro", QuoteLocator.find(text, "\"dos tres cuatro\"")!!.of(text))
        assertNull(QuoteLocator.find(text, "uno"))
        assertNull(QuoteLocator.find(text, "..."))
        assertNull(QuoteLocator.find("", "algo largo"))
    }
}
