package com.stan.sumai.network

import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.Header
import retrofit2.http.POST

interface GeminiApiService {
    // La key va en el encabezado x-goog-api-key y no en la URL,
    // para que no quede en logs de URLs ni en proxies.
    @POST("models/gemini-2.5-flash:generateContent")
    suspend fun generateContent(
        @Body request: GeminiRequest,
        @Header("x-goog-api-key") apiKey: String = RetrofitClient.API_KEY
    ): Response<GeminiResponse>

    /** Vectores para la búsqueda semántica (ver GeminiEmbedder). */
    @POST("models/gemini-embedding-2:batchEmbedContents")
    suspend fun batchEmbed(
        @Body request: BatchEmbedRequest,
        @Header("x-goog-api-key") apiKey: String = RetrofitClient.API_KEY
    ): Response<BatchEmbedResponse>
}
