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
