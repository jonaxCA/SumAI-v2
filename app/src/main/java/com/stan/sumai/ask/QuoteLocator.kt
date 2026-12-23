package com.stan.sumai.ask

import com.stan.sumai.ui.notes.TextMatch

/**
 * Encuentra una cita dentro de un texto comparando solo letras y dígitos, sin
 * acentos ni mayúsculas: Gemini suele cambiar espacios, saltos de línea o
 * comillas al copiar, pero las palabras tienen que ser las mismas.
 */
object QuoteLocator {

    /** Con menos letras y dígitos que esto, una "cita" no demuestra nada. */
    private const val MIN_LENGTH = 4

    /** Posición de [quote] en [text], o null si no aparece literalmente. */
    fun find(text: String, quote: String): TextSpan? {
        val needle = TextMatch.fold(quote).filter(Char::isLetterOrDigit)
        if (needle.length < MIN_LENGTH) return null
        val folded = TextMatch.fold(text)   // conserva el largo: mismas posiciones que text
        val positions = folded.indices.filter { folded[it].isLetterOrDigit() }
        val haystack = positions.map { folded[it] }.joinToString("")
        val at = haystack.indexOf(needle)
        if (at < 0) return null
        return TextSpan(positions[at], positions[at + needle.length - 1] + 1)
    }
}
