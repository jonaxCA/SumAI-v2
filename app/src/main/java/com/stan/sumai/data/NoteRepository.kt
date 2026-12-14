package com.stan.sumai.data

import androidx.lifecycle.LiveData

class NoteRepository(
    private val noteDao: NoteDao,
    private val pageDao: NotePageDao,
    private val scanStorage: ScanStorage
) {

    val allNotes: LiveData<List<NoteEntity>> = noteDao.getAllNotes()

    suspend fun insert(note: NoteEntity): Long {
        return noteDao.insert(note)
    }

    suspend fun getNoteById(id: Long): NoteEntity? {
        return noteDao.getNoteById(id)
    }

    fun observeNote(id: Long): LiveData<NoteEntity?> = noteDao.observeNote(id)

    fun observePages(noteId: Long): LiveData<List<NotePageEntity>> = pageDao.observePages(noteId)

    /** Actualiza una nota existente. Suspend, debe llamarse desde IO dispatcher. */
    suspend fun update(note: NoteEntity) {
        noteDao.update(note)
    }

    suspend fun updateSummary(id: Long, summary: String?) {
        noteDao.updateSummary(id, summary)
    }

    /**
     * Crea la nota de un escaneo con sus páginas, en estado PENDING. Las
     * imágenes ya deben estar copiadas: [copyImages] recibe el id de la nota
     * nueva y devuelve las rutas de cada página en orden.
     */
    suspend fun createScannedNote(title: String, copyImages: (Long) -> List<String>): Long {
        val noteId = noteDao.insert(
            NoteEntity(title = title, content = "", ocrStatus = OcrStatus.PENDING)
        )
        val paths = try {
            copyImages(noteId)
        } catch (e: Exception) {
            noteDao.delete(NoteEntity(id = noteId, title = title, content = ""))
            scanStorage.deleteNote(noteId)
            throw e
        }
        pageDao.insertAll(paths.mapIndexed { index, path ->
            NotePageEntity(noteId = noteId, pageIndex = index, imagePath = path)
        })
        return noteId
    }

    /** Deja la nota lista para volver a leer todas sus páginas. */
    suspend fun resetOcr(noteId: Long) {
        pageDao.clearResults(noteId)
        noteDao.updateOcrStatus(noteId, OcrStatus.PENDING, null)
    }

    /** Borra la nota, sus páginas (CASCADE en Room) y las imágenes en disco. */
    suspend fun delete(note: NoteEntity) {
        noteDao.delete(note)
        scanStorage.deleteNote(note.id)
    }
}
