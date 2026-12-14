package com.stan.sumai.ocr

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Base64
import androidx.core.graphics.scale
import com.stan.sumai.network.Content
import com.stan.sumai.network.GeminiApiService
import com.stan.sumai.network.GeminiRequest
import com.stan.sumai.network.InlineData
import com.stan.sumai.network.Part
import java.io.ByteArrayOutputStream
import java.io.IOException

/**
 * Transcribe la página con Gemini multimodal. Es el motor para letra a
 * mano: la imagen sale del teléfono, por eso solo se usa en los modos
 * automático (si ML Kit falla) y "a mano".
 */
class GeminiRecognizer(private val service: GeminiApiService) : PageRecognizer {

    companion object {
        /** Lado mayor de la imagen que se envía; basta para leer y pesa poco. */
        const val MAX_SIDE_PX = 1600
        const val NO_TEXT_MARKER = "[SIN TEXTO]"

        val PROMPT = listOf(
            "Transcribe exactamente el texto de esta imagen de un apunte, sea impreso o a mano.",
            "Respeta el idioma original, los saltos de línea, las viñetas y las fórmulas.",
            "No resumas, no corrijas y no agregues comentarios ni formato Markdown.",
            "Si una palabra es ilegible, escribe [ilegible].",
            "Si la imagen no tiene texto, responde exactamente: $NO_TEXT_MARKER"
        ).joinToString("\n")

        /** Limpia la respuesta: quita el marcador de "sin texto" y espacios sobrantes. */
        fun cleanResponse(raw: String): String {
            val text = raw.trim()
            return if (text == NO_TEXT_MARKER) "" else text
        }
    }

    override suspend fun recognize(imagePath: String): RecognizedText {
        val request = GeminiRequest(
            contents = listOf(
                Content(
                    parts = listOf(
                        Part(text = PROMPT),
                        Part(inlineData = InlineData("image/jpeg", encodeImage(imagePath)))
                    )
                )
            )
        )

        val response = try {
            service.generateContent(request)
        } catch (e: IOException) {
            throw OcrException("Sin conexión con Gemini", retryable = true, cause = e)
        }

        if (!response.isSuccessful) {
            val code = response.code()
            throw when (code) {
                429, in 500..599 ->
                    OcrException("Gemini no está disponible ahora (error $code)", retryable = true)
                400, 403 ->
                    OcrException("Gemini rechazó la petición (error $code). Revisa la API key.", retryable = false)
                else ->
                    OcrException("Error $code de Gemini", retryable = false)
            }
        }

        val text = response.body()
            ?.candidates?.firstOrNull()
            ?.content?.parts?.firstNotNullOfOrNull { it.text }
            ?: throw OcrException("Gemini no devolvió texto", retryable = true)

        return RecognizedText(cleanResponse(text), confidence = null)
    }

    /** Reduce la imagen a [MAX_SIDE_PX] y la codifica en base64 (JPEG 85). */
    private fun encodeImage(path: String): String {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(path, bounds)
        var sample = 1
        while (maxOf(bounds.outWidth, bounds.outHeight) / (sample * 2) >= MAX_SIDE_PX) sample *= 2

        val bitmap = BitmapFactory.decodeFile(path, BitmapFactory.Options().apply { inSampleSize = sample })
            ?: throw OcrException("No se pudo abrir la imagen de la página", retryable = false)
        val scale = MAX_SIDE_PX.toFloat() / maxOf(bitmap.width, bitmap.height)
        val scaled = if (scale < 1f) {
            bitmap.scale((bitmap.width * scale).toInt(), (bitmap.height * scale).toInt())
                .also { bitmap.recycle() }
        } else bitmap

        val bytes = ByteArrayOutputStream().use { out ->
            scaled.compress(Bitmap.CompressFormat.JPEG, 85, out)
            out.toByteArray()
        }
        scaled.recycle()
        return Base64.encodeToString(bytes, Base64.NO_WRAP)
    }
}
