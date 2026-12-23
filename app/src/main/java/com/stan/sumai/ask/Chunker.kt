package com.stan.sumai.ask

/** Parte de un texto: [start] incluido, [end] excluido. */
data class TextSpan(val start: Int, val end: Int) {
    val length: Int get() = end - start
    fun of(text: String): String = text.substring(start, end)
}

/**
 * Divide un apunte en fragmentos para la búsqueda semántica. Junta líneas y
 * párrafos seguidos hasta llegar a [TARGET] caracteres y corta los párrafos
 * muy largos al final de una oración. Devuelve posiciones, no copias, para
 * poder señalar después dónde está cada cita.
 */
object Chunker {

    const val TARGET = 700
    const val MAX = 1100
    /** Un último fragmento más corto que esto se une al anterior si cabe. */
    private const val MIN_TAIL = 150

    fun split(content: String): List<TextSpan> {
        val chunks = mutableListOf<TextSpan>()
        for (unit in units(content)) {
            val last = chunks.lastOrNull()
            if (last != null && unit.end - last.start <= TARGET) {
                chunks[chunks.lastIndex] = TextSpan(last.start, unit.end)
            } else {
                chunks += unit
            }
        }
        if (chunks.size >= 2) {
            val tail = chunks.last()
            val previous = chunks[chunks.lastIndex - 1]
            if (tail.length < MIN_TAIL && tail.end - previous.start <= MAX) {
                chunks.removeAt(chunks.lastIndex)
                chunks[chunks.lastIndex] = TextSpan(previous.start, tail.end)
            }
        }
        return chunks
    }

    /** Líneas no vacías; las que pasan de [MAX] se dividen por oraciones. */
    private fun units(content: String): List<TextSpan> {
        val units = mutableListOf<TextSpan>()
        var lineStart = 0
        while (lineStart <= content.length) {
            val lineEnd = content.indexOf('\n', lineStart).let { if (it < 0) content.length else it }
            var start = lineStart
            while (lineEnd - start > MAX) {
                val cut = cutPoint(content, start)
                trimmed(content, start, cut)?.let(units::add)
                start = cut
            }
            trimmed(content, start, lineEnd)?.let(units::add)
            lineStart = lineEnd + 1
        }
        return units
    }

    /** Mejor corte antes de start + MAX: fin de oración, si no un espacio, si no a la fuerza. */
    private fun cutPoint(text: String, start: Int): Int {
        val limit = start + MAX
        val floor = start + MAX / 2
        for (i in limit - 1 downTo floor) {
            if (text[i] in ".!?;" && text.getOrNull(i + 1)?.isWhitespace() == true) return i + 1
        }
        for (i in limit - 1 downTo floor) if (text[i].isWhitespace()) return i
        // No partir en dos un carácter de dos unidades (emoji, símbolos).
        return if (text[limit - 1].isHighSurrogate()) limit - 1 else limit
    }

    private fun trimmed(text: String, from: Int, to: Int): TextSpan? {
        var start = from
        var end = to
        while (start < end && text[start].isWhitespace()) start++
        while (end > start && text[end - 1].isWhitespace()) end--
        return if (start < end) TextSpan(start, end) else null
    }
}
