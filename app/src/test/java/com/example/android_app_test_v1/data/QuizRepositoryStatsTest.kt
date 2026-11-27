package com.example.android_app_test_v1.data

import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Test
// MAX_LEVEL kommt aus dem data-Paket (gleicher Package)

/**
 * Tests für die Statistik: recordAnswer muss Antwortzeit (ms) und
 * Richtig-Boost (1/0) zusammen mit dem neuen Level an das DAO übergeben.
 */
class QuizRepositoryStatsTest {

    private val dao = mockk<QuizDao>(relaxed = true)
    private val settings = mockk<SettingsRepository>(relaxed = true)
    private val repo = QuizRepository(dao, settings)

    @Test
    fun `recordAnswer richtig erhoeht Level und Boost und uebernimmt die Dauer`() = runTest {
        coEvery { dao.getLevelState("q1") } returns LevelStateEntity(questionId = "q1", level = 1)

        repo.recordAnswer("q1", correct = true, durationMs = 1_500L)

        coVerify { dao.recordAnswer("q1", newLevel = 2, correct = true, correctBoost = 1, durationMs = 1_500L) }
    }

    @Test
    fun `recordAnswer falsch faellt auf L0 zurueck ohne Boost mit Dauer`() = runTest {
        coEvery { dao.getLevelState("q1") } returns LevelStateEntity(questionId = "q1", level = 3)

        repo.recordAnswer("q1", correct = false, durationMs = 900L)

        coVerify { dao.recordAnswer("q1", newLevel = 0, correct = false, correctBoost = 0, durationMs = 900L) }
    }

    @Test
    fun `streak zaehlt nur wenn frage noch nicht auf L4 sitzt`() = runTest {
        coEvery { dao.getLevelState("qLern") } returns LevelStateEntity(questionId = "qLern", level = 2)
        coEvery { dao.getLevelState("qFertig") } returns LevelStateEntity(questionId = "qFertig", level = MAX_LEVEL)

        repo.recordAnswer("qLern", correct = true, durationMs = 1_000L)
        repo.recordAnswer("qFertig", correct = true, durationMs = 500L)

        coVerify { settings.markStudied(learnedSomething = true) }  // L2 -> zaehlt
        coVerify { settings.markStudied(learnedSomething = false) } // L4 -> farm-Schutz
    }
}
