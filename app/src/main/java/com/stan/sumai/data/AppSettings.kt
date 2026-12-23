package com.stan.sumai.data

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Tema de la app elegido en Ajustes. */
enum class ThemeMode {
    SYSTEM, LIGHT, DARK;

    /** ¿Se dibuja oscuro? [systemDark] es el modo actual del teléfono. */
    fun isDark(systemDark: Boolean): Boolean = when (this) {
        SYSTEM -> systemDark
        LIGHT -> false
        DARK -> true
    }

    companion object {
        fun fromName(name: String?): ThemeMode = entries.firstOrNull { it.name == name } ?: SYSTEM
    }
}

/**
 * Preferencias de la app en SharedPreferences "sumai_prefs" (las mismas claves
 * que usaba la UI anterior, así que se conservan al actualizar). Expone cada
 * valor como StateFlow para que Compose se redibuje al cambiarlo.
 */
class AppSettings private constructor(private val prefs: SharedPreferences) {

    companion object {
        const val PREFS_NAME = "sumai_prefs"
        const val KEY_ONBOARDING_DONE = "onboarding_done"
        const val KEY_FONT_SIZE = "font_size"            // 0 = pequeño, 1 = mediano, 2 = grande
        const val KEY_SUMMARY_LENGTH = "summary_length"  // ver SummaryPrompt.LENGTH_*
        const val KEY_THEME_MODE = "theme_mode"          // ThemeMode.name
        const val KEY_ASK_ENABLED = "ask_enabled"        // aceptó enviar sus apuntes para hacer preguntas

        const val FONT_SMALL = 0
        const val FONT_MEDIUM = 1
        const val FONT_LARGE = 2

        /** Factor que el detalle aplica al texto del apunte y del resumen. */
        fun fontScale(index: Int): Float = when (index) {
            FONT_SMALL -> 0.87f
            FONT_LARGE -> 1.2f
            else -> 1f
        }

        @Volatile
        private var instance: AppSettings? = null

        fun get(context: Context): AppSettings = instance ?: synchronized(this) {
            instance ?: AppSettings(
                context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            ).also { instance = it }
        }
    }

    private val _themeMode = MutableStateFlow(ThemeMode.fromName(prefs.getString(KEY_THEME_MODE, null)))
    val themeMode: StateFlow<ThemeMode> = _themeMode.asStateFlow()

    private val _fontSize = MutableStateFlow(prefs.getInt(KEY_FONT_SIZE, FONT_MEDIUM))
    val fontSize: StateFlow<Int> = _fontSize.asStateFlow()

    private val _summaryLength = MutableStateFlow(prefs.getInt(KEY_SUMMARY_LENGTH, 1))
    val summaryLength: StateFlow<Int> = _summaryLength.asStateFlow()

    private val _askEnabled = MutableStateFlow(prefs.getBoolean(KEY_ASK_ENABLED, false))
    /** false hasta que el usuario acepta que sus apuntes se envíen a Gemini para responder preguntas. */
    val askEnabled: StateFlow<Boolean> = _askEnabled.asStateFlow()

    val onboardingDone: Boolean get() = prefs.getBoolean(KEY_ONBOARDING_DONE, false)

    /** MainActivity observa este valor y Compose anima el cambio de colores. */
    fun setThemeMode(mode: ThemeMode) {
        prefs.edit { putString(KEY_THEME_MODE, mode.name) }
        _themeMode.value = mode
    }

    fun setFontSize(index: Int) {
        prefs.edit { putInt(KEY_FONT_SIZE, index) }
        _fontSize.value = index
    }

    fun setSummaryLength(index: Int) {
        prefs.edit { putInt(KEY_SUMMARY_LENGTH, index) }
        _summaryLength.value = index
    }

    fun enableAsk() {
        prefs.edit { putBoolean(KEY_ASK_ENABLED, true) }
        _askEnabled.value = true
    }

    fun setOnboardingDone() {
        prefs.edit { putBoolean(KEY_ONBOARDING_DONE, true) }
    }
}
