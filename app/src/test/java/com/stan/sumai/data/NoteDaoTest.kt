package com.stan.sumai.data

import android.content.Context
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

@RunWith(AndroidJUnit4::class)
class NoteDaoTest {

    private lateinit var db: AppDatabase
    private lateinit var dao: NoteDao

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        dao = db.noteDao()
    }

    @After
    fun tearDown() = db.close()

    private suspend fun insertAndGet(note: NoteEntity): NoteEntity {
        dao.insert(note)
        return dao.getNoteById(1)!!
    }

    @Test
    fun `una nota nueva no tiene resumen`() = runBlocking {
        val note = insertAndGet(NoteEntity(title = "Célula", content = "Unidad básica de la vida."))
        assertEquals("Célula", note.title)
        assertNull(note.summary)
    }

    @Test
    fun `updateSummary guarda el resumen sin tocar lo demas`() = runBlocking {
        val original = insertAndGet(
            NoteEntity(title = "Célula", content = "Unidad básica de la vida.", createdAt = 1_000L)
        )

        dao.updateSummary(original.id, "• Unidad básica")

        val stored = dao.getNoteById(original.id)!!
        assertEquals("• Unidad básica", stored.summary)
        assertEquals(original.copy(summary = "• Unidad básica"), stored)
    }

    @Test
    fun `update conserva createdAt y puede borrar el resumen`() = runBlocking {
        val original = insertAndGet(
            NoteEntity(title = "A", content = "Contenido", createdAt = 1_000L, summary = "viejo")
        )

        dao.update(original.copy(content = "Contenido nuevo", summary = null))

        val stored = dao.getNoteById(original.id)!!
        assertEquals("Contenido nuevo", stored.content)
        assertEquals(1_000L, stored.createdAt)
        assertNull(stored.summary)
    }

    @Test
    fun `delete quita la nota`() = runBlocking {
        val note = insertAndGet(NoteEntity(title = "A", content = "Contenido"))
        dao.delete(note)
        assertNull(dao.getNoteById(note.id))
    }
}
