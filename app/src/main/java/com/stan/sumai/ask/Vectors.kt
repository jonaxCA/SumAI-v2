package com.stan.sumai.ask

import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.sqrt

/** Operaciones con embeddings y su formato en la base (float32 little-endian). */
object Vectors {

    fun normalize(v: FloatArray): FloatArray {
        val norm = sqrt(v.sumOf { it.toDouble() * it }).toFloat()
        return if (norm == 0f) v else FloatArray(v.size) { v[it] / norm }
    }

    /** Producto punto; con vectores normalizados es la similitud coseno. */
    fun dot(a: FloatArray, b: FloatArray): Float {
        require(a.size == b.size) { "Vectores de distinto tamaño: ${a.size} y ${b.size}" }
        var sum = 0f
        for (i in a.indices) sum += a[i] * b[i]
        return sum
    }

    fun toBytes(v: FloatArray): ByteArray =
        ByteBuffer.allocate(v.size * Float.SIZE_BYTES).order(ByteOrder.LITTLE_ENDIAN)
            .apply { asFloatBuffer().put(v) }.array()

    fun fromBytes(bytes: ByteArray): FloatArray =
        FloatArray(bytes.size / Float.SIZE_BYTES)
            .also { ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN).asFloatBuffer().get(it) }
}
