package com.stan.sumai.ask

import com.stan.sumai.ui.notes.TextMatch
import kotlin.math.ln

/** Fragmento de un apunte listo para buscar en él. */
class Fragment(val noteId: Long, val noteTitle: String, val text: String, val vector: FloatArray)

/**
 * Búsqueda híbrida, toda en el teléfono: orden por significado (coseno entre
 * embeddings) y por palabras (BM25), combinados con Reciprocal Rank Fusion.
 * El significado encuentra sinónimos y paráfrasis; las palabras, siglas,
 * nombres y fórmulas que un embedding suele confundir.
 */
object HybridSearch {

    private const val K1 = 1.2
    private const val B = 0.75
    /** Constante habitual de RRF: suaviza la ventaja de los primeros lugares. */
    private const val RRF = 60.0

    private val STOPWORDS = setOf(
        "el", "la", "los", "las", "un", "una", "unos", "unas", "de", "del", "al", "en", "y", "o", "u",
        "que", "cual", "cuales", "como", "cuando", "donde", "quien", "por", "para", "con", "sin", "se",
        "es", "son", "fue", "ser", "su", "sus", "lo", "le", "les", "mi", "mis", "me", "a", "e", "no",
        "si", "mas", "sobre", "entre", "esta", "este", "esto", "hay", "tiene", "dice", "dicen", "apuntes"
    )

    fun search(question: String, vector: FloatArray, fragments: List<Fragment>, limit: Int): List<Fragment> {
        val scores = DoubleArray(fragments.size)
        val semantic = fragments.map { Vectors.dot(vector, it.vector).toDouble() }
        val lexical = bm25(question, fragments.map { it.noteTitle + " " + it.text })

        fragments.indices.sortedByDescending { semantic[it] }
            .forEachIndexed { rank, i -> scores[i] += 1 / (RRF + rank + 1) }
        fragments.indices.filter { lexical[it] > 0 }.sortedByDescending { lexical[it] }
            .forEachIndexed { rank, i -> scores[i] += 1 / (RRF + rank + 1) }

        return fragments.indices.sortedByDescending { scores[it] }.take(limit).map { fragments[it] }
    }

    /** Puntaje BM25 de cada documento; 0 si no comparte palabras con la pregunta. */
    fun bm25(question: String, documents: List<String>): List<Double> {
        val terms = tokens(question).filter { it !in STOPWORDS }.toSet()
        if (terms.isEmpty() || documents.isEmpty()) return List(documents.size) { 0.0 }
        val docs = documents.map(::tokens)
        val average = docs.sumOf { it.size }.toDouble().coerceAtLeast(1.0) / docs.size
        val frequencies = docs.map { doc -> doc.filter { it in terms }.groupingBy { it }.eachCount() }
        val idf = terms.associateWith { term ->
            val n = frequencies.count { term in it }
            ln(1 + (docs.size - n + 0.5) / (n + 0.5))
        }
        return docs.indices.map { i ->
            frequencies[i].entries.sumOf { (term, f) ->
                idf.getValue(term) * f * (K1 + 1) / (f + K1 * (1 - B + B * docs[i].size / average))
            }
        }
    }

    /** Palabras sin acentos ni mayúsculas. */
    fun tokens(text: String): List<String> =
        TextMatch.fold(text).split(Regex("[^\\p{L}\\p{N}]+")).filter { it.isNotEmpty() }
}
