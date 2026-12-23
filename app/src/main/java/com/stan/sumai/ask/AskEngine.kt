package com.stan.sumai.ask

import com.stan.sumai.data.NoteChunkDao
import com.stan.sumai.data.NoteDao

/** Genera texto JSON que cumple [schema] a partir de un prompt. */
fun interface JsonGenerator {
    suspend fun generate(prompt: String, schema: Map<String, Any>): String
}

/** En qué va la pregunta, para mostrarlo en pantalla. */
sealed interface AskStage {
    data class Indexing(val done: Int, val total: Int) : AskStage
    data object Searching : AskStage
    data object Answering : AskStage
}

/**
 * Responde preguntas sobre los apuntes: pone al día el índice, busca los
 * fragmentos más cercanos en el teléfono y pide a Gemini una respuesta que
 * los cite. No depende de Android ni de la red (AskEngineTest usa falsos).
 */
class AskEngine(
    private val noteDao: NoteDao,
    private val chunkDao: NoteChunkDao,
    private val embedder: Embedder,
    private val generator: JsonGenerator,
) {

    companion object {
        /** Fragmentos que se mandan a Gemini en cada pregunta. */
        const val TOP_FRAGMENTS = 6
        const val ERROR_NO_NOTES = "Aún no tienes apuntes con texto. Crea o escanea uno para empezar a preguntar."
    }

    private val indexer = NoteIndexer(chunkDao, embedder)

    /** Respuesta con citas comprobadas, o null si no está en los apuntes. */
    suspend fun ask(question: String, onStage: (AskStage) -> Unit = {}): Answer? {
        // Una sola lectura: índice, búsqueda y citas usan la misma versión de las notas.
        val notes = noteDao.getNotesOnce().filter { it.content.isNotBlank() && !it.isProcessingOcr }
        if (notes.isEmpty()) throw AskException(ERROR_NO_NOTES)

        indexer.sync(notes) { done, total -> onStage(AskStage.Indexing(done, total)) }

        onStage(AskStage.Searching)
        val current = notes.associateBy { it.id }
        val hashes = notes.associate { it.id to indexer.hash(it) }
        val fragments = chunkDao.allChunks().mapNotNull { chunk ->
            val note = current[chunk.noteId]?.takeIf { hashes[it.id] == chunk.sourceHash } ?: return@mapNotNull null
            Fragment(note.id, note.title, note.content.substring(chunk.start, chunk.end), Vectors.fromBytes(chunk.embedding))
        }
        val vector = embedder.embed(listOf(AskContent.queryText(question))).single()
        val best = HybridSearch.search(question, vector, fragments, TOP_FRAGMENTS)

        onStage(AskStage.Answering)
        return AskContent.parse(generator.generate(AskContent.prompt(question, best), AskContent.schema), best)
    }
}
