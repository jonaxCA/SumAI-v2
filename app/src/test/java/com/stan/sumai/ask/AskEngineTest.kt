package com.stan.sumai.ask

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.stan.sumai.data.AppDatabase
import com.stan.sumai.data.NoteEntity
import com.stan.sumai.data.OcrStatus
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/** Recorre indexar → buscar → responder con una base en memoria y Gemini simulado. */
@RunWith(AndroidJUnit4::class)
class AskEngineTest {

    private lateinit var db: AppDatabase

    /** Vector según el tema del texto; guarda lo que se le pidió. */
    private class FakeEmbedder(override val id: String = "falso@2") : Embedder {
        val calls = mutableListOf<List<String>>()
        var failAtCall = -1
        override suspend fun embed(texts: List<String>): List<FloatArray> {
            calls += texts
            if (calls.size == failAtCall) throw AskException("Sin conexión")
            return texts.map { if ("energía" in it || "ATP" in it) floatArrayOf(1f, 0f) else floatArrayOf(0f, 1f) }
        }
        fun documents() = calls.flatten().filter { it.startsWith("title:") }
    }

    private val embedder = FakeEmbedder()
    private var lastPrompt = ""
    private var reply = """{"answered":true,"parts":[{"text":"La mitocondria.","citations":[{"source":1,"quote":"mitocondria produce ATP"}]}]}"""

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).allowMainThreadQueries().build()
    }

    @After
    fun tearDown() = db.close()

    private fun engine(e: Embedder = embedder) =
        AskEngine(db.noteDao(), db.noteChunkDao(), e) { prompt, _ -> lastPrompt = prompt; reply }

    private suspend fun note(title: String, content: String, ocr: String? = null) =
        db.noteDao().insert(NoteEntity(title = title, content = content, ocrStatus = ocr))

    @Test
    fun `responde con la cita del apunte mas cercano`() = runBlocking {
        note("Historia", "La independencia inició en 1810.")
        val cell = note("Célula", "La mitocondria produce ATP.")
        val stages = mutableListOf<AskStage>()

        val answer = engine().ask("¿Quién genera energía?") { stages += it }!!

        assertEquals(Citation(cell, "Célula", "mitocondria produce ATP"), answer.citations.single())
        assertTrue("[Fragmento 1] Apunte: Célula" in lastPrompt)
        assertEquals(
            listOf(AskStage.Indexing(0, 2), AskStage.Indexing(2, 2), AskStage.Searching, AskStage.Answering), stages
        )
    }

    @Test
    fun `solo vuelve a indexar lo nuevo o editado`() = runBlocking {
        val a = note("A", "Texto de A.")
        note("B", "Texto de B.")
        engine().ask("¿energía?")
        assertEquals(2, embedder.documents().size)

        // Guardar un resumen no cambia el texto: nada que indexar.
        db.noteDao().updateSummary(a, "• resumen")
        engine().ask("¿energía?")
        assertEquals(2, embedder.documents().size)

        db.noteDao().update(db.noteDao().getNoteById(a)!!.copy(content = "Texto nuevo de A."))
        engine().ask("¿energía?")
        assertEquals(3, embedder.documents().size)
        assertEquals("title: A | text: Texto nuevo de A.", embedder.documents().last())
        assertEquals(2, db.noteChunkDao().allChunks().size)

        // Otro modelo de embeddings: los vectores viejos no sirven.
        val other = FakeEmbedder(id = "otro@2")
        engine(other).ask("¿energía?")
        assertEquals(2, other.documents().size)
    }

    @Test
    fun `si falla a la mitad no repite lo ya indexado`() = runBlocking {
        val long = (1..NoteIndexer.BATCH).joinToString("\n") { "Línea $it " + "x".repeat(Chunker.TARGET) }
        note("Larga", long)
        note("Corta", "Texto corto.")
        embedder.failAtCall = 2
        try {
            engine().ask("¿energía?")
            fail("Esperaba AskException")
        } catch (e: AskException) {
            assertEquals("Sin conexión", e.message)
        }
        assertEquals(1, db.noteChunkDao().indexedNotes().size)

        embedder.calls.clear()
        embedder.failAtCall = -1
        engine().ask("¿energía?")
        assertEquals(listOf("title: Corta | text: Texto corto."), embedder.documents())
    }

    @Test
    fun `omite notas vacias o con OCR en curso y avisa si no hay ninguna`() = runBlocking {
        note("Vacía", "  ")
        note("Escaneo", "a medias", ocr = OcrStatus.PROCESSING)
        try {
            engine().ask("¿algo?")
            fail("Esperaba AskException")
        } catch (e: AskException) {
            assertEquals(AskEngine.ERROR_NO_NOTES, e.message)
        }
        assertTrue(embedder.calls.isEmpty())
    }

    @Test
    fun `una nota borrada deja de aparecer y su indice se borra`() = runBlocking {
        val cell = note("Célula", "La mitocondria produce ATP.")
        note("Historia", "La independencia inició en 1810.")
        engine().ask("¿energía?")

        db.noteDao().delete(db.noteDao().getNoteById(cell)!!)
        reply = """{"answered":false,"parts":[]}"""

        assertNull(engine().ask("¿energía?"))
        assertTrue("Célula" !in lastPrompt)
        assertEquals(1, db.noteChunkDao().allChunks().size)
        // Terminar de indexar una nota que se borró mientras tanto no falla ni guarda nada.
        db.noteChunkDao().replaceForNote(cell, db.noteChunkDao().allChunks())
        assertEquals(1, db.noteChunkDao().allChunks().size)
    }
}
