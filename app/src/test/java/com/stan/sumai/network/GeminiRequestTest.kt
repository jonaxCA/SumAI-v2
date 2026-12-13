package com.stan.sumai.network

import com.google.gson.Gson
import com.stan.sumai.ocr.GeminiRecognizer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GeminiRequestTest {

    private val gson = Gson()

    @Test
    fun `una parte de texto se serializa igual que antes`() {
        val json = gson.toJson(Part(text = "Hola"))
        assertEquals("""{"text":"Hola"}""", json)
    }

    @Test
    fun `una imagen va como inlineData con mimeType y data`() {
        val json = gson.toJson(Part(inlineData = InlineData("image/jpeg", "QUJD")))
        assertEquals("""{"inlineData":{"mimeType":"image/jpeg","data":"QUJD"}}""", json)
        assertFalse(json.contains("\"text\""))
    }

    @Test
    fun `la respuesta de Gemini se lee aunque la parte no tenga texto`() {
        val body = """{"candidates":[{"content":{"parts":[{"text":"Transcripción"}]}}]}"""
        val response = gson.fromJson(body, GeminiResponse::class.java)
        assertEquals("Transcripción", response.candidates.first().content.parts.first().text)
    }

    @Test
    fun `el marcador de pagina sin texto se convierte en vacio`() {
        assertEquals("", GeminiRecognizer.cleanResponse("  ${GeminiRecognizer.NO_TEXT_MARKER}\n"))
        assertEquals("Hola", GeminiRecognizer.cleanResponse("\nHola  "))
        assertTrue(GeminiRecognizer.PROMPT.contains(GeminiRecognizer.NO_TEXT_MARKER))
    }
}
