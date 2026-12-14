package com.stan.sumai.network

data class GeminiRequest(
    val contents: List<Content>,
    /** Solo para pedir JSON con esquema (fase de estudio); null en resumen y OCR. */
    val generationConfig: GenerationConfig? = null
)

/**
 * Salida estructurada: con [responseMimeType] = "application/json" y un
 * [responseSchema], Gemini responde JSON que cumple el esquema.
 */
data class GenerationConfig(
    val responseMimeType: String,
    val responseSchema: Map<String, Any>,
    val temperature: Double? = null
)

data class Content(
    val parts: List<Part>
)

/**
 * Una parte del mensaje: texto o una imagen en línea (base64). Gson omite
 * los campos null, así que una parte de texto se serializa igual que antes.
 */
data class Part(
    val text: String? = null,
    val inlineData: InlineData? = null
)

data class InlineData(
    val mimeType: String,
    /** Bytes de la imagen en base64, sin saltos de línea. */
    val data: String
)
