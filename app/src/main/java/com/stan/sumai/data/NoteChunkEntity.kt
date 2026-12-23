package com.stan.sumai.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Fragmento indexado de un apunte: su posición en el contenido y su vector
 * (embedding). No repite el texto: se toma de la nota con [start] y [end].
 *
 * [sourceHash] identifica el título, el contenido y el modelo con que se
 * calculó. Si la nota cambia, deja de coincidir y la nota se vuelve a indexar.
 */
@Entity(
    tableName = "note_chunks",
    foreignKeys = [ForeignKey(
        entity = NoteEntity::class,
        parentColumns = ["id"],
        childColumns = ["noteId"],
        onDelete = ForeignKey.CASCADE
    )],
    indices = [Index("noteId")]
)
class NoteChunkEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val noteId: Long,
    val start: Int,
    /** Fin exclusivo, como en String.substring. */
    val end: Int,
    /** Vector normalizado en float32 little-endian (ver Vectors). */
    val embedding: ByteArray,
    val sourceHash: String,
)

/** Con qué versión del texto se indexó una nota. */
data class IndexedNote(val noteId: Long, val sourceHash: String)
