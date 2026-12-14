package com.stan.sumai.ui.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

/*
 * Paleta propia de SumAI: índigo como color de marca, violeta para lo que
 * hace la IA (resúmenes, Gemini) y verde azulado para lo que pasa en el
 * teléfono (OCR local). Misma identidad en claro y en oscuro.
 */

// ── Claro ─────────────────────────────────────────────────────────────────────
private val IndigoLight = Color(0xFF3346D3)
private val IndigoContainerLight = Color(0xFFDFE3FF)
private val OnIndigoContainerLight = Color(0xFF0F1A6B)
private val VioletLight = Color(0xFF6B4EE6)
private val VioletContainerLight = Color(0xFFEDE7FF)
private val OnVioletContainerLight = Color(0xFF2A1673)
private val TealLight = Color(0xFF0E8C7E)
private val TealContainerLight = Color(0xFFD2F5EF)
private val OnTealContainerLight = Color(0xFF00382F)

val LightColors = lightColorScheme(
    primary = IndigoLight,
    onPrimary = Color.White,
    primaryContainer = IndigoContainerLight,
    onPrimaryContainer = OnIndigoContainerLight,
    secondary = VioletLight,
    onSecondary = Color.White,
    secondaryContainer = VioletContainerLight,
    onSecondaryContainer = OnVioletContainerLight,
    tertiary = TealLight,
    onTertiary = Color.White,
    tertiaryContainer = TealContainerLight,
    onTertiaryContainer = OnTealContainerLight,
    background = Color(0xFFF7F8FC),
    onBackground = Color(0xFF171A26),
    surface = Color(0xFFF7F8FC),
    onSurface = Color(0xFF171A26),
    surfaceVariant = Color(0xFFE6E9F3),
    onSurfaceVariant = Color(0xFF596075),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFFFFFFF),
    surfaceContainer = Color(0xFFF0F2F9),
    surfaceContainerHigh = Color(0xFFE9ECF5),
    surfaceContainerHighest = Color(0xFFE3E6F0),
    outline = Color(0xFFC3C8D8),
    outlineVariant = Color(0xFFE2E5EF),
    error = Color(0xFFC62F2F),
    onError = Color.White,
    errorContainer = Color(0xFFFDE7E7),
    onErrorContainer = Color(0xFF7A1010),
    inverseSurface = Color(0xFF2B2F3D),
    inverseOnSurface = Color(0xFFF0F2F9),
    inversePrimary = Color(0xFFB8C3FF),
)

// ── Oscuro ────────────────────────────────────────────────────────────────────
val DarkColors = darkColorScheme(
    primary = Color(0xFFB8C3FF),
    onPrimary = Color(0xFF13207A),
    primaryContainer = Color(0xFF2A3AB4),
    onPrimaryContainer = Color(0xFFDFE3FF),
    secondary = Color(0xFFCDBEFF),
    onSecondary = Color(0xFF33208A),
    secondaryContainer = Color(0xFF45309F),
    onSecondaryContainer = Color(0xFFEDE7FF),
    tertiary = Color(0xFF7FDCCD),
    onTertiary = Color(0xFF00382F),
    tertiaryContainer = Color(0xFF0F5148),
    onTertiaryContainer = Color(0xFFD2F5EF),
    background = Color(0xFF0F1117),
    onBackground = Color(0xFFE6E8F0),
    surface = Color(0xFF0F1117),
    onSurface = Color(0xFFE6E8F0),
    surfaceVariant = Color(0xFF2C3040),
    onSurfaceVariant = Color(0xFFA9AEC2),
    surfaceContainerLowest = Color(0xFF0B0C11),
    surfaceContainerLow = Color(0xFF171A23),
    surfaceContainer = Color(0xFF1B1E28),
    surfaceContainerHigh = Color(0xFF232734),
    surfaceContainerHighest = Color(0xFF2C3040),
    outline = Color(0xFF4A5064),
    outlineVariant = Color(0xFF2E3242),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF5C1514),
    onErrorContainer = Color(0xFFFFDAD6),
    inverseSurface = Color(0xFFE6E8F0),
    inverseOnSurface = Color(0xFF2B2F3D),
    inversePrimary = IndigoLight,
)
