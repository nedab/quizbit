package com.nedab.quizbit.ui

import com.nedab.quizbit.data.LeaderboardRow
import org.junit.Assert.assertEquals
import org.junit.Test

/** Arcade-Rangliste: Medaillen + Rang bei Gleichstand. */
class LeaderboardTest {

    @Test
    fun `top 3 bekommen Medaillen`() {
        val rows = listOf(
            LeaderboardRow("a", "Anna", 30, 5, 100),
            LeaderboardRow("b", "Ben", 20, 4, 80),
            LeaderboardRow("c", "Clara", 10, 2, 70),
            LeaderboardRow("d", "Dan", 5, 1, 50),
        )
        val ranked = rankLeaderboard(rows)
        assertEquals("🥇", ranked[0].medal)
        assertEquals("🥈", ranked[1].medal)
        assertEquals("🥉", ranked[2].medal)
        assertEquals("#4", ranked[3].medalOrRank)
    }

    @Test
    fun `gleichstand teilt sich den rang`() {
        val rows = listOf(
            LeaderboardRow("a", "Anna", 20, 3, 90),
            LeaderboardRow("b", "Ben", 20, 3, 90),
            LeaderboardRow("c", "Clara", 10, 1, 60),
        )
        val ranked = rankLeaderboard(rows)
        assertEquals(1, ranked[0].rank)
        assertEquals(1, ranked[1].rank)
        assertEquals(3, ranked[2].rank) // nach zwei auf Platz 1 kommt Platz 3
    }
}
