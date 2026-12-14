package com.stan.sumai.ocr

import android.content.Context
import android.net.Uri
import com.google.android.gms.tasks.Task
import com.google.mlkit.common.MlKitException
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlinx.coroutines.suspendCancellableCoroutine
import java.io.File
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/**
 * OCR en el teléfono con ML Kit, variante de Google Play services: el
 * modelo latino lo descarga Play services (al instalar la app, por el
 * meta-data del manifiesto). Si todavía no está, ML Kit responde
 * UNAVAILABLE y se reporta como error reintentable: WorkManager vuelve a
 * intentarlo cuando el modelo ya esté.
 */
class MlKitRecognizer(private val context: Context) : PageRecognizer {

    private val client by lazy { TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS) }

    override suspend fun recognize(imagePath: String): RecognizedText {
        val image = InputImage.fromFilePath(context, Uri.fromFile(File(imagePath)))
        val result = try {
            client.process(image).await()
        } catch (e: MlKitException) {
            if (e.errorCode == MlKitException.UNAVAILABLE) {
                throw OcrException(
                    "El modelo de OCR todavía se está descargando en el teléfono",
                    retryable = true,
                    cause = e
                )
            }
            throw e
        }
        val lines = result.textBlocks.flatMap { it.lines }.map { it.text to it.confidence }
        return RecognizedText(
            text = result.text,
            confidence = OcrDecision.weightedConfidence(lines)
        )
    }

    fun close() = client.close()
}

/** Espera una Task de Play services sin bloquear el hilo. */
private suspend fun <T> Task<T>.await(): T = suspendCancellableCoroutine { cont ->
    addOnSuccessListener { cont.resume(it) }
    addOnFailureListener { cont.resumeWithException(it) }
    addOnCanceledListener { cont.cancel() }
}
