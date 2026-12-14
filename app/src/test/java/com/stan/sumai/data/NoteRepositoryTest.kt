package com.stan.sumai.data

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

/** Notas escaneadas: páginas, imágenes en disco y su limpieza al borrar. */
@RunWith(AndroidJUnit4::class)
class NoteRepositoryTest {

    private lateinit var db: AppDatabase
    private lateinit var scanDir: File
    private lateinit var storage: ScanStorage
    private lateinit var repository: NoteRepository

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        scanDir = File(context.cacheDir, "scans-test").apply { deleteRecursively() }
        storage = ScanStorage(scanDir)
        repository = NoteRepository(db.noteDao(), db.notePageDao(), storage)
    }

    @After
    fun tearDown() {
        db.close()
        scanDir.deleteRecursively()
    }

    /** Simula la copia de imágenes: escribe archivos falsos en la carpeta de la nota. */
    private fun fakeCopy(pages: Int): (Long) -> List<String> = { noteId ->
        val dir = storage.noteDir(noteId).apply { mkdirs() }
        (1..pages).map { File(dir, "page_$it.jpg").apply { writeText("jpg") }.absolutePath }
    }

    @Test
    fun `crear un escaneo guarda la nota pendiente y sus paginas en orden`() = runBlocking {
        val id = repository.createScannedNote("Escaneo 1", fakeCopy(3))

        val note = db.noteDao().getNoteById(id)!!
        assertEquals(OcrStatus.PENDING, note.ocrStatus)
        assertTrue(note.isProcessingOcr)

        val pages = db.notePageDao().getPages(id)
        assertEquals(listOf(0, 1, 2), pages.map { it.pageIndex })
        assertTrue(pages.all { File(it.imagePath).exists() && it.text == null })
    }

    @Test
    fun `borrar la nota borra sus paginas y sus imagenes`() = runBlocking {
        val id = repository.createScannedNote("Escaneo 1", fakeCopy(2))
        val note = db.noteDao().getNoteById(id)!!

        repository.delete(note)

        assertNull(db.noteDao().getNoteById(id))
        assertTrue(db.notePageDao().getPages(id).isEmpty())   // CASCADE en Room
        assertFalse(storage.noteDir(id).exists())
    }

    @Test
    fun `si falla la copia no queda una nota a medias`() = runBlocking {
        try {
            repository.createScannedNote("Escaneo roto") { noteId ->
                fakeCopy(1)(noteId)
                error("disco lleno")
            }
            fail("Esperaba la excepción de la copia")
        } catch (e: IllegalStateException) {
            assertEquals("disco lleno", e.message)
        }
        assertNull(db.noteDao().getNoteById(1))
        assertFalse(storage.noteDir(1).exists())
    }

    @Test
    fun `volver a leer limpia el texto de las paginas`() = runBlocking {
        val id = repository.createScannedNote("Escaneo 1", fakeCopy(1))
        val page = db.notePageDao().getPages(id).single()
        db.notePageDao().updateResult(page.id, "texto", OcrEngine.ML_KIT, 0.9f)
        db.noteDao().finishOcr(id, "texto", OcrStatus.DONE, "aviso")

        repository.resetOcr(id)

        val reset = db.notePageDao().getPages(id).single()
        assertNull(reset.text)
        assertNull(reset.engine)
        val note = db.noteDao().getNoteById(id)!!
        assertEquals(OcrStatus.PENDING, note.ocrStatus)
        assertNull(note.ocrError)
    }
}
