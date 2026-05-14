package com.stan.sumai.viewmodel

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.viewModelScope
import com.stan.sumai.data.AppDatabase
import com.stan.sumai.data.NoteEntity
import com.stan.sumai.data.NoteRepository
import com.stan.sumai.network.Content
import com.stan.sumai.network.GeminiRequest
import com.stan.sumai.network.Part
import com.stan.sumai.network.RetrofitClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class NoteViewModel(application: Application) : AndroidViewModel(application) {

    companion object {
        private const val PREFS_NAME = "sumai_prefs"
        private const val KEY_SUMMARY_LENGTH = "summary_length"
        private const val DEFAULT_SUMMARY_LENGTH = 1
    }

    private val repository: NoteRepository = NoteRepository(
        AppDatabase.getInstance(application).noteDao()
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

    fun loadNoteById(id: Long) {
        viewModelScope.launch(Dispatchers.IO) {
            val note = repository.getNoteById(id)
            withContext(Dispatchers.Main) {
                _selectedNote.value = note
            }
        }
    }

    // ── Generación de resumen con Gemini ──────────────────────────────────────

    fun generateSummary(note: NoteEntity) {
        viewModelScope.launch {
            _isLoading.value    = true
            _summary.value      = ""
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
        val lengthHint = getLengthHint()
        return """
            Eres un asistente académico para estudiantes. Resume el siguiente apunte de forma clara y precisa.
            $lengthHint
            
            Título: ${note.title}
            
            Contenido:
            ${note.content}
        """.trimIndent()
    }

    private fun getLengthHint(): String {
        val prefs = getApplication<Application>()
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return when (prefs.getInt(KEY_SUMMARY_LENGTH, DEFAULT_SUMMARY_LENGTH)) {
            0 -> "Resume usando exactamente 2 puntos clave muy breves con viñetas (•). " +
                 "Una sola oración corta por punto."
            2 -> "Resume en un párrafo continuo de 5 a 7 oraciones, sin viñetas, " +
                 "manteniendo cohesión y orden lógico de las ideas."
            else -> "Resume usando exactamente 3 puntos clave con viñetas (•). " +
                    "Cada punto debe ser una oración completa pero concisa."
        }
    }
}
