package com.stan.sumai.ui.theme

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance

/**
 * Tema de SumAI. MainActivity calcula [darkTheme] con la preferencia de Ajustes
 * (Sistema/Claro/Oscuro) y el modo del teléfono. Al cambiarlo, los colores se
 * animan en vez de saltar.
 */
@Composable
fun SumAITheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val target = if (darkTheme) DarkColors else LightColors
    MaterialTheme(
        colorScheme = animateColorScheme(target),
        typography = SumAITypography,
        shapes = SumAIShapes,
        content = content
    )
}

/**
 * Degradado de marca para lo que produce la IA (encabezado del resumen,
 * ilustraciones). Lleva un ícono blanco encima: en oscuro usa los tonos
 * profundos de la paleta, porque los claros no dan contraste con el blanco.
 */
val ColorScheme.aiGradient: Brush
    get() = if (background.luminance() < 0.5f) {
        Brush.linearGradient(listOf(primaryContainer, secondaryContainer))
    } else {
        Brush.linearGradient(listOf(primary, secondary))
    }

@Composable
private fun animateColorScheme(target: ColorScheme): ColorScheme {
    val spec = tween<Color>(durationMillis = 450)
    @Composable
    fun Color.animated(): Color = animateColorAsState(this, spec, label = "theme").value

    return target.copy(
        primary = target.primary.animated(),
        onPrimary = target.onPrimary.animated(),
        primaryContainer = target.primaryContainer.animated(),
        onPrimaryContainer = target.onPrimaryContainer.animated(),
        secondary = target.secondary.animated(),
        onSecondary = target.onSecondary.animated(),
        secondaryContainer = target.secondaryContainer.animated(),
        onSecondaryContainer = target.onSecondaryContainer.animated(),
        tertiary = target.tertiary.animated(),
        tertiaryContainer = target.tertiaryContainer.animated(),
        onTertiaryContainer = target.onTertiaryContainer.animated(),
        background = target.background.animated(),
        onBackground = target.onBackground.animated(),
        surface = target.surface.animated(),
        onSurface = target.onSurface.animated(),
        surfaceVariant = target.surfaceVariant.animated(),
        onSurfaceVariant = target.onSurfaceVariant.animated(),
        surfaceContainerLow = target.surfaceContainerLow.animated(),
        surfaceContainer = target.surfaceContainer.animated(),
        surfaceContainerHigh = target.surfaceContainerHigh.animated(),
        surfaceContainerHighest = target.surfaceContainerHighest.animated(),
        outline = target.outline.animated(),
        outlineVariant = target.outlineVariant.animated(),
        errorContainer = target.errorContainer.animated(),
        onErrorContainer = target.onErrorContainer.animated(),
    )
}
