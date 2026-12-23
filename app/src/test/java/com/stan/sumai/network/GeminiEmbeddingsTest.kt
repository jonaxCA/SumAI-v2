package com.stan.sumai.network

import com.google.gson.Gson
import com.google.gson.JsonParser
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Test

class GeminiEmbeddingsTest {

    @Test
    fun `la peticion por lote tiene el formato de la API`() {
        val request = BatchEmbedRequest(listOf(EmbedRequest("models/m", Content(listOf(Part(text = "hola"))), 768)))
        assertEquals(
            JsonParser.parseString(
                """{"requests":[{"model":"models/m","content":{"parts":[{"text":"hola"}]},"outputDimensionality":768}]}"""
            ),
            Gson().toJsonTree(request)
        )
    }

    @Test
    fun `lee los vectores de la respuesta`() {
        val response = Gson().fromJson("""{"embeddings":[{"values":[0.5,-1]}]}""", BatchEmbedResponse::class.java)
        assertArrayEquals(floatArrayOf(0.5f, -1f), response.embeddings!!.single().values, 0f)
    }
}
