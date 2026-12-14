package com.stan.sumai.study

import com.stan.sumai.data.FlashcardEntity
import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.TimeZone

class Sm2Test {

    private val new = Sm2State(easeFactor = 2.5, intervalDays = 0, repetitions = 0)

    @Test
    fun `bien sigue la secuencia 1, 6 y luego intervalo por facilidad`() {
        val first = Sm2.next(new, Grade.GOOD)
        assertEquals(Sm2State(2.5, 1, 1), first)
        val second = Sm2.next(first, Grade.GOOD)
        assertEquals(Sm2State(2.5, 6, 2), second)
        val third = Sm2.next(second, Grade.GOOD)
        assertEquals(15, third.intervalDays)   // 6 × 2.5
        assertEquals(3, third.repetitions)
    }

    @Test
    fun `la facilidad sube con facil y baja con dificil`() {
        assertEquals(2.6, Sm2.next(new, Grade.EASY).easeFactor, 1e-9)
        assertEquals(2.36, Sm2.next(new, Grade.HARD).easeFactor, 1e-9)
    }

    @Test
    fun `otra vez reinicia las repeticiones y la tarjeta vuelve hoy`() {
        val learned = Sm2State(2.5, 15, 3)
        val lapse = Sm2.next(learned, Grade.AGAIN)
        assertEquals(0, lapse.repetitions)
        assertEquals(0, lapse.intervalDays)
        assertEquals(1.7, lapse.easeFactor, 1e-9)
    }

    @Test
    fun `la facilidad nunca baja de 1_3`() {
        var state = new
        repeat(10) { state = Sm2.next(state, Grade.AGAIN) }
        assertEquals(Sm2.MIN_EASE, state.easeFactor, 1e-9)
    }

    @Test
    fun `con facilidad baja el intervalo igual crece al menos un dia`() {
        val hard = Sm2State(1.3, 2, 5)
        assertEquals(3, Sm2.next(hard, Grade.GOOD).intervalDays)   // round(2 × 1.3) = 3
        val tiny = Sm2State(1.3, 1, 5)
        assertEquals(2, Sm2.next(tiny, Grade.GOOD).intervalDays)   // round(1.3) = 1 → mínimo 2
    }

    @Test
    fun `la fecha de repaso sale del intervalo`() {
        val now = 1_000_000L
        val card = FlashcardEntity(noteId = 1, front = "f", back = "b", dueAt = now)
        assertEquals(now + Sm2.AGAIN_DELAY_MS, Sm2.review(card, Grade.AGAIN, now).dueAt)
        assertEquals(now + Sm2.DAY_MS, Sm2.review(card, Grade.GOOD, now).dueAt)
    }

    @Test
    fun `etiquetas de intervalo para los botones`() {
        val fresh = FlashcardEntity(noteId = 1, front = "f", back = "b")
        assertEquals("10 min", Sm2.intervalLabel(fresh, Grade.AGAIN))
        assertEquals("1 d", Sm2.intervalLabel(fresh, Grade.GOOD))
        val mature = fresh.copy(intervalDays = 15, repetitions = 2)
        assertEquals("1 mes", Sm2.intervalLabel(mature, Grade.GOOD))   // 38 días
    }

    @Test
    fun `el corte de hoy es el ultimo milisegundo del dia`() {
        val utc = TimeZone.getTimeZone("UTC")
        val morning = 1_797_242_400_000L          // 2026-12-14 10:00 UTC
        val end = 1_797_292_799_999L              // 2026-12-14 23:59:59.999 UTC
        assertEquals(end, Sm2.endOfDay(morning, utc))
        assertEquals(end, Sm2.endOfDay(end, utc))
    }
}
