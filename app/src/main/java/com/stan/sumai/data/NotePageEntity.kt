package com.stan.sumai.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Una página escaneada de un apunte. La imagen vive en el almacenamiento
 * privado de la app ([ScanStorage]); aquí se guarda su ruta y el texto
 * reconocido. Al borrar la nota, Room borra sus páginas (CASCADE) y
 * NoteRepository borra los archivos.
 */
@Entity(
    tableName = "note_pages",
    foreignKeys = [
        ForeignKey(
            entity = NoteEntity::class,
            parentColumns = ["id"],
            childColumns = ["noteId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("noteId")]
)
data class NotePageEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val noteId: Long,
    /** Orden de la página dentro del escaneo, desde 0. */
    val pageIndex: Int,
    val imagePath: String,
    /** Texto reconocido; null mientras la página no se ha procesado. */
    val text: String? = null,
    /** Motor que produjo [text]: [OcrEngine.ML_KIT] o [OcrEngine.GEMINI]. */
    val engine: String? = null,
    /** Confianza media de ML Kit (0–1); null si no aplica. */
    val confidence: Float? = null
)

object OcrEngine {
    const val ML_KIT = "MLKIT"
    const val GEMINI = "GEMINI"
}
