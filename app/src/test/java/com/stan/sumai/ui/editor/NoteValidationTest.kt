package com.stan.sumai.ui.editor

import com.stan.sumai.data.NoteEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class NoteValidationTest {

    private val longText = "x".repeat(NoteValidation.MIN_CONTENT_LENGTH)
    private val original = NoteEntity(id = 7, title = "Célula", content = longText, createdAt = 1_000L, summary = "• resumen")

    @Test
    fun `titulo vacio y contenido corto son errores`() {
        val result = NoteValidation.validate("  ", "corto")
        assertTrue(result.titleError)
        assertTrue(result.contentError)
        assertFalse(result.isValid)
    }

    @Test
    fun `el minimo se cuenta sin espacios de los extremos`() {
        assertTrue(NoteValidation.validate("T", "  ${"x".repeat(49)}  ").contentError)
        assertTrue(NoteValidation.validate("T", longText).isValid)
    }

    @Test
    fun `una nota nueva tiene id 0 y texto sin espacios sobrantes`() {
        val note = NoteValidation.build(null, "  Título ", " $longText ")
        assertEquals(0L, note.id)
        assertEquals("Título", note.title)
        assertEquals(longText, note.content)
    }

    @Test
    fun `cambiar solo el titulo conserva resumen, id y fecha`() {
        val note = NoteValidation.build(original, "Célula animal", longText)
        assertEquals(7L, note.id)
        assertEquals(1_000L, note.createdAt)
        assertEquals("• resumen", note.summary)
    }

    @Test
    fun `cambiar el contenido descarta el resumen viejo`() {
        assertNull(NoteValidation.build(original, "Célula", longText + " más").summary)
    }

    @Test
    fun `hay cambios sin guardar solo si algo cambio`() {
        assertFalse(NoteValidation.isDirty(original, "Célula ", longText))
        assertTrue(NoteValidation.isDirty(original, "Otra", longText))
        assertFalse(NoteValidation.isDirty(null, "", ""))
        assertTrue(NoteValidation.isDirty(null, "a", ""))
    }
}
