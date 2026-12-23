package com.stan.sumai.ask

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ChunkerTest {

    private fun texts(content: String) = Chunker.split(content).map { it.of(content) }

    @Test
    fun `un apunte corto es un solo fragmento sin espacios sobrantes`() {
        assertEquals(listOf("Línea uno.\nLínea dos."), texts("\n  Línea uno.\nLínea dos.  \n\n"))
        assertTrue(Chunker.split("  \n \n").isEmpty())
        assertTrue(Chunker.split("").isEmpty())
    }

    @Test
    fun `los parrafos se juntan hasta el tamano objetivo`() {
        val content = (1..6).joinToString("\n\n") { "Párrafo $it. " + "x".repeat(290) + "." }
        val chunks = Chunker.split(content)
        assertEquals(3, chunks.size)
        assertTrue(chunks.all { it.length <= Chunker.TARGET })
    }

    @Test
    fun `un parrafo largo se corta al final de una oracion y no pierde texto`() {
        val content = (1..60).joinToString(" ") { "Esta es la oración número $it del párrafo." }
        val chunks = texts(content)
        assertTrue(chunks.size > 1)
        assertTrue(chunks.all { it.length <= Chunker.MAX && it.endsWith(".") })
        assertEquals(content, chunks.joinToString(" "))
    }

    @Test
    fun `texto sin espacios se corta a la fuerza sin partir un emoji`() {
        val content = "a".repeat(Chunker.MAX - 1) + "😀" + "b".repeat(500)
        val chunks = texts(content)
        assertEquals(content, chunks.joinToString(""))
        assertTrue(chunks.none { it.last().isHighSurrogate() })
    }

    @Test
    fun `un final muy corto se une al fragmento anterior`() {
        val content = "x".repeat(680) + ".\n" + "Fin."  + "\n" + "y".repeat(60)
        assertEquals(1, Chunker.split(content).size)
    }
}
