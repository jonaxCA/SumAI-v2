package com.stan.sumai.study

import com.stan.sumai.data.FlashcardEntity
import kotlin.math.max
import kotlin.math.roundToInt

/** Respuesta al repasar una tarjeta. [quality] es la calificación 0–5 de SM-2. */
enum class Grade(val quality: Int) { AGAIN(0), HARD(3), GOOD(4), EASY(5) }

/** Estado de repaso de una tarjeta. */
data class Sm2State(val easeFactor: Double, val intervalDays: Int, val repetitions: Int)

/**
 * Algoritmo SM-2 (SuperMemo 2, el que popularizó Anki).
 *
 * - Acierto (Difícil, Bien, Fácil): el intervalo pasa a 1 día, luego 6 y
 *   después se multiplica por el factor de facilidad.
 * - "Otra vez": las repeticiones vuelven a 0 y la tarjeta reaparece en
 *   [AGAIN_DELAY_MS] (en la misma sesión).
 * - El factor de facilidad se ajusta con la fórmula de SM-2 según la
 *   calificación y nunca baja de [MIN_EASE].
 *
 * Funciones puras: Sm2Test las prueba sin Android ni base de datos.
 */
object Sm2 {

    const val INITIAL_EASE = 2.5
    const val MIN_EASE = 1.3
    const val AGAIN_DELAY_MS = 10 * 60 * 1000L
    const val DAY_MS = 24 * 60 * 60 * 1000L

    fun next(state: Sm2State, grade: Grade): Sm2State {
        val q = grade.quality
        val ease = max(MIN_EASE, state.easeFactor + (0.1 - (5 - q) * (0.08 + (5 - q) * 0.02)))
        if (grade == Grade.AGAIN) return Sm2State(ease, intervalDays = 0, repetitions = 0)

        val interval = when (state.repetitions) {
            0 -> 1
            1 -> 6
            else -> max(state.intervalDays + 1, (state.intervalDays * state.easeFactor).roundToInt())
        }
        return Sm2State(ease, interval, state.repetitions + 1)
    }

    /** Cuándo toca el siguiente repaso con el estado [state] ya calculado. */
    fun dueAt(state: Sm2State, now: Long): Long =
        if (state.intervalDays == 0) now + AGAIN_DELAY_MS else now + state.intervalDays * DAY_MS

    /** Aplica una respuesta a la tarjeta: nuevo estado y nueva fecha de repaso. */
    fun review(card: FlashcardEntity, grade: Grade, now: Long): FlashcardEntity {
        val state = next(Sm2State(card.easeFactor, card.intervalDays, card.repetitions), grade)
        return card.copy(
            easeFactor = state.easeFactor,
            intervalDays = state.intervalDays,
            repetitions = state.repetitions,
            dueAt = dueAt(state, now)
        )
    }

    /**
     * Fin del día de [now] (23:59:59.999 en la zona del teléfono). "Repaso de
     * hoy" y la sesión usan este corte, así cuentan lo mismo: tarjetas nuevas,
     * las vencidas y las que "Otra vez" programó para más tarde hoy.
     */
    fun endOfDay(now: Long, zone: java.util.TimeZone = java.util.TimeZone.getDefault()): Long =
        java.util.Calendar.getInstance(zone).run {
            timeInMillis = now
            set(java.util.Calendar.HOUR_OF_DAY, 23)
            set(java.util.Calendar.MINUTE, 59)
            set(java.util.Calendar.SECOND, 59)
            set(java.util.Calendar.MILLISECOND, 999)
            timeInMillis
        }

    /** Texto corto del intervalo que daría cada botón ("10 min", "1 d", "2 mes"). */
    fun intervalLabel(card: FlashcardEntity, grade: Grade): String {
        val days = next(Sm2State(card.easeFactor, card.intervalDays, card.repetitions), grade).intervalDays
        return when {
            days == 0 -> "10 min"
            days < 30 -> "$days d"
            days < 365 -> "${(days / 30.0).roundToInt()} mes"
            else -> "${(days / 365.0).let { (it * 10).roundToInt() / 10.0 }} a"
        }
    }
}
