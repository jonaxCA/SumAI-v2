package com.stan.sumai.viewmodel

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.viewModelScope
import com.stan.sumai.ask.Answer
import com.stan.sumai.ask.AskContent
import com.stan.sumai.ask.AskEngine
import com.stan.sumai.ask.AskException
import com.stan.sumai.ask.AskStage
import com.stan.sumai.ask.GeminiEmbedder
import com.stan.sumai.ask.GeminiJsonGenerator
import com.stan.sumai.data.AppDatabase
import com.stan.sumai.data.AppSettings
import com.stan.sumai.data.NoteEntity
import com.stan.sumai.network.GeminiErrors
import com.stan.sumai.network.RetrofitClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Una pregunta y lo que pasó con ella. */
data class Exchange(val id: Int, val question: String, val state: ExchangeState)

sealed interface ExchangeState {
    data class Working(val stage: AskStage) : ExchangeState
    data class Answered(val answer: Answer) : ExchangeState
    /** La respuesta no está en los apuntes. */
    data object NotFound : ExchangeState
    data class Failed(val message: String) : ExchangeState
}

/**
 * Preguntas sobre los apuntes. Cada pregunta se responde por separado; la
 * lista vive mientras la pantalla siga en la navegación (abrir una cita y
 * volver no la borra).
 */
class AskViewModel(application: Application) : AndroidViewModel(application) {

    private val db = AppDatabase.getInstance(application)
    private val settings = AppSettings.get(application)
    private val engine by lazy {
        val service = RetrofitClient.service
        AskEngine(db.noteDao(), db.noteChunkDao(), GeminiEmbedder(service), GeminiJsonGenerator(service))
    }

    val notes: LiveData<List<NoteEntity>> = db.noteDao().getAllNotes()
    val enabled = settings.askEnabled
    val hasApiKey: Boolean get() = RetrofitClient.hasApiKey

    val exchanges = mutableStateListOf<Exchange>()
    var busy by mutableStateOf(false)
        private set

    fun enable() = settings.enableAsk()

    fun ask(text: String) {
        val question = text.trim().take(AskContent.MAX_QUESTION)
        // Sin el permiso del usuario no sale nada del teléfono.
        if (question.isEmpty() || busy || !enabled.value) return
        val id = (exchanges.lastOrNull()?.id ?: 0) + 1
        exchanges += Exchange(id, question, ExchangeState.Working(AskStage.Searching))
        run(id, question)
    }

    fun retry(exchange: Exchange) {
        if (busy) return
        update(exchange.id, ExchangeState.Working(AskStage.Searching))
        run(exchange.id, exchange.question)
    }

    private fun run(id: Int, question: String) {
        if (!hasApiKey) { update(id, ExchangeState.Failed(GeminiErrors.NO_KEY)); return }
        busy = true
        viewModelScope.launch {
            try {
                val answer = withContext(Dispatchers.Default) {
                    engine.ask(question) { stage ->
                        viewModelScope.launch { updateStage(id, stage) }
                    }
                }
                update(id, answer?.let { ExchangeState.Answered(it) } ?: ExchangeState.NotFound)
            } catch (e: AskException) {
                update(id, ExchangeState.Failed(e.message.orEmpty()))
            } finally {
                busy = false
            }
        }
    }

    /** Un aviso de avance que llega tarde no debe tapar el resultado. */
    private fun updateStage(id: Int, stage: AskStage) {
        if (exchanges.any { it.id == id && it.state is ExchangeState.Working }) update(id, ExchangeState.Working(stage))
    }

    private fun update(id: Int, state: ExchangeState) {
        val index = exchanges.indexOfFirst { it.id == id }
        if (index >= 0) exchanges[index] = exchanges[index].copy(state = state)
    }
}
