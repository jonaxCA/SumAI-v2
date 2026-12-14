package com.stan.sumai.data

import androidx.lifecycle.LiveData
import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query

@Dao
interface NotePageDao {

    @Insert
    suspend fun insertAll(pages: List<NotePageEntity>)

    @Query("SELECT * FROM note_pages WHERE noteId = :noteId ORDER BY pageIndex")
    suspend fun getPages(noteId: Long): List<NotePageEntity>

    @Query("SELECT * FROM note_pages WHERE noteId = :noteId ORDER BY pageIndex")
    fun observePages(noteId: Long): LiveData<List<NotePageEntity>>

    @Query("UPDATE note_pages SET text = :text, engine = :engine, confidence = :confidence WHERE id = :id")
    suspend fun updateResult(id: Long, text: String, engine: String, confidence: Float?)

    @Query("UPDATE note_pages SET text = NULL, engine = NULL, confidence = NULL WHERE noteId = :noteId")
    suspend fun clearResults(noteId: Long)
}
