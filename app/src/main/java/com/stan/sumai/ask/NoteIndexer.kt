package com.stan.sumai.ask

import com.stan.sumai.data.NoteChunkDao
import com.stan.sumai.data.NoteChunkEntity
import com.stan.sumai.data.NoteEntity
import java.security.MessageDigest

/** Convierte textos en vectores normalizados, en el mismo orden. */
interface Embedder {
    /** Modelo y tamaño del vector: si cambia, todo se vuelve a indexar. */
    val id: String
    suspend fun embed(texts: List<String>): List<FloatArray>
}

/**
 * Mantiene al día el índice semántico. Solo calcula vectores de las notas
 * nuevas o editadas: compara el hash del texto con el que se indexó.
 */
class NoteIndexer(private val dao: NoteChunkDao, private val embedder: Embedder) {

    companion object {
        /** Textos por petición a Gemini. */
        const val BATCH = 50
        /** Se sube al cambiar cómo se dividen o se formatean los fragmentos. */
        private const val VERSION = 1
    }

    fun hash(note: NoteEntity): String =
        MessageDigest.getInstance("SHA-256")
            .digest(listOf("$VERSION", embedder.id, note.title, note.content).joinToString("\u0000").toByteArray())
            .joinToString("") { "%02x".format(it) }

    /**
     * Indexa lo que falte de [notes]. [onProgress] recibe (listas, total) solo
     * si hay algo por hacer. Guarda por grupos: si falla a la mitad, lo ya
     * calculado no se repite en el siguiente intento.
     */
    suspend fun sync(notes: List<NoteEntity>, onProgress: (Int, Int) -> Unit = { _, _ -> }) {
        val indexed = dao.indexedNotes().associate { it.noteId to it.sourceHash }
        val pending = notes.filter { indexed[it.id] != hash(it) }
            .map { it to Chunker.split(it.content) }
            .filter { (_, spans) -> spans.isNotEmpty() }
        if (pending.isEmpty()) return

        var done = 0
        onProgress(0, pending.size)
        for (group in groups(pending)) {
            val texts = group.flatMap { (note, spans) ->
                spans.map { AskContent.documentText(note.title, it.of(note.content)) }
            }
            val vectors = texts.chunked(BATCH).flatMap { embedder.embed(it) }.iterator()
            for ((note, spans) in group) {
                val sourceHash = hash(note)
                dao.replaceForNote(note.id, spans.map {
                    NoteChunkEntity(
                        noteId = note.id, start = it.start, end = it.end,
                        embedding = Vectors.toBytes(vectors.next()), sourceHash = sourceHash
                    )
                })
            }
            done += group.size
            onProgress(done, pending.size)
        }
    }

    /** Junta notas cortas en una sola petición, sin pasar de [BATCH] fragmentos por grupo. */
    private fun groups(notes: List<Pair<NoteEntity, List<TextSpan>>>): List<List<Pair<NoteEntity, List<TextSpan>>>> {
        val groups = mutableListOf<MutableList<Pair<NoteEntity, List<TextSpan>>>>()
        var size = 0
        for (item in notes) {
            if (groups.isEmpty() || size + item.second.size > BATCH) {
                groups += mutableListOf(item)
                size = item.second.size
            } else {
                groups.last() += item
                size += item.second.size
            }
        }
        return groups
    }
}
