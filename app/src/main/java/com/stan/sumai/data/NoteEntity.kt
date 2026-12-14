package com.stan.sumai.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "notes")
data class NoteEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val title: String,
    val content: String,
    val createdAt: Long = System.currentTimeMillis(),
    /** Último resumen generado con Gemini; null si no hay o si el contenido cambió. */
    val summary: String? = null,
    /** Estado del reconocimiento de texto ([OcrStatus]); null en notas escritas a mano. */
    val ocrStatus: String? = null,
    /** Motivo del último error de OCR, para mostrarlo en el detalle. */
    val ocrError: String? = null
) {
    val isProcessingOcr: Boolean
        get() = ocrStatus == OcrStatus.PENDING || ocrStatus == OcrStatus.PROCESSING
}

/** Valores de [NoteEntity.ocrStatus]. Se guardan como texto para leerlos fácil en la base. */
object OcrStatus {
    const val PENDING    = "PENDING"
    const val PROCESSING = "PROCESSING"
    const val DONE       = "DONE"
    const val ERROR      = "ERROR"
}
