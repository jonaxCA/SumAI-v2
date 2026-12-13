package com.stan.sumai.network

import com.stan.sumai.BuildConfig
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import java.util.concurrent.TimeUnit
import retrofit2.converter.gson.GsonConverterFactory

object RetrofitClient {

    /**
     * Viene de GEMINI_API_KEY en local.properties (o de la variable de entorno
     * del mismo nombre) a través de BuildConfig. Nunca se escribe en el código.
     */
    val API_KEY: String = BuildConfig.GEMINI_API_KEY

    val hasApiKey: Boolean get() = API_KEY.isNotBlank()

    private const val BASE_URL = "https://generativelanguage.googleapis.com/v1beta/"

    // Los 10 s por omisión de OkHttp no alcanzan para transcribir una imagen.
    private val httpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(90, TimeUnit.SECONDS)
            .writeTimeout(60, TimeUnit.SECONDS)
            .build()
    }

    val service: GeminiApiService by lazy {
        Retrofit.Builder()
            .baseUrl(BASE_URL)
            .client(httpClient)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(GeminiApiService::class.java)
    }
}
