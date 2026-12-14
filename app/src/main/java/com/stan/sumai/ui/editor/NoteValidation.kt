package com.stan.sumai.ui.editor

import com.stan.sumai.data.NoteEntity

/** Reglas del formulario de apunte. Puras para probarlas sin Android (NoteValidationTest). */
object NoteValidation {

    /** Mínimo razonable para que tenga sentido pedir un resumen a Gemini. */
    const val MIN_CONTENT_LENGTH = 50

    data class Result(val titleError: Boolean, val contentError: Boolean) {
        val isValid: Boolean get() = !titleError && !contentError
    }

    fun validate(title: String, content: String) = Result(
        titleError = title.isBlank(),
        contentError = content.trim().length < MIN_CONTENT_LENGTH,
    )

    /**
     * Nota a guardar. Al editar conserva id, fecha y escaneo; el resumen se
     * conserva si solo cambió el título y se descarta si cambió el contenido,
     * para no mostrar un resumen viejo.
     */
    fun build(original: NoteEntity?, title: String, content: String): NoteEntity {
        val t = title.trim()
        val c = content.trim()
        return original?.copy(
            title = t,
            content = c,
            summary = if (c == original.content) original.summary else null
        ) ?: NoteEntity(title = t, content = c)
    }

    fun isDirty(original: NoteEntity?, title: String, content: String): Boolean =
        if (original == null) title.isNotBlank() || content.isNotBlank()
        else title.trim() != original.title || content.trim() != original.content
}
