package com.nedab.quizbit.data

import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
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

        coVerify { dao.recordAnswer("q1", newLevel = 2, correct = true, correctBoost = 1, durationMs = 1_500L, answeredAt = any()) }
    }

    @Test
    fun `recordAnswer falsch faellt auf L0 zurueck ohne Boost mit Dauer`() = runTest {
        coEvery { dao.getLevelState("q1") } returns LevelStateEntity(questionId = "q1", level = 3)

        repo.recordAnswer("q1", correct = false, durationMs = 900L)

        coVerify { dao.recordAnswer("q1", newLevel = 0, correct = false, correctBoost = 0, durationMs = 900L, answeredAt = any()) }
    }

    @Test
    fun `startRound onlyDue filtert auf faellige Level L0 bis L1`() = runTest {
        coEvery { dao.getQuestionsOfSet("s1") } returns listOf(
            QuestionEntity("qNeu", "s1", "neu?", listOf("a", "b"), 0),
            QuestionEntity("qSitzt", "s1", "sitzt?", listOf("a", "b"), 0),
        )
        coEvery { dao.getLevelState("qNeu") } returns LevelStateEntity("qNeu", level = 0)
        coEvery { dao.getLevelState("qSitta") } returns null
        coEvery { dao.getLevelState("qSitzt") } returns LevelStateEntity("qSitzt", level = 3)

        val alle = repo.startRound("s1", onlyDue = false)
        val faellig = repo.startRound("s1", onlyDue = true)

        assertEquals(ROUND_SIZE, alle.size) // Rotation füllt auf Rundengröße auf
        assertEquals(ROUND_SIZE, faellig.size) // fällig = nur qNeu, rotiert auf Rundengröße
        assertEquals(setOf("qNeu"), faellig.map { it.id }.toSet())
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
