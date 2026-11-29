package com.nedab.quizbit.ui

import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.Calendar

/** answersPerDay: Buckets über die letzten N Tage, heute zuletzt. */
class StatsTest {

    @Test
    fun `heute und gestern landen in die richtigen tage`() {
        val cal = Calendar.getInstance()
        val now = cal.timeInMillis
        cal.add(Calendar.DAY_OF_YEAR, -1)
        val yesterday = cal.timeInMillis
        val bars = answersPerDay(listOf(now, now, yesterday), days = 7, nowMs = now)
        assertEquals(7, bars.size)
        assertEquals(2, bars.last().count)   // heute
        assertEquals(1, bars[bars.size - 2].count) // gestern
        assertEquals(0, bars.first().count)
    }

    @Test
    fun `aelter als fenster faellt raus`() {
        val cal = Calendar.getInstance()
        val now = cal.timeInMillis
        cal.add(Calendar.DAY_OF_YEAR, -30)
        val old = cal.timeInMillis
        val bars = answersPerDay(listOf(old, now), days = 14, nowMs = now)
        assertEquals(1, bars.sumOf { it.count })
    }
}
