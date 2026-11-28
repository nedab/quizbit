package com.nedab.quizbit.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Badge-Logik: rein abgeleitet aus den Stats – hier ohne Wenns und Aber testbar. */
class BadgeTest {

    @Test
    fun `leere App hat keine Badges`() {
        val badges = computeBadges(BadgeStats())
        assertEquals(5, badges.size)
        assertTrue(badges.none { it.earned })
    }

    @Test
    fun `erstes Set schaltet first_set frei`() {
        val badges = computeBadges(BadgeStats(setCount = 1))
        assertTrue(badges.first { it.id == "first_set" }.earned)
        assertFalse(badges.first { it.id == "collector_5" }.earned)
    }

    @Test
    fun `streak 7 und 100 Antworten und gemeistertes Set`() {
        val badges = computeBadges(BadgeStats(setCount = 5, totalAnswered = 100, streak = 7, masteredSets = 1))
        assertTrue(badges.all { it.earned })
    }

    @Test
    fun `knapp darunter gibt es die jeweilige Schwelle noch nicht`() {
        val badges = computeBadges(BadgeStats(setCount = 4, totalAnswered = 99, streak = 6, masteredSets = 0))
        assertTrue(badges.first { it.id == "first_set" }.earned) // setCount >= 1
        assertFalse(badges.first { it.id == "collector_5" }.earned)
        assertFalse(badges.first { it.id == "streak_7" }.earned)
        assertFalse(badges.first { it.id == "answers_100" }.earned)
        assertFalse(badges.first { it.id == "master_set" }.earned)
    }
}
