package com.stan.sumai.data

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Simula a un usuario que tiene la versión 1 de la base (sin columna
 * `summary`) y actualiza la app. Room valida el esquema contra
 * app/schemas/.../2.json al abrir: si la migración no deja la tabla
 * idéntica, la prueba falla con IllegalStateException.
 */
@RunWith(AndroidJUnit4::class)
class MigrationTest {

    private val dbName = "migration-test.db"
    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        context.deleteDatabase(dbName)
    }

    @After
    fun tearDown() {
        context.deleteDatabase(dbName)
    }

    private fun createVersion1Database() {
        // Sentencia tomada de app/schemas/com.stan.sumai.data.AppDatabase/1.json
        val file = context.getDatabasePath(dbName).apply { parentFile?.mkdirs() }
        SQLiteDatabase.openOrCreateDatabase(file, null).use { db ->
            db.execSQL(
                "CREATE TABLE IF NOT EXISTS `notes` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                    "`title` TEXT NOT NULL, `content` TEXT NOT NULL, `createdAt` INTEGER NOT NULL)"
            )
            db.execSQL(
                "INSERT INTO notes (id, title, content, createdAt) " +
                    "VALUES (7, 'Fotosíntesis', 'La luz se convierte en energía química.', 1234)"
            )
            db.version = 1
        }
    }

    private fun createVersion2Database() {
        // Sentencia tomada de app/schemas/com.stan.sumai.data.AppDatabase/2.json
        val file = context.getDatabasePath(dbName).apply { parentFile?.mkdirs() }
        SQLiteDatabase.openOrCreateDatabase(file, null).use { db ->
            db.execSQL(
                "CREATE TABLE IF NOT EXISTS `notes` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                    "`title` TEXT NOT NULL, `content` TEXT NOT NULL, `createdAt` INTEGER NOT NULL, `summary` TEXT)"
            )
            db.execSQL(
                "INSERT INTO notes (id, title, content, createdAt, summary) " +
                    "VALUES (3, 'Ósmosis', 'El agua pasa por una membrana semipermeable.', 99, '• Agua y membrana')"
            )
            db.version = 2
        }
    }

    private fun createVersion3Database() {
        // Sentencias tomadas de app/schemas/com.stan.sumai.data.AppDatabase/3.json
        val file = context.getDatabasePath(dbName).apply { parentFile?.mkdirs() }
        SQLiteDatabase.openOrCreateDatabase(file, null).use { db ->
            db.execSQL(
                "CREATE TABLE IF NOT EXISTS `notes` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                    "`title` TEXT NOT NULL, `content` TEXT NOT NULL, `createdAt` INTEGER NOT NULL, " +
                    "`summary` TEXT, `ocrStatus` TEXT, `ocrError` TEXT)"
            )
            db.execSQL(
                "CREATE TABLE IF NOT EXISTS `note_pages` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                    "`noteId` INTEGER NOT NULL, `pageIndex` INTEGER NOT NULL, `imagePath` TEXT NOT NULL, " +
                    "`text` TEXT, `engine` TEXT, `confidence` REAL, FOREIGN KEY(`noteId`) REFERENCES `notes`(`id`) " +
                    "ON UPDATE NO ACTION ON DELETE CASCADE )"
            )
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_note_pages_noteId` ON `note_pages` (`noteId`)")
            db.execSQL(
                "INSERT INTO notes (id, title, content, createdAt, summary, ocrStatus) " +
                    "VALUES (5, 'Mitosis', 'División celular en cuatro fases.', 50, '• Fases', 'DONE')"
            )
            db.execSQL("INSERT INTO note_pages (noteId, pageIndex, imagePath, text) VALUES (5, 0, '/p.jpg', 'texto')")
            db.version = 3
        }
    }

    private fun createVersion4Database() {
        // La versión 3 más las tablas de app/schemas/com.stan.sumai.data.AppDatabase/4.json
        createVersion3Database()
        SQLiteDatabase.openOrCreateDatabase(context.getDatabasePath(dbName), null).use { db ->
            db.execSQL(
                "CREATE TABLE IF NOT EXISTS `flashcards` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                    "`noteId` INTEGER NOT NULL, `front` TEXT NOT NULL, `back` TEXT NOT NULL, `easeFactor` REAL NOT NULL, " +
                    "`intervalDays` INTEGER NOT NULL, `repetitions` INTEGER NOT NULL, `dueAt` INTEGER NOT NULL, " +
                    "`createdAt` INTEGER NOT NULL, FOREIGN KEY(`noteId`) REFERENCES `notes`(`id`) " +
                    "ON UPDATE NO ACTION ON DELETE CASCADE )"
            )
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_flashcards_noteId` ON `flashcards` (`noteId`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_flashcards_dueAt` ON `flashcards` (`dueAt`)")
            db.execSQL(
                "CREATE TABLE IF NOT EXISTS `quiz_results` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                    "`noteId` INTEGER NOT NULL, `correct` INTEGER NOT NULL, `total` INTEGER NOT NULL, " +
                    "`takenAt` INTEGER NOT NULL, FOREIGN KEY(`noteId`) REFERENCES `notes`(`id`) " +
                    "ON UPDATE NO ACTION ON DELETE CASCADE )"
            )
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_quiz_results_noteId` ON `quiz_results` (`noteId`)")
            db.execSQL(
                "INSERT INTO flashcards (noteId, front, back, easeFactor, intervalDays, repetitions, dueAt, createdAt) " +
                    "VALUES (5, '¿Fases?', 'Cuatro', 2.36, 6, 2, 777, 50)"
            )
            db.version = 4
        }
    }

    @Test
    fun `migrar de 4 a 5 conserva las tarjetas y crea el indice de preguntas`() = runBlocking {
        createVersion4Database()

        val db = openCurrentVersion()
        try {
            val card = db.studyDao().cardsForNote(5).single()
            assertEquals(6, card.intervalDays)
            assertEquals(777L, card.dueAt)

            val chunks = db.noteChunkDao()
            assertEquals(0, chunks.allChunks().size)
            chunks.replaceForNote(5, listOf(NoteChunkEntity(noteId = 5, start = 0, end = 8, embedding = byteArrayOf(1), sourceHash = "h")))
            assertEquals(1, chunks.allChunks().size)
            db.noteDao().delete(db.noteDao().getNoteById(5)!!)
            assertEquals(0, chunks.allChunks().size)
        } finally {
            db.close()
        }
    }

    @Test
    fun `migrar de 3 a 4 conserva notas y paginas y crea tarjetas y resultados`() = runBlocking {
        createVersion3Database()

        val db = openCurrentVersion()
        try {
            val note = db.noteDao().getNoteById(5)!!
            assertEquals("Mitosis", note.title)
            assertEquals("DONE", note.ocrStatus)
            assertEquals(1, db.notePageDao().getPages(5).size)

            // Las tablas nuevas funcionan y se borran en cascada con la nota.
            val study = db.studyDao()
            study.insertCards(listOf(FlashcardEntity(noteId = 5, front = "¿Fases?", back = "Cuatro")))
            study.insertQuizResult(QuizResultEntity(noteId = 5, correct = 4, total = 5))
            assertEquals(1, study.cardsForNote(5).size)
            db.noteDao().delete(note)
            assertEquals(0, study.cardsForNote(5).size)
        } finally {
            db.close()
        }
    }

    private fun openCurrentVersion(): AppDatabase =
        Room.databaseBuilder(context, AppDatabase::class.java, dbName)
            .addMigrations(*AppDatabase.ALL_MIGRATIONS)
            .allowMainThreadQueries()
            .build()

    @Test
    fun `migrar de 2 a 3 conserva notas y resumenes y crea la tabla de paginas`() = runBlocking {
        createVersion2Database()

        val db = openCurrentVersion()
        try {
            val note = db.noteDao().getNoteById(3)!!
            assertEquals("Ósmosis", note.title)
            assertEquals("• Agua y membrana", note.summary)
            assertNull(note.ocrStatus)
            assertNull(note.ocrError)

            // La tabla nueva funciona, con su llave foránea en cascada.
            db.notePageDao().insertAll(listOf(NotePageEntity(noteId = 3, pageIndex = 0, imagePath = "/x.jpg")))
            assertEquals(1, db.notePageDao().getPages(3).size)
            db.noteDao().delete(note)
            assertEquals(0, db.notePageDao().getPages(3).size)
        } finally {
            db.close()
        }
    }

    @Test
    fun `migrar de 1 a la version actual conserva las notas`() = runBlocking {
        createVersion1Database()

        val db = openCurrentVersion()

        try {
            val note = db.noteDao().getNoteById(7)!!
            assertEquals("Fotosíntesis", note.title)
            assertEquals("La luz se convierte en energía química.", note.content)
            assertEquals(1234L, note.createdAt)
            assertNull(note.summary)

            db.noteDao().updateSummary(7, "• Luz → energía química")
            assertEquals("• Luz → energía química", db.noteDao().getNoteById(7)!!.summary)
        } finally {
            db.close()
        }
    }
}
