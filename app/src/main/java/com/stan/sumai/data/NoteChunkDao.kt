package com.stan.sumai.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction

/** Índice semántico de los apuntes. */
@Dao
interface NoteChunkDao {

    @Query("SELECT DISTINCT noteId, sourceHash FROM note_chunks")
    suspend fun indexedNotes(): List<IndexedNote>

    @Query("SELECT * FROM note_chunks ORDER BY noteId, start")
    suspend fun allChunks(): List<NoteChunkEntity>

    @Insert
    suspend fun insertAll(chunks: List<NoteChunkEntity>)

    @Query("DELETE FROM note_chunks WHERE noteId = :noteId")
    suspend fun deleteForNote(noteId: Long)

    @Query("SELECT EXISTS(SELECT 1 FROM notes WHERE id = :noteId)")
    suspend fun noteExists(noteId: Long): Boolean

    /**
     * Cambia los fragmentos de una nota en una sola transacción. Si la nota
     * se borró mientras se calculaban los vectores, no guarda nada.
     */
    @Transaction
    suspend fun replaceForNote(noteId: Long, chunks: List<NoteChunkEntity>) {
        deleteForNote(noteId)
        if (noteExists(noteId)) insertAll(chunks)
    }
}
