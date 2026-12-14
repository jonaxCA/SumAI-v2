package com.stan.sumai.ocr

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.stan.sumai.data.AppDatabase
import com.stan.sumai.data.NoteEntity
import com.stan.sumai.data.NotePageEntity
import com.stan.sumai.data.OcrEngine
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

/**
 * Prueba la lógica de OCR con reconocedores falsos y una base en memoria:
 * qué motor se usa en cada modo, qué pasa si Gemini falla y que un
 * reintento no repita páginas ya leídas.
 */
@RunWith(AndroidJUnit4::class)
class OcrProcessorTest {

    private lateinit var db: AppDatabase

    /** Reconocedor falso: devuelve lo que diga [results] para cada ruta y cuenta llamadas. */
    private class FakeRecognizer(
        private val results: Map<String, RecognizedText> = emptyMap(),
        private val failWith: OcrException? = null,
        /** Si no está vacío, solo falla en estas rutas. */
        private val failOn: Set<String> = emptySet()
    ) : PageRecognizer {
        val calls = mutableListOf<String>()
        override suspend fun recognize(imagePath: String): RecognizedText {
            calls += imagePath
            if (failWith != null && (failOn.isEmpty() || imagePath in failOn)) throw failWith
            return results[imagePath] ?: RecognizedText("", null)
        }
    }

    private val printed = RecognizedText("Texto impreso perfectamente legible en la página.", 0.95f)
    private val blurry  = RecognizedText("rn~ cl0", 0.30f)
    private val handwritten = RecognizedText("Apunte escrito a mano", null)

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
    }

    @After
    fun tearDown() = db.close()

    private suspend fun scannedNote(vararg paths: String): Long {
        val id = db.noteDao().insert(NoteEntity(title = "Escaneo", content = "", ocrStatus = OcrStatus.PENDING))
        db.notePageDao().insertAll(paths.mapIndexed { i, p -> NotePageEntity(noteId = id, pageIndex = i, imagePath = p) })
        return id
    }

    private fun processor(mlKit: PageRecognizer, gemini: PageRecognizer?) =
        OcrProcessor(db.noteDao(), db.notePageDao(), mlKit, gemini)

    @Test
    fun `automatico usa el telefono si lee bien y Gemini si no`() = runBlocking {
        val id = scannedNote("p1.jpg", "p2.jpg")
        val mlKit = FakeRecognizer(mapOf("p1.jpg" to printed, "p2.jpg" to blurry))
        val gemini = FakeRecognizer(mapOf("p2.jpg" to handwritten))

        processor(mlKit, gemini).process(id, OcrMode.AUTO)

        val pages = db.notePageDao().getPages(id)
        assertEquals(listOf(OcrEngine.ML_KIT, OcrEngine.GEMINI), pages.map { it.engine })
        assertEquals(listOf("p2.jpg"), gemini.calls)

        val note = db.noteDao().getNoteById(id)!!
        assertEquals(OcrStatus.DONE, note.ocrStatus)
        assertNull(note.ocrError)
        assertEquals(OcrText.compose(listOf(printed.text, handwritten.text)), note.content)
    }

    @Test
    fun `impreso nunca manda imagenes a Gemini`() = runBlocking {
        val id = scannedNote("p1.jpg")
        val gemini = FakeRecognizer(mapOf("p1.jpg" to handwritten))

        processor(FakeRecognizer(mapOf("p1.jpg" to blurry)), gemini).process(id, OcrMode.PRINTED)

        assertTrue(gemini.calls.isEmpty())
        assertEquals(blurry.text, db.noteDao().getNoteById(id)!!.content)
    }

    @Test
    fun `a mano usa solo Gemini`() = runBlocking {
        val id = scannedNote("p1.jpg")
        val mlKit = FakeRecognizer(mapOf("p1.jpg" to printed))

        processor(mlKit, FakeRecognizer(mapOf("p1.jpg" to handwritten))).process(id, OcrMode.HANDWRITTEN)

        assertTrue(mlKit.calls.isEmpty())
        assertEquals(OcrEngine.GEMINI, db.notePageDao().getPages(id).single().engine)
    }

    @Test
    fun `a mano sin API key falla sin reintentar`() = runBlocking {
        val id = scannedNote("p1.jpg")
        try {
            processor(FakeRecognizer(), gemini = null).process(id, OcrMode.HANDWRITTEN)
            fail("Esperaba OcrException")
        } catch (e: OcrException) {
            assertEquals(false, e.retryable)
            assertEquals(OcrProcessor.ERROR_NO_API_KEY, e.message)
        }
    }

    @Test
    fun `si Gemini falla en automatico queda el texto del telefono con aviso`() = runBlocking {
        val id = scannedNote("p1.jpg")
        val gemini = FakeRecognizer(failWith = OcrException("Sin conexión", retryable = true))

        processor(FakeRecognizer(mapOf("p1.jpg" to blurry)), gemini).process(id, OcrMode.AUTO)

        val note = db.noteDao().getNoteById(id)!!
        assertEquals(OcrStatus.DONE, note.ocrStatus)
        assertEquals(OcrProcessor.WARNING_GEMINI_FALLBACK, note.ocrError)
        assertEquals(blurry.text, note.content)
    }

    @Test
    fun `un reintento no vuelve a leer las paginas ya procesadas`() = runBlocking {
        val id = scannedNote("p1.jpg", "p2.jpg")
        val firstPageText = RecognizedText("Primera página", null)

        // Primer intento: la página 1 sale bien y la 2 falla por red.
        val flakyGemini = FakeRecognizer(
            results = mapOf("p1.jpg" to firstPageText),
            failWith = OcrException("Sin conexión", retryable = true),
            failOn = setOf("p2.jpg")
        )
        try {
            processor(FakeRecognizer(), flakyGemini).process(id, OcrMode.HANDWRITTEN)
            fail("Esperaba OcrException")
        } catch (e: OcrException) {
            assertTrue(e.retryable)
        }
        assertEquals(OcrStatus.PROCESSING, db.noteDao().getNoteById(id)!!.ocrStatus)

        // Reintento: solo se pide la página que faltaba.
        val gemini = FakeRecognizer(mapOf("p2.jpg" to handwritten))
        processor(FakeRecognizer(), gemini).process(id, OcrMode.HANDWRITTEN)

        assertEquals(listOf("p2.jpg"), gemini.calls)
        assertEquals(
            OcrText.compose(listOf(firstPageText.text, handwritten.text)),
            db.noteDao().getNoteById(id)!!.content
        )
    }
}
