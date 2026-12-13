package com.stan.sumai.network

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SummaryPromptTest {

    @Test
    fun `cada longitud pide un formato distinto`() {
        assertTrue(SummaryPrompt.lengthHint(SummaryPrompt.LENGTH_SHORT).contains("2 puntos clave"))
        assertTrue(SummaryPrompt.lengthHint(SummaryPrompt.LENGTH_MEDIUM).contains("3 puntos clave"))
        assertTrue(SummaryPrompt.lengthHint(SummaryPrompt.LENGTH_LONG).contains("párrafo continuo"))
    }

    @Test
    fun `un valor desconocido usa la longitud media`() {
        assertEquals(
            SummaryPrompt.lengthHint(SummaryPrompt.LENGTH_MEDIUM),
            SummaryPrompt.lengthHint(42)
        )
    }

    @Test
    fun `el prompt incluye titulo, instruccion y contenido`() {
        val prompt = SummaryPrompt.build("Mitocondria", "Organelo que produce ATP.", SummaryPrompt.LENGTH_SHORT)

        assertTrue(prompt.startsWith("Eres un asistente académico"))
        assertTrue(prompt.contains(SummaryPrompt.lengthHint(SummaryPrompt.LENGTH_SHORT)))
        assertTrue(prompt.contains("Título: Mitocondria"))
        assertTrue(prompt.endsWith("Contenido:\nOrganelo que produce ATP."))
    }

    @Test
    fun `el contenido del apunte llega intacto`() {
        // Antes el prompt usaba trimIndent sobre el texto ya interpolado:
        // las líneas de la plantilla quedaban con sangría y un contenido con
        // márgenes o tablas podía alterarse.
        val content = "| Fase | ATP |\n  | Glucólisis | 2 |\n    sangría propia"
        val prompt = SummaryPrompt.build("Tabla", content, SummaryPrompt.LENGTH_MEDIUM)

        assertTrue(prompt.endsWith("\n$content"))
        prompt.lines().take(6).forEach { line ->
            assertEquals("Línea con sangría: '$line'", line.trimStart(), line)
        }
    }
}
