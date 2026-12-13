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
    val summary: String? = null
)
