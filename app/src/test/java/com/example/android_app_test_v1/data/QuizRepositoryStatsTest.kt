package com.example.android_app_test_v1.data

import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Test

/**
 * Tests für die Statistik: recordAnswer muss Antwortzeit (ms) und
 * Richtig-Boost (1/0) zusammen mit dem neuen Level an das DAO übergeben.
 */
class QuizRepositoryStatsTest {

    private val dao = mockk<QuizDao>(relaxed = true)
    private val repo = QuizRepository(dao)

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
}
