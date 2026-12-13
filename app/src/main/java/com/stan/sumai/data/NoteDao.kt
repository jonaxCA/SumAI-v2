package com.stan.sumai.data

import androidx.lifecycle.LiveData
import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update

/**
 * NoteDao — interfaz de acceso a la tabla "notes".
 * Versión con soporte para edición de apuntes existentes.
 */
@Dao
interface NoteDao {

    @Query("SELECT * FROM notes ORDER BY createdAt DESC")
    fun getAllNotes(): LiveData<List<NoteEntity>>

    @Query("SELECT * FROM notes WHERE id = :id LIMIT 1")
    suspend fun getNoteById(id: Long): NoteEntity?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(note: NoteEntity)

    /**
     * Actualiza una nota existente. Room identifica la fila por su @PrimaryKey,
     * así que el id debe corresponder a una nota ya en la tabla.
     */
    @Update
    suspend fun update(note: NoteEntity)

    /** Guarda solo el resumen, sin pisar título o contenido editados en paralelo. */
    @Query("UPDATE notes SET summary = :summary WHERE id = :id")
    suspend fun updateSummary(id: Long, summary: String?)

    @Delete
    suspend fun delete(note: NoteEntity)

    @Query("DELETE FROM notes")
    suspend fun deleteAll()
}
