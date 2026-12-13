package com.stan.sumai.network

/**
 * Arma el prompt que se manda a Gemini. Vive fuera del ViewModel para
 * poder probarlo sin Android (ver SummaryPromptTest).
 */
object SummaryPrompt {

    /** Índices guardados en Ajustes (SettingsFragment.KEY_SUMMARY_LENGTH). */
    const val LENGTH_SHORT  = 0
    const val LENGTH_MEDIUM = 1
    const val LENGTH_LONG   = 2

    fun lengthHint(length: Int): String = when (length) {
        LENGTH_SHORT -> "Resume usando exactamente 2 puntos clave muy breves con viñetas (•). " +
                "Una sola oración corta por punto."
        LENGTH_LONG -> "Resume en un párrafo continuo de 5 a 7 oraciones, sin viñetas, " +
                "manteniendo cohesión y orden lógico de las ideas."
        else -> "Resume usando exactamente 3 puntos clave con viñetas (•). " +
                "Cada punto debe ser una oración completa pero concisa."
    }

    // Se arma por líneas y no con trimIndent/trimMargin: esas funciones se
    // aplican al texto ya interpolado y alterarían el contenido del apunte
    // (por ejemplo, una tabla con líneas que empiezan con "|").
    fun build(title: String, content: String, length: Int): String = listOf(
        "Eres un asistente académico para estudiantes. Resume el siguiente apunte de forma clara y precisa.",
        lengthHint(length),
        "",
        "Título: $title",
        "",
        "Contenido:",
        content
    ).joinToString("\n")
}
