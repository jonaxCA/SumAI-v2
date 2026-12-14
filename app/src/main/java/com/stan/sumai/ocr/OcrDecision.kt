package com.stan.sumai.ocr

/** Cómo eligió el usuario leer un escaneo. */
enum class OcrMode {
    /** ML Kit primero; Gemini solo si el resultado parece malo. */
    AUTO,
    /** Texto impreso: solo ML Kit, nada sale del teléfono. */
    PRINTED,
    /** Letra a mano: directo a Gemini. */
    HANDWRITTEN
}

/** Texto de una página y, si el motor la da, su confianza media (0–1). */
data class RecognizedText(val text: String, val confidence: Float?)

/**
 * Reglas para el modo [OcrMode.AUTO]. Son funciones puras para poder
 * probarlas sin Android (OcrDecisionTest).
 *
 * Los umbrales son un punto de partida: con letra a mano ML Kit suele
 * devolver poco texto o confianza baja, pero conviene ajustarlos con
 * apuntes reales.
 */
object OcrDecision {

    /** Debajo de esta confianza media se pide a Gemini. */
    const val MIN_CONFIDENCE = 0.6f

    /** Con menos caracteres útiles se asume que ML Kit no leyó la página. */
    const val MIN_CHARS = 15

    fun needsGemini(mlKit: RecognizedText): Boolean {
        val usefulChars = mlKit.text.count { it.isLetterOrDigit() }
        if (usefulChars < MIN_CHARS) return true
        val confidence = mlKit.confidence ?: return false
        return confidence < MIN_CONFIDENCE
    }

    /**
     * Confianza media ponderada por el largo de cada línea, para que una
     * línea de dos letras no pese lo mismo que un párrafo.
     */
    fun weightedConfidence(lines: List<Pair<String, Float>>): Float? {
        val totalChars = lines.sumOf { it.first.length }
        if (totalChars == 0) return null
        return lines.sumOf { (text, confidence) -> text.length * confidence.toDouble() }
            .div(totalChars)
            .toFloat()
    }
}

/** Une el texto de las páginas en el contenido de la nota. */
object OcrText {

    const val EMPTY_PAGE = "(sin texto reconocido)"

    fun compose(pageTexts: List<String?>): String {
        val cleaned = pageTexts.map { it?.trim().orEmpty().ifEmpty { EMPTY_PAGE } }
        if (cleaned.size == 1) return cleaned.first()
        return cleaned.mapIndexed { index, text -> "— Página ${index + 1} —\n$text" }
            .joinToString("\n\n")
    }
}
