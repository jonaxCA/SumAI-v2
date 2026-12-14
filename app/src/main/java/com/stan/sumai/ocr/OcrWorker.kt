package com.stan.sumai.ocr

import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.stan.sumai.data.AppDatabase
import com.stan.sumai.data.OcrStatus
import com.stan.sumai.network.RetrofitClient
import java.util.concurrent.TimeUnit

/**
 * Procesa en segundo plano el OCR de una nota escaneada. Sigue aunque el
 * usuario cierre la app; WorkManager lo reintenta con espera creciente si
 * falla por red, hasta [MAX_ATTEMPTS] veces.
 */
class OcrWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {

    companion object {
        private const val KEY_NOTE_ID = "noteId"
        private const val KEY_MODE    = "mode"
        const val MAX_ATTEMPTS = 3

        fun uniqueName(noteId: Long) = "ocr-$noteId"

        /** Encola el OCR de una nota. Si ya había uno para esa nota, lo reemplaza. */
        fun enqueue(context: Context, noteId: Long, mode: OcrMode) {
            val request = OneTimeWorkRequestBuilder<OcrWorker>()
                .setInputData(workDataOf(KEY_NOTE_ID to noteId, KEY_MODE to mode.name))
                .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 30, TimeUnit.SECONDS)
                .build()
            WorkManager.getInstance(context)
                .enqueueUniqueWork(uniqueName(noteId), ExistingWorkPolicy.REPLACE, request)
        }

        fun cancel(context: Context, noteId: Long) {
            WorkManager.getInstance(context).cancelUniqueWork(uniqueName(noteId))
        }
    }

    override suspend fun doWork(): Result {
        val noteId = inputData.getLong(KEY_NOTE_ID, -1L)
        val mode = runCatching { OcrMode.valueOf(inputData.getString(KEY_MODE).orEmpty()) }
            .getOrDefault(OcrMode.AUTO)
        if (noteId <= 0) return Result.failure()

        val db = AppDatabase.getInstance(applicationContext)
        val noteDao = db.noteDao()
        // La nota pudo borrarse mientras esperaba en la cola.
        if (noteDao.getNoteById(noteId) == null) return Result.success()

        val mlKit = MlKitRecognizer(applicationContext)
        val gemini = if (RetrofitClient.hasApiKey) GeminiRecognizer(RetrofitClient.service) else null
        val processor = OcrProcessor(noteDao, db.notePageDao(), mlKit, gemini)

        return try {
            processor.process(noteId, mode)
            Result.success()
        } catch (e: OcrException) {
            if (e.retryable && runAttemptCount + 1 < MAX_ATTEMPTS) {
                noteDao.updateOcrStatus(noteId, OcrStatus.PENDING, "${e.message}. Se reintentará.")
                Result.retry()
            } else {
                noteDao.updateOcrStatus(noteId, OcrStatus.ERROR, e.message)
                Result.failure()
            }
        } catch (e: Exception) {
            noteDao.updateOcrStatus(noteId, OcrStatus.ERROR, "No se pudo leer el escaneo: ${e.message}")
            Result.failure()
        } finally {
            mlKit.close()
        }
    }
}
