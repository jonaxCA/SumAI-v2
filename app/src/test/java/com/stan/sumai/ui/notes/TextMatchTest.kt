package com.stan.sumai.ui.notes

import androidx.compose.ui.graphics.Color
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TextMatchTest {

    @Test
    fun `busca sin distinguir acentos ni mayusculas`() {
        assertTrue(TextMatch.matches("La Célula eucariota", "celula"))
        assertTrue(TextMatch.matches("la celula", "CÉLULA"))
        assertFalse(TextMatch.matches("Mitocondria", "célula"))
    }

    @Test
    fun `una consulta vacia coincide con todo`() {
        assertTrue(TextMatch.matches("cualquier cosa", "   "))
        assertTrue(TextMatch.ranges("texto", "").isEmpty())
    }

    @Test
    fun `fold conserva el largo para que los rangos apunten al texto original`() {
        val text = "Fotosíntesis y Ñandú"
        assertEquals(text.length, TextMatch.fold(text).length)
        assertEquals(listOf(15..19), TextMatch.ranges(text, "nandu"))
    }

    @Test
    fun `encuentra todas las coincidencias`() {
        assertEquals(listOf(3..8, 18..23), TextMatch.ranges("La célula y otras células", "celula"))
    }

    @Test
    fun `el fragmento empieza cerca de la coincidencia`() {
        val text = "Introducción larga sobre otros temas que no importan para la búsqueda. " +
            "Aquí aparece la mitocondria y su función."
        val snippet = TextMatch.snippet(text, "mitocondria", radius = 20)
        assertTrue(snippet.startsWith("…"))
        assertTrue(snippet.contains("mitocondria"))
        assertFalse(snippet.contains("Introducción"))
    }

    @Test
    fun `sin coincidencia el fragmento es el texto completo en una linea`() {
        assertEquals("uno dos tres", TextMatch.snippet("uno\n dos   tres", "zzz"))
    }

    @Test
    fun `el resaltado marca cada coincidencia`() {
        val annotated = TextMatch.highlight("Célula y célula", "celula", Color.Yellow)
        assertEquals("Célula y célula", annotated.text)
        assertEquals(listOf(0 to 6, 9 to 15), annotated.spanStyles.map { it.start to it.end })
    }
}
