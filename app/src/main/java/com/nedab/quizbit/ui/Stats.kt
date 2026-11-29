package com.nedab.quizbit.ui

import java.util.Calendar

/**
 * Statistics helpers (pure functions, unit-testable).
 * Day bucketing uses Calendar (minSdk 24 has no java.time).
 */

/** One bar of the "answers per day" chart. [label] = e.g. "Mo 23.", [count] = answers that day. */
data class DayBar(val label: String, val count: Int)

/**
 * Buckets answer timestamps (ms) into the last [days] days (today last).
 * Returns exactly [days] bars, oldest first, so the chart never jumps.
 */
fun answersPerDay(timestampsMs: List<Long>, days: Int = 14, nowMs: Long = System.currentTimeMillis()): List<DayBar> {
    val cal = Calendar.getInstance()
    fun dayKey(ms: Long): Int {
        cal.timeInMillis = ms
        return cal.get(Calendar.YEAR) * 1000 + cal.get(Calendar.DAY_OF_YEAR)
    }
    val todayKey = dayKey(nowMs)
    val counts = IntArray(days)
    for (t in timestampsMs) {
        val idx = todayKey - dayKey(t)
        if (idx in 0 until days) counts[days - 1 - idx]++
    }
    val dayNames = arrayOf("So", "Mo", "Di", "Mi", "Do", "Fr", "Sa")
    return (0 until days).map { i ->
        cal.timeInMillis = nowMs
        cal.add(Calendar.DAY_OF_YEAR, i - (days - 1))
        val label = dayNames[cal.get(Calendar.DAY_OF_WEEK) - 1] + " " + cal.get(Calendar.DAY_OF_MONTH) + "."
        DayBar(label, counts[i])
    }
}
