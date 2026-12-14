package com.stan.sumai.ui

import android.content.res.Configuration
import android.graphics.Color
import androidx.core.graphics.drawable.toDrawable
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.toArgb
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.stan.sumai.data.AppSettings
import com.stan.sumai.ui.theme.DarkColors
import com.stan.sumai.ui.theme.LightColors
import com.stan.sumai.ui.theme.SumAITheme

/**
 * Única actividad: dibuja toda la app en Compose.
 *
 * Tema: Compose decide claro u oscuro con la preferencia de Ajustes
 * (Sistema/Claro/Oscuro) y el modo del teléfono. Con configChanges="uiMode",
 * si el teléfono cambia de modo la actividad no se recrea: la nueva
 * configuración llega a Compose y el tema anima los colores.
 */
class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val settings = AppSettings.get(this)

        // Fondo correcto desde el primer cuadro, antes de que Compose dibuje.
        val systemDark = (resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
            Configuration.UI_MODE_NIGHT_YES
        applyWindowColors(settings.themeMode.value.isDark(systemDark))

        setContent {
            val mode by settings.themeMode.collectAsStateWithLifecycle()
            val dark = mode.isDark(isSystemInDarkTheme())
            LaunchedEffect(dark) { applyWindowColors(dark) }
            SumAITheme(darkTheme = dark) {
                SumAINavHost()
            }
        }
    }

    /** Fondo de la ventana e íconos de las barras del sistema según el tema de la app. */
    private fun applyWindowColors(dark: Boolean) {
        val style = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT) { dark }
        enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
        val background = if (dark) DarkColors.background else LightColors.background
        window.setBackgroundDrawable(background.toArgb().toDrawable())
    }
}
