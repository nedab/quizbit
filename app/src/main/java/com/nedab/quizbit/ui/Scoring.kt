package com.nedab.quizbit.ui

/**
 * Round scoring (user design 2026-11-29) – comparable across set sizes:
 *   score = accuracy% (0..100, correct/total) + time bonus (0..20, faster = more).
 *   time bonus = 20 − 2 × avgSeconds, floored at 0 (from 10 s avg answer on: no bonus).
 * Pure function – unit-testable. The leaderboard sums round scores per guest.
 */
fun roundScore(correct: Int, total: Int, avgAnswerMs: Long): Int {
    if (total <= 0) return 0
    val accuracy = (correct.toDouble() * 100 / total).toInt() // 0..100, set-size independent
    val bonus = (20 - (avgAnswerMs / 1000.0) * 2).toInt().coerceIn(0, 20)
    return accuracy + bonus
}
