package com.stan.sumai.data

import androidx.lifecycle.LiveData
import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update

/** Tarjetas y resultados de quiz. Las consultas de "pendientes" reciben la hora para poder probarlas. */
@Dao
interface StudyDao {

    // ── Flashcards ───────────────────────────────────────────────────────────

    @Query("SELECT * FROM flashcards WHERE noteId = :noteId ORDER BY createdAt, id")
    fun observeCards(noteId: Long): LiveData<List<FlashcardEntity>>

    @Query("SELECT * FROM flashcards WHERE noteId = :noteId ORDER BY createdAt, id")
    suspend fun cardsForNote(noteId: Long): List<FlashcardEntity>

    @Query("SELECT * FROM flashcards WHERE noteId = :noteId AND dueAt <= :now ORDER BY dueAt, id")
    suspend fun dueCardsForNote(noteId: Long, now: Long): List<FlashcardEntity>

    @Query("SELECT * FROM flashcards WHERE dueAt <= :now ORDER BY dueAt, id")
    suspend fun dueCards(now: Long): List<FlashcardEntity>

    /** Pendientes de todos los apuntes, para el aviso "Repaso de hoy" de la lista. */
    @Query("SELECT COUNT(*) FROM flashcards WHERE dueAt <= :now")
    fun observeDueCount(now: Long): LiveData<Int>

    @Insert
    suspend fun insertCards(cards: List<FlashcardEntity>)

    @Update
    suspend fun updateCard(card: FlashcardEntity)

    @Query("DELETE FROM flashcards WHERE id = :id")
    suspend fun deleteCard(id: Long)

    @Query("DELETE FROM flashcards WHERE noteId = :noteId")
    suspend fun deleteCardsForNote(noteId: Long)

    // ── Quiz ─────────────────────────────────────────────────────────────────

    @Insert
    suspend fun insertQuizResult(result: QuizResultEntity)

    @Query("SELECT * FROM quiz_results WHERE noteId = :noteId ORDER BY takenAt DESC LIMIT :limit")
    fun observeQuizResults(noteId: Long, limit: Int = 5): LiveData<List<QuizResultEntity>>
}
