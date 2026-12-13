package com.stan.sumai.network

import com.stan.sumai.BuildConfig
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

object RetrofitClient {

    /**
     * Viene de GEMINI_API_KEY en local.properties (o de la variable de entorno
     * del mismo nombre) a través de BuildConfig. Nunca se escribe en el código.
     */
    val API_KEY: String = BuildConfig.GEMINI_API_KEY

    val hasApiKey: Boolean get() = API_KEY.isNotBlank()

    private const val BASE_URL = "https://generativelanguage.googleapis.com/v1beta/"

    val service: GeminiApiService by lazy {
        Retrofit.Builder()
            .baseUrl(BASE_URL)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(GeminiApiService::class.java)
    }
}
