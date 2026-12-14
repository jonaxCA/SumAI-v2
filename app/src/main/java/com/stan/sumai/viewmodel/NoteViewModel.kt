package com.stan.sumai.viewmodel

import android.app.Application
import android.content.Context
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.viewModelScope
import com.stan.sumai.data.AppDatabase
import com.stan.sumai.data.NoteEntity
import com.stan.sumai.data.NotePageEntity
import com.stan.sumai.data.NoteRepository
import com.stan.sumai.data.ScanStorage
import com.stan.sumai.network.Content
import com.stan.sumai.network.GeminiRequest
import com.stan.sumai.network.Part
import com.stan.sumai.network.RetrofitClient
import com.stan.sumai.network.SummaryPrompt
import com.stan.sumai.ocr.OcrMode
import com.stan.sumai.ocr.OcrWorker
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class NoteViewModel(application: Application) : AndroidViewModel(application) {

    companion object {
        private const val PREFS_NAME = "sumai_prefs"
        private const val KEY_SUMMARY_LENGTH = "summary_length"
        private const val DEFAULT_SUMMARY_LENGTH = 1
    }

    private val database = AppDatabase.getInstance(application)
    private val scanStorage = ScanStorage(application)

    private val repository: NoteRepository = NoteRepository(
        database.noteDao(), database.notePageDao(), scanStorage
    )

    val allNotes: LiveData<List<NoteEntity>> = repository.allNotes

    private val _selectedNote = MutableLiveData<NoteEntity?>()
    val selectedNote: LiveData<NoteEntity?> get() = _selectedNote

    private val _isLoading = MutableLiveData(false)
    val isLoading: LiveData<Boolean> get() = _isLoading

    private val _summary = MutableLiveData<String>()
    val summary: LiveData<String> get() = _summary

    private val _errorMessage = MutableLiveData<String>()
    val errorMessage: LiveData<String> get() = _errorMessage

    // ── Operaciones Room ──────────────────────────────────────────────────────

    fun insert(note: NoteEntity) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.insert(note)
        }
    }

    /**
     * Actualiza una nota existente. El id debe corresponder a una nota ya
     * persistida; Room identifica la fila por la @PrimaryKey.
     *
     * EditNoteFragment llama este método después de validar el formulario.
     */
    fun update(note: NoteEntity) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.update(note)
        }
    }

    /**
     * Borra la nota y avisa al terminar. Quien llama navega en [onDeleted]:
     * si saliera antes, el ViewModel se destruiría y podría cancelar el borrado.
     */
    fun delete(note: NoteEntity, onDeleted: () -> Unit) {
        viewModelScope.launch {
            OcrWorker.cancel(getApplication(), note.id)
            withContext(Dispatchers.IO) { repository.delete(note) }
            onDeleted()
        }
    }

    fun observeNote(id: Long): LiveData<NoteEntity?> = repository.observeNote(id)

    fun observePages(noteId: Long): LiveData<List<NotePageEntity>> = repository.observePages(noteId)

    /** Muestra el resumen guardado de la nota (el detalle lo llama al cambiar la nota). */
    fun showSavedSummary(note: NoteEntity) {
        if (_summary.value != note.summary.orEmpty()) _summary.value = note.summary.orEmpty()
    }

    // ── Escaneo con OCR ───────────────────────────────────────────────────────

    /**
     * Copia las páginas del escáner al almacenamiento de la app, crea la nota
     * en estado PENDING y encola el OCR. [onResult] recibe el id de la nota o
     * el error si no se pudieron copiar las imágenes.
     */
    fun startScan(pageUris: List<Uri>, mode: OcrMode, onResult: (Result<Long>) -> Unit) {
        val app = getApplication<Application>()
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val title = "Escaneo " +
                        SimpleDateFormat("d MMM, HH:mm", Locale.forLanguageTag("es-MX")).format(Date())
                    repository.createScannedNote(title) { noteId ->
                        scanStorage.copyPages(app, noteId, pageUris)
                    }
                }
            }
            result.onSuccess { noteId -> OcrWorker.enqueue(app, noteId, mode) }
            onResult(result)
        }
    }

    /** Vuelve a leer todas las páginas con otro modo (o el mismo, tras un error). */
    fun rereadScan(noteId: Long, mode: OcrMode) {
        val app = getApplication<Application>()
        viewModelScope.launch {
            withContext(Dispatchers.IO) { repository.resetOcr(noteId) }
            OcrWorker.enqueue(app, noteId, mode)
        }
    }

    fun loadNoteById(id: Long) {
        viewModelScope.launch(Dispatchers.IO) {
            val note = repository.getNoteById(id)
            withContext(Dispatchers.Main) {
                _selectedNote.value = note
                // El resumen guardado manda: al volver de editar, si el
                // contenido cambió viene en null y no se muestra uno viejo.
                _summary.value = note?.summary.orEmpty()
            }
        }
    }

    // ── Generación de resumen con Gemini ──────────────────────────────────────

    fun generateSummary(note: NoteEntity) {
        if (!RetrofitClient.hasApiKey) {
            _errorMessage.value = "Falta la API key de Gemini. Agrega GEMINI_API_KEY " +
                    "a local.properties y vuelve a compilar (ver README)."
            return
        }
        viewModelScope.launch {
            // El resumen anterior se queda visible mientras se genera el nuevo
            // y si la petición falla.
            _isLoading.value    = true
            _errorMessage.value = ""

            try {
                val response = withContext(Dispatchers.IO) {
                    val request = GeminiRequest(
                        contents = listOf(
                            Content(parts = listOf(Part(text = buildPrompt(note))))
                        )
                    )
                    RetrofitClient.service.generateContent(request)
                }

                if (response.isSuccessful) {
                    val text = response.body()
                        ?.candidates?.firstOrNull()
                        ?.content?.parts?.firstOrNull()
                        ?.text

                    if (!text.isNullOrBlank()) {
                        _summary.value = text
                        // Se guarda para no volver a pedirlo cada vez que se abre la nota.
                        withContext(Dispatchers.IO) { repository.updateSummary(note.id, text) }
                    } else {
                        _errorMessage.value = "Gemini no devolvió respuesta"
                    }
                } else {
                    val errorBody = response.errorBody()?.string() ?: "Sin detalles"
                    _errorMessage.value = when (response.code()) {
                        429 -> "Has alcanzado el límite de peticiones. Espera un minuto."
                        400 -> "Petición inválida"
                        403 -> "API key inválida o sin permisos"
                        else -> "Error ${response.code()}: $errorBody"
                    }
                }

            } catch (e: Exception) {
                _errorMessage.value = "Error de conexión: ${e.message}"

            } finally {
                _isLoading.value = false
            }
        }
    }

    private fun buildPrompt(note: NoteEntity): String {
        val prefs = getApplication<Application>()
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val length = prefs.getInt(KEY_SUMMARY_LENGTH, DEFAULT_SUMMARY_LENGTH)
        return SummaryPrompt.build(note.title, note.content, length)
    }
}
