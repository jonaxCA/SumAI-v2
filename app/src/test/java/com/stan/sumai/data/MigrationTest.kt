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

    @Test
    fun `migrar de 1 a 2 conserva las notas`() = runBlocking {
        createVersion1Database()

        val db = Room.databaseBuilder(context, AppDatabase::class.java, dbName)
            .addMigrations(*AppDatabase.ALL_MIGRATIONS)
            .allowMainThreadQueries()
            .build()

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
