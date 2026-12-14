package com.stan.sumai.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Tarjeta de estudio de un apunte, con su estado de repaso espaciado (SM-2,
 * ver study/Sm2.kt). Se borra con la nota (CASCADE).
 */
@Entity(
    tableName = "flashcards",
    foreignKeys = [
        ForeignKey(entity = NoteEntity::class, parentColumns = ["id"], childColumns = ["noteId"], onDelete = ForeignKey.CASCADE)
    ],
    indices = [Index("noteId"), Index("dueAt")]
)
data class FlashcardEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val noteId: Long,
    /** Pregunta o concepto (lo que se ve primero). */
    val front: String,
    /** Respuesta (lo que se ve al voltear). */
    val back: String,
    /** Factor de facilidad de SM-2; empieza en 2.5 y nunca baja de 1.3. */
    val easeFactor: Double = 2.5,
    /** Días hasta el siguiente repaso (0 = se vuelve a ver hoy). */
    val intervalDays: Int = 0,
    /** Repasos seguidos acertados; vuelve a 0 con "Otra vez". */
    val repetitions: Int = 0,
    /** Cuándo toca repasarla (epoch ms). Una tarjeta nueva toca de inmediato. */
    val dueAt: Long = System.currentTimeMillis(),
    val createdAt: Long = System.currentTimeMillis(),
)

/** Resultado de un quiz de opción múltiple sobre un apunte. */
@Entity(
    tableName = "quiz_results",
    foreignKeys = [
        ForeignKey(entity = NoteEntity::class, parentColumns = ["id"], childColumns = ["noteId"], onDelete = ForeignKey.CASCADE)
    ],
    indices = [Index("noteId")]
)
data class QuizResultEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val noteId: Long,
    val correct: Int,
    val total: Int,
    val takenAt: Long = System.currentTimeMillis(),
)
