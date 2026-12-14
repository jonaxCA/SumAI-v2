package com.stan.sumai.ui.notes

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import java.text.Normalizer

/**
 * Búsqueda y resaltado sin distinguir mayúsculas ni acentos: "celula"
 * encuentra "Célula". Funciones puras para probarlas sin Android (TextMatchTest).
 */
object TextMatch {

    /** Quita acentos y pasa a minúsculas, conservando el largo de cada carácter. */
    fun fold(text: String): String =
        text.map { ch ->
            Normalizer.normalize(ch.toString(), Normalizer.Form.NFD)
                .firstOrNull { Character.getType(it) != Character.NON_SPACING_MARK.toInt() }
                ?.lowercaseChar() ?: ch.lowercaseChar()
        }.joinToString("")

    fun matches(text: String, query: String): Boolean =
        query.isBlank() || fold(text).contains(fold(query.trim()))

    /** Rangos [inicio, fin) de cada coincidencia de [query] en [text]. */
    fun ranges(text: String, query: String): List<IntRange> {
        val q = fold(query.trim())
        if (q.isEmpty()) return emptyList()
        val folded = fold(text)
        val result = mutableListOf<IntRange>()
        var start = folded.indexOf(q)
        while (start >= 0) {
            result += start until start + q.length
            start = folded.indexOf(q, start + q.length)
        }
        return result
    }

    /**
     * Fragmento de [text] alrededor de la primera coincidencia, para que el
     * resultado de búsqueda muestre dónde aparece la palabra.
     */
    fun snippet(text: String, query: String, radius: Int = 60): String {
        val flat = text.replace(Regex("\\s+"), " ").trim()
        val first = ranges(flat, query).firstOrNull() ?: return flat
        if (first.first <= radius) return flat
        val start = flat.lastIndexOf(' ', first.first - radius).let { if (it < 0) 0 else it + 1 }
        return "…" + flat.substring(start)
    }

    fun highlight(text: String, query: String, color: Color): AnnotatedString = buildAnnotatedString {
        append(text)
        ranges(text, query).forEach { r ->
            addStyle(SpanStyle(background = color, fontWeight = FontWeight.SemiBold), r.first, r.last + 1)
        }
    }
}
