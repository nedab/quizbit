package com.nedab.quizbit.ui

import com.nedab.quizbit.data.LeaderboardRow

/**
 * Arcade-style leaderboard decoration: rank (1-based) + medal emoji for the top 3.
 * Pure function – unit-testable.
 */
data class RankedEntry(val rank: Int, val row: LeaderboardRow, val medal: String) {
    val medalOrRank: String get() = medal.ifEmpty { "#$rank" }
}

/** Ranks leaderboard rows (already sorted by points desc) with medals 🥇🥈🥉. Ties share the same rank. */
fun rankLeaderboard(rows: List<LeaderboardRow>): List<RankedEntry> {
    val medals = listOf("🥇", "🥈", "🥉")
    var lastPoints: Int? = null
    var lastRank = 0
    return rows.mapIndexed { i, row ->
        val rank = if (row.points == lastPoints) lastRank else i + 1
        lastPoints = row.points
        lastRank = rank
        RankedEntry(rank, row, medals.getOrElse(rank - 1) { "" })
    }
}
