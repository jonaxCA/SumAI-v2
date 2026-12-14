package com.stan.sumai.data

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.stan.sumai.study.Grade
import com.stan.sumai.study.Sm2
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class StudyDaoTest {

    private lateinit var db: AppDatabase
    private lateinit var dao: StudyDao
    private val now = 10_000_000L

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).allowMainThreadQueries().build()
        dao = db.studyDao()
    }

    @After
    fun tearDown() = db.close()

    private suspend fun note(title: String) = db.noteDao().insert(NoteEntity(title = title, content = "contenido"))

    @Test
    fun `pendientes son las vencidas, ordenadas por fecha`() = runBlocking {
        val a = note("A")
        val b = note("B")
        dao.insertCards(listOf(
            FlashcardEntity(noteId = a, front = "tarde", back = "x", dueAt = now + 1),
            FlashcardEntity(noteId = a, front = "vencida", back = "x", dueAt = now - 5),
            FlashcardEntity(noteId = b, front = "justo", back = "x", dueAt = now),
        ))

        assertEquals(listOf("vencida", "justo"), dao.dueCards(now).map { it.front })
        assertEquals(listOf("vencida"), dao.dueCardsForNote(a, now).map { it.front })
    }

    @Test
    fun `repasar con SM-2 saca la tarjeta de pendientes`() = runBlocking {
        val a = note("A")
        dao.insertCards(listOf(FlashcardEntity(noteId = a, front = "f", back = "b", dueAt = now)))
        val card = dao.dueCards(now).single()

        dao.updateCard(Sm2.review(card, Grade.GOOD, now))

        assertTrue(dao.dueCards(now).isEmpty())
        assertEquals(1, dao.cardsForNote(a).single().repetitions)
    }

    @Test
    fun `borrar la nota borra sus tarjetas y resultados`() = runBlocking {
        val a = note("A")
        dao.insertCards(listOf(FlashcardEntity(noteId = a, front = "f", back = "b")))
        dao.insertQuizResult(QuizResultEntity(noteId = a, correct = 3, total = 5))

        db.noteDao().delete(db.noteDao().getNoteById(a)!!)

        assertTrue(dao.cardsForNote(a).isEmpty())
        val left = db.query("SELECT COUNT(*) FROM quiz_results", null).use { it.moveToFirst(); it.getInt(0) }
        assertEquals(0, left)
    }
}
