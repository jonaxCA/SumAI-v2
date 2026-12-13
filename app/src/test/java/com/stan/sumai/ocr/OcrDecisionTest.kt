package com.stan.sumai.ocr

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class OcrDecisionTest {

    private val clearText = "La mitocondria produce ATP mediante la respiración celular."

    @Test
    fun `texto claro con buena confianza se queda en el telefono`() {
        assertFalse(OcrDecision.needsGemini(RecognizedText(clearText, 0.92f)))
    }

    @Test
    fun `confianza baja pide Gemini`() {
        assertTrue(OcrDecision.needsGemini(RecognizedText(clearText, 0.41f)))
    }

    @Test
    fun `casi sin texto pide Gemini aunque la confianza sea alta`() {
        assertTrue(OcrDecision.needsGemini(RecognizedText("a- .. ~", 0.95f)))
        assertTrue(OcrDecision.needsGemini(RecognizedText("", null)))
    }

    @Test
    fun `sin dato de confianza decide solo por la cantidad de texto`() {
        assertFalse(OcrDecision.needsGemini(RecognizedText(clearText, null)))
    }

    @Test
    fun `la confianza se pondera por el largo de cada linea`() {
        val lines = listOf("Una línea larga y clara de texto" to 0.9f, "x" to 0.1f)
        val weighted = OcrDecision.weightedConfidence(lines)!!
        assertTrue("Esperaba cerca de 0.9, fue $weighted", weighted > 0.85f)
        assertNull(OcrDecision.weightedConfidence(emptyList()))
    }

    @Test
    fun `una sola pagina se guarda sin encabezado`() {
        assertEquals("Texto", OcrText.compose(listOf("  Texto \n")))
    }

    @Test
    fun `varias paginas llevan encabezado y las vacias se marcan`() {
        val content = OcrText.compose(listOf("Uno", null, "Tres"))
        assertEquals(
            "— Página 1 —\nUno\n\n— Página 2 —\n${OcrText.EMPTY_PAGE}\n\n— Página 3 —\nTres",
            content
        )
    }
}
