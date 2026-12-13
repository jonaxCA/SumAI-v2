package com.stan.sumai.ocr

import com.stan.sumai.data.NoteDao
import com.stan.sumai.data.NotePageDao
import com.stan.sumai.data.OcrEngine
import com.stan.sumai.data.OcrStatus

/**
 * Lee todas las páginas de una nota escaneada y guarda el resultado.
 * No depende de WorkManager ni de Android: OcrWorker solo lo invoca, y
 * las pruebas lo usan con reconocedores falsos (OcrProcessorTest).
 *
 * Las páginas que ya tienen texto se saltan, así un reintento después de
 * un error de red no repite lo que ya se leyó.
 *
 * @param gemini null si no hay API key configurada.
 */
class OcrProcessor(
    private val noteDao: NoteDao,
    private val pageDao: NotePageDao,
    private val mlKit: PageRecognizer,
    private val gemini: PageRecognizer?
) {

    companion object {
        const val WARNING_GEMINI_FALLBACK =
            "Algunas páginas se leyeron solo en el teléfono porque Gemini no estuvo " +
                "disponible. Si eran a mano, revisa el texto o vuelve a procesarlas."
        const val ERROR_NO_API_KEY =
            "El modo «a mano» usa Gemini y falta la API key (GEMINI_API_KEY en local.properties)."
    }

    /** Procesa la nota. Lanza [OcrException] si no se puede terminar. */
    suspend fun process(noteId: Long, mode: OcrMode) {
        if (mode == OcrMode.HANDWRITTEN && gemini == null) {
            throw OcrException(ERROR_NO_API_KEY, retryable = false)
        }

        noteDao.updateOcrStatus(noteId, OcrStatus.PROCESSING, null)
        var usedFallback = false

        for (page in pageDao.getPages(noteId)) {
            if (page.text != null) continue

            val (result, engine, fallback) = recognizePage(page.imagePath, mode)
            usedFallback = usedFallback || fallback
            pageDao.updateResult(page.id, result.text, engine, result.confidence)
        }

        val pages = pageDao.getPages(noteId)
        noteDao.finishOcr(
            id = noteId,
            content = OcrText.compose(pages.map { it.text }),
            status = OcrStatus.DONE,
            error = if (usedFallback) WARNING_GEMINI_FALLBACK else null
        )
    }

    private data class PageResult(val text: RecognizedText, val engine: String, val usedFallback: Boolean)

    private suspend fun recognizePage(path: String, mode: OcrMode): PageResult = when (mode) {
        OcrMode.PRINTED -> PageResult(mlKit.recognize(path), OcrEngine.ML_KIT, false)

        OcrMode.HANDWRITTEN -> PageResult(gemini!!.recognize(path), OcrEngine.GEMINI, false)

        OcrMode.AUTO -> {
            val local = mlKit.recognize(path)
            when {
                !OcrDecision.needsGemini(local) ->
                    PageResult(local, OcrEngine.ML_KIT, false)
                gemini == null ->
                    PageResult(local, OcrEngine.ML_KIT, true)
                else -> try {
                    PageResult(gemini.recognize(path), OcrEngine.GEMINI, false)
                } catch (e: OcrException) {
                    // En automático no se detiene el lote: queda lo que leyó ML Kit.
                    PageResult(local, OcrEngine.ML_KIT, true)
                }
            }
        }
    }
}
