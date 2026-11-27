package com.example.android_app_test_v1.ui

import app.cash.turbine.test
import com.example.android_app_test_v1.data.QuizRepository
import com.example.android_app_test_v1.model.Question
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Before
import org.junit.Test

/**
 * ViewModel-Test: die Antwortzeit wird über die injizierte Uhr gemessen
 * (Zeitstempel beim Anzeigen der Frage bis zum Tippen) und aufgezeichnet.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class QuizViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `answer misst die Antwortzeit ueber die Uhr und zeichnet sie auf`() = runTest(testDispatcher) {
        var jetzt = 1_000L
        val clock: () -> Long = { jetzt } // feste Test-Uhr
        val repo = mockk<QuizRepository>(relaxed = true)
        val frage = Question(id = "q1", text = "2+2?", options = listOf("3", "4"), correctIndex = 1)
        coEvery { repo.startRound("s1") } returns listOf(frage)
        coEvery { repo.observeLevelDistribution(any()) } returns flowOf(emptyList())

        val vm = QuizViewModel(repo, testDispatcher, clock)
        vm.startRound("s1")
        advanceUntilIdle()

        jetzt = 4_600L // 3,6 s später tippt der Nutzer die richtige Antwort
        vm.answer(1)
        advanceUntilIdle()

        coVerify { repo.recordAnswer("q1", true, 3_600L) }
        vm.uiState.test {
            val state = awaitItem()
            assertNotNull(state.question)
            assertEquals(1, state.answeredCount)
            assertEquals(3_600L, state.answeredTotalMs)
            assertEquals(3_600L, state.avgAnswerMs)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `zweite Antwort addiert die Zeiten fuer den Durchschnitt`() = runTest(testDispatcher) {
        var jetzt = 0L
        val clock: () -> Long = { jetzt }
        val repo = mockk<QuizRepository>(relaxed = true)
        val fragen = listOf(
            Question(id = "q1", text = "2+2?", options = listOf("3", "4"), correctIndex = 1),
            Question(id = "q2", text = "3+3?", options = listOf("5", "6"), correctIndex = 1),
        )
        coEvery { repo.startRound("s1") } returns fragen
        coEvery { repo.observeLevelDistribution(any()) } returns flowOf(emptyList())

        val vm = QuizViewModel(repo, testDispatcher, clock)
        vm.startRound("s1")
        advanceUntilIdle()

        jetzt = 2_000L
        vm.answer(1)      // 2 s
        vm.next()
        advanceUntilIdle()
        jetzt = 5_000L
        vm.answer(1)      // 3 s
        advanceUntilIdle()

        vm.uiState.test {
            val state = awaitItem()
            assertEquals(2, state.answeredCount)
            assertEquals(5_000L, state.answeredTotalMs)
            assertEquals(2_500L, state.avgAnswerMs)
            cancelAndIgnoreRemainingEvents()
        }
    }
}
