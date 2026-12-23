package com.stan.sumai.network

/** Mensajes para el usuario según el código HTTP de Gemini. */
object GeminiErrors {
    const val NO_CONNECTION = "Sin conexión con Gemini. Revisa tu internet."
    const val NO_KEY = "Falta la API key de Gemini (GEMINI_API_KEY en local.properties)."

    fun message(code: Int): String = when (code) {
        429 -> "Llegaste al límite de peticiones de Gemini. Espera un minuto."
        400, 403 -> "Gemini rechazó la petición. Revisa la API key."
        in 500..599 -> "Gemini no está disponible ahora. Intenta más tarde."
        else -> "Error $code de Gemini."
    }
}
