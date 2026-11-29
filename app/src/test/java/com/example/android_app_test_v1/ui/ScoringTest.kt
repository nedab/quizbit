package com.nedab.quizbit.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Runden-Score: setgrößen-unabhängig (Prozent) + Zeitbonus. */
class ScoringTest {

    @Test
    fun `gleiche genauigkeit gibt gleiche punkte egal wie groß das set`() {
        // 5/5 und 10/10 sind beide 100 %
        assertEquals(roundScore(5, 5, 0), roundScore(10, 10, 0))
        // 4/5 = 80 %, 8/10 = 80 %
        assertEquals(roundScore(4, 5, 0), roundScore(8, 10, 0))
    }

    @Test
    fun `zeitbonus sinkt mit der antwortzeit`() {
        assertEquals(120, roundScore(10, 10, 0))         // 100 % + voller Bonus
        assertEquals(100 + 10, roundScore(10, 10, 5_000)) // 5 s Ø: 10 Bonus
        assertEquals(100, roundScore(10, 10, 10_000))     // 10 s Ø: kein Bonus
        assertTrue(roundScore(10, 10, 60_000) <= 100)     // langsam: nur Genauigkeit
    }

    @Test
    fun `nie negativ und leer ist 0`() {
        assertEquals(0, roundScore(0, 0, 0))
        assertTrue(roundScore(0, 10, 0) >= 0)
    }
}
