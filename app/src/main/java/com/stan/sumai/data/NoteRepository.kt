package com.stan.sumai.data

import androidx.lifecycle.LiveData

class NoteRepository(private val noteDao: NoteDao) {

    val allNotes: LiveData<List<NoteEntity>> = noteDao.getAllNotes()

    suspend fun insert(note: NoteEntity) {
        noteDao.insert(note)
    }

    suspend fun getNoteById(id: Long): NoteEntity? {
        return noteDao.getNoteById(id)
    }

    /** Actualiza una nota existente. Suspend, debe llamarse desde IO dispatcher. */
    suspend fun update(note: NoteEntity) {
        noteDao.update(note)
    }

    suspend fun updateSummary(id: Long, summary: String?) {
        noteDao.updateSummary(id, summary)
    }

    suspend fun delete(note: NoteEntity) {
        noteDao.delete(note)
    }
}
