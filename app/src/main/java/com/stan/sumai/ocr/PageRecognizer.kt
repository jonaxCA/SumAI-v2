package com.stan.sumai.ocr

/** Reconoce el texto de una imagen guardada en disco. */
fun interface PageRecognizer {
    suspend fun recognize(imagePath: String): RecognizedText
}

/**
 * Error de OCR. [retryable] indica si vale la pena reintentar más tarde
 * (por ejemplo, sin conexión) o si el usuario tiene que hacer algo
 * (por ejemplo, configurar la API key).
 */
class OcrException(message: String, val retryable: Boolean, cause: Throwable? = null) :
    Exception(message, cause)
