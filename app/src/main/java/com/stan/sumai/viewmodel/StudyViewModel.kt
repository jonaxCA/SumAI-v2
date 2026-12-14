package com.stan.sumai.viewmodel

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.viewModelScope
import com.stan.sumai.data.AppDatabase
import com.stan.sumai.data.FlashcardEntity
import com.stan.sumai.data.NoteEntity
import com.stan.sumai.data.QuizResultEntity
import com.stan.sumai.network.RetrofitClient
import com.stan.sumai.study.Grade
import com.stan.sumai.study.QuizQuestion
import com.stan.sumai.study.Sm2
import com.stan.sumai.study.StudyException
import com.stan.sumai.study.StudyGenerator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Estado de la fase de estudio: tarjetas de un apunte, sesión de repaso con
 * SM-2 y quiz. El estado de la sesión y del quiz vive aquí para sobrevivir a
 * una rotación de pantalla.
 */
class StudyViewModel(application: Application) : AndroidViewModel(application) {

    private val db = AppDatabase.getInstance(application)
    private val dao = db.studyDao()
    private val noteDao = db.noteDao()
    private val generator by lazy { StudyGenerator(RetrofitClient.service) }

    private val noKeyMessage = "Falta la API key de Gemini (GEMINI_API_KEY en local.properties)."

    fun observeNote(noteId: Long): LiveData<NoteEntity?> = noteDao.observeNote(noteId)
    fun observeCards(noteId: Long): LiveData<List<FlashcardEntity>> = dao.observeCards(noteId)
    fun observeQuizResults(noteId: Long): LiveData<List<QuizResultEntity>> = dao.observeQuizResults(noteId)
    /** Tarjetas para hoy en todos los apuntes (aviso "Repaso de hoy" de la lista). */
    fun observeDueToday(): LiveData<Int> = dao.observeDueCount(Sm2.endOfDay(System.currentTimeMillis()))

    // ── Tarjetas ─────────────────────────────────────────────────────────────

    var generatingCards by mutableStateOf(false)
        private set
    var cardsError by mutableStateOf<String?>(null)
        private set

    /** Pide tarjetas a Gemini y agrega las que no estén repetidas. [onDone] recibe cuántas se agregaron. */
    fun generateCards(noteId: Long, onDone: (Int) -> Unit = {}) {
        if (!RetrofitClient.hasApiKey) { cardsError = noKeyMessage; return }
        if (generatingCards) return
        viewModelScope.launch {
            generatingCards = true
            cardsError = null
            try {
                val added = withContext(Dispatchers.IO) {
                    val note = noteDao.getNoteById(noteId) ?: return@withContext 0
                    val existing = dao.cardsForNote(noteId).map { it.front }
                    val drafts = generator.cards(note.title, note.content, existing)
                    val now = System.currentTimeMillis()
                    dao.insertCards(drafts.mapIndexed { i, d ->
                        // createdAt escalonado para conservar el orden en que llegaron.
                        FlashcardEntity(noteId = noteId, front = d.front, back = d.back, dueAt = now, createdAt = now + i)
                    })
                    drafts.size
                }
                onDone(added)
            } catch (e: StudyException) {
                cardsError = e.message
            } finally {
                generatingCards = false
            }
        }
    }

    fun clearCardsError() { cardsError = null }

    /** Guarda una tarjeta nueva o editada. Editar el texto conserva su estado de repaso. */
    fun saveCard(card: FlashcardEntity) {
        viewModelScope.launch(Dispatchers.IO) {
            if (card.id == 0L) dao.insertCards(listOf(card)) else dao.updateCard(card)
        }
    }

    fun deleteCard(id: Long) {
        viewModelScope.launch(Dispatchers.IO) { dao.deleteCard(id) }
    }

    // ── Sesión de repaso ─────────────────────────────────────────────────────

    var session by mutableStateOf<List<FlashcardEntity>>(emptyList())
        private set
    var sessionIndex by mutableIntStateOf(0)
        private set
    var sessionLoaded by mutableStateOf(false)
        private set
    var reviewedCount by mutableIntStateOf(0)
        private set

    val currentCard: FlashcardEntity? get() = session.getOrNull(sessionIndex)

    /** Carga las tarjetas pendientes de un apunte, o de todos si [noteId] es null. */
    fun startSession(noteId: Long?) {
        if (sessionLoaded) return   // ya cargada (p. ej., tras rotar)
        viewModelScope.launch {
            val cutoff = Sm2.endOfDay(System.currentTimeMillis())
            session = withContext(Dispatchers.IO) {
                if (noteId == null) dao.dueCards(cutoff) else dao.dueCardsForNote(noteId, cutoff)
            }
            sessionIndex = 0
            sessionLoaded = true
        }
    }

    /**
     * Califica la tarjeta actual con SM-2 y pasa a la siguiente. Con "Otra
     * vez" la tarjeta vuelve al final de la sesión para verla de nuevo.
     */
    fun grade(grade: Grade) {
        val card = currentCard ?: return
        val updated = Sm2.review(card, grade, System.currentTimeMillis())
        viewModelScope.launch(Dispatchers.IO) { dao.updateCard(updated) }
        if (grade == Grade.AGAIN) session = session + updated
        sessionIndex++
        reviewedCount++
    }

    // ── Quiz ─────────────────────────────────────────────────────────────────

    var quiz by mutableStateOf<List<QuizQuestion>>(emptyList())
        private set
    var quizLoading by mutableStateOf(false)
        private set
    var quizError by mutableStateOf<String?>(null)
        private set
    /** Respuesta elegida en cada pregunta (null = sin contestar). */
    var quizAnswers by mutableStateOf<List<Int?>>(emptyList())
        private set
    var quizIndex by mutableIntStateOf(0)
        private set
    var quizSaved by mutableStateOf(false)
        private set

    val quizCorrect: Int get() = quiz.indices.count { quizAnswers.getOrNull(it) == quiz[it].correctIndex }
    val quizFinished: Boolean get() = quiz.isNotEmpty() && quizIndex >= quiz.size

    fun startQuiz(noteId: Long, force: Boolean = false) {
        if (!RetrofitClient.hasApiKey) { quizError = noKeyMessage; return }
        if (quizLoading || (quiz.isNotEmpty() && !force)) return
        viewModelScope.launch {
            quizLoading = true
            quizError = null
            try {
                val questions = withContext(Dispatchers.IO) {
                    val note = noteDao.getNoteById(noteId) ?: throw StudyException("El apunte ya no existe.")
                    generator.quiz(note.title, note.content)
                }
                quiz = questions
                quizAnswers = List(questions.size) { null }
                quizIndex = 0
                quizSaved = false
            } catch (e: StudyException) {
                quizError = e.message
            } finally {
                quizLoading = false
            }
        }
    }

    fun answer(option: Int) {
        if (quizAnswers.getOrNull(quizIndex) != null) return
        quizAnswers = quizAnswers.toMutableList().also { it[quizIndex] = option }
    }

    /** Pasa a la siguiente pregunta; al terminar guarda el puntaje una sola vez. */
    fun nextQuestion(noteId: Long) {
        quizIndex++
        if (quizFinished && !quizSaved) {
            quizSaved = true
            val result = QuizResultEntity(noteId = noteId, correct = quizCorrect, total = quiz.size)
            viewModelScope.launch(Dispatchers.IO) { dao.insertQuizResult(result) }
        }
    }
}
