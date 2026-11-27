package com.example.android_app_test_v1.data

import org.junit.Assert.assertEquals
import org.junit.Test

/** Tests für die Streak-Logik (pure Funktion nextStreak). */
class SettingsRepositoryTest {

    @Test
    fun `erster Lerntag startet Streak bei 1`() {
        assertEquals(1, SettingsRepository.nextStreak(null, "2026-331", "2026-330", 0))
    }

    @Test
    fun `gleicher Tag aendert Streak nicht`() {
        assertEquals(5, SettingsRepository.nextStreak("2026-331", "2026-331", "2026-330", 5))
    }

    @Test
    fun `gestern gelernt erhoeht Streak um 1`() {
        assertEquals(6, SettingsRepository.nextStreak("2026-330", "2026-331", "2026-330", 5))
    }

    @Test
    fun `Pause setzt Streak zurueck auf 1`() {
        assertEquals(1, SettingsRepository.nextStreak("2026-300", "2026-331", "2026-330", 5))
    }
}
