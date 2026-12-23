package com.stan.sumai.ask

import com.google.gson.JsonParseException
import com.stan.sumai.network.BatchEmbedRequest
import com.stan.sumai.network.Content
import com.stan.sumai.network.EmbedRequest
import com.stan.sumai.network.GeminiApiService
import com.stan.sumai.network.GeminiErrors
import com.stan.sumai.network.GeminiRequest
import com.stan.sumai.network.GenerationConfig
import com.stan.sumai.network.Part
import retrofit2.Response
import java.io.IOException

/** Embeddings con gemini-embedding-2, en 768 dimensiones (3 KB por fragmento). */
class GeminiEmbedder(private val service: GeminiApiService) : Embedder {

    private companion object {
        const val MODEL = "models/gemini-embedding-2"
        const val DIMENSIONS = 768
    }

    override val id = "$MODEL@$DIMENSIONS"

    override suspend fun embed(texts: List<String>): List<FloatArray> {
        val request = BatchEmbedRequest(texts.map {
            EmbedRequest(MODEL, Content(listOf(Part(text = it))), DIMENSIONS)
        })
        val vectors = call { service.batchEmbed(request) }?.embeddings.orEmpty().mapNotNull { it.values }
        if (vectors.size != texts.size || vectors.any { it.size != DIMENSIONS }) {
            throw AskException("Gemini no devolvió el índice completo. Intenta de nuevo.")
        }
        return vectors.map(Vectors::normalize)
    }
}

/** Respuesta en JSON con esquema, con el mismo modelo que los resúmenes. */
class GeminiJsonGenerator(private val service: GeminiApiService) : JsonGenerator {
    override suspend fun generate(prompt: String, schema: Map<String, Any>): String {
        val request = GeminiRequest(
            contents = listOf(Content(listOf(Part(text = prompt)))),
            generationConfig = GenerationConfig("application/json", schema)
        )
        return call { service.generateContent(request) }
            ?.candidates?.firstOrNull()?.content?.parts?.mapNotNull { it.text }?.joinToString("")
            ?.takeIf { it.isNotBlank() }
            ?: throw AskException("Gemini no devolvió respuesta. Intenta de nuevo.")
    }
}

/** Hace la petición y traduce los errores de red a mensajes para el usuario. */
private suspend fun <T> call(request: suspend () -> Response<T>): T? {
    val response = try {
        request()
    } catch (e: IOException) {
        throw AskException(GeminiErrors.NO_CONNECTION)
    } catch (e: JsonParseException) {
        throw AskException("Gemini devolvió una respuesta que no se pudo leer. Intenta de nuevo.")
    }
    if (!response.isSuccessful) throw AskException(GeminiErrors.message(response.code()))
    return response.body()
}
