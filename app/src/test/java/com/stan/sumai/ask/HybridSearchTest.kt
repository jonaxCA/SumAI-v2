package com.stan.sumai.ask

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class HybridSearchTest {

    private fun fragment(title: String, text: String, vararg v: Float) = Fragment(1, title, text, Vectors.normalize(v))

    @Test
    fun `los vectores sobreviven a guardarse como bytes`() {
        val v = floatArrayOf(0.25f, -1f, 3.5e-7f)
        assertArrayEquals(v, Vectors.fromBytes(Vectors.toBytes(v)), 0f)
        assertEquals(12, Vectors.toBytes(v).size)
        assertEquals(1f, Vectors.dot(Vectors.normalize(v), Vectors.normalize(v)), 1e-6f)
        assertArrayEquals(floatArrayOf(0f, 0f), Vectors.normalize(floatArrayOf(0f, 0f)), 0f)
    }

    @Test
    fun `por significado encuentra un fragmento sin palabras en comun`() {
        val far = fragment("Historia", "La independencia inició en 1810.", 0f, 1f)
        val near = fragment("Biología", "La mitocondria produce ATP.", 1f, 0.1f)
        val result = HybridSearch.search("¿Quién genera energía celular?", floatArrayOf(1f, 0f), listOf(far, near), 1)
        assertEquals(near, result.single())
    }

    @Test
    fun `una sigla exacta gana cuando el significado empata`() {
        val other = fragment("Redes", "El protocolo de transporte confirma cada segmento.", 1f, 0f)
        val exact = fragment("Redes", "UDP no confirma la entrega.", 1f, 0f)
        val result = HybridSearch.search("¿Qué hace udp?", floatArrayOf(1f, 0f), listOf(other, exact), 2)
        assertEquals(listOf(exact, other), result)
    }

    @Test
    fun `BM25 ignora acentos y palabras vacias`() {
        val scores = HybridSearch.bm25("¿Qué es la CÉLULA?", listOf("la celula eucariota", "que es la vida", ""))
        assertTrue(scores[0] > 0)
        assertEquals(0.0, scores[1], 0.0)
        assertEquals(0.0, scores[2], 0.0)
        assertEquals(listOf(0.0), HybridSearch.bm25("¿Qué es?", listOf("que es")))
    }
}
