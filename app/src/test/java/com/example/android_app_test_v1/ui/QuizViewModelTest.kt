package com.nedab.quizbit.ui

import app.cash.turbine.test
import com.nedab.quizbit.data.QuizRepository
import com.nedab.quizbit.data.SettingsRepository
import com.nedab.quizbit.model.Question
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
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
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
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
        coEvery { repo.startRound("s1", any()) } returns listOf(frage)
        coEvery { repo.observeLevelDistribution(any()) } returns flowOf(emptyList())

        val vm = QuizViewModel(repo, mockk<SettingsRepository>(relaxed = true).also { every { it.roundSize } returns flowOf(10) }, testDispatcher, clock)
        vm.startRound("s1")
        advanceUntilIdle()

        jetzt = 4_600L // 3,6 s später tippt der Nutzer die richtige Antwort (Index nach Shuffle ermitteln)
        vm.answer(vm.uiState.value.question!!.correctIndex)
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
        coEvery { repo.startRound("s1", any()) } returns fragen
        coEvery { repo.observeLevelDistribution(any()) } returns flowOf(emptyList())

        val vm = QuizViewModel(repo, mockk<SettingsRepository>(relaxed = true).also { every { it.roundSize } returns flowOf(10) }, testDispatcher, clock)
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

    @Test
    fun `self-check fast richtig zaehlt als richtig aber extra im fastCount`() = runTest(testDispatcher) {
        var jetzt = 0L
        val clock: () -> Long = { jetzt }
        val repo = mockk<QuizRepository>(relaxed = true)
        val frage = Question(id = "q1", text = "Hauptstadt?", options = listOf("Berlin", "Paris"), correctIndex = 0)
        coEvery { repo.startRound("s1", any()) } returns listOf(frage)
        coEvery { repo.observeLevelDistribution(any()) } returns flowOf(emptyList())

        val vm = QuizViewModel(repo, mockk<SettingsRepository>(relaxed = true).also { every { it.roundSize } returns flowOf(10) }, testDispatcher, clock)
        vm.startRound("s1", selfCheck = true)
        advanceUntilIdle()

        vm.uiState.test {
            var state = awaitItem() // initial
            assertTrue(state.selfCheck)
            assertFalse(state.revealed)
            vm.reveal()
            state = awaitItem()
            assertTrue(state.revealed)
            assertNull(state.selected) // noch nicht bewertet
            vm.gradeSelf(correct = false, almost = true)
            advanceUntilIdle()
            state = awaitItem()
            assertEquals(state.question!!.correctIndex, state.selected) // richtige Option wird angezeigt (nach Shuffle)
            assertTrue(state.gradedAlmost)
            assertEquals(1, state.fastCount)
            assertEquals(1, state.correctCount) // fast zaehlt fürs Level
            cancelAndIgnoreRemainingEvents()
        }
        coVerify { repo.recordAnswer("q1", true, any()) }
    }

    @Test
    fun `self-check falsch setzt zurueck auf L0 im Repository`() = runTest(testDispatcher) {
        val clock: () -> Long = { 0L }
        val repo = mockk<QuizRepository>(relaxed = true)
        val frage = Question(id = "q1", text = "2+2?", options = listOf("3", "4"), correctIndex = 1)
        coEvery { repo.startRound("s1", any()) } returns listOf(frage)
        coEvery { repo.observeLevelDistribution(any()) } returns flowOf(emptyList())

        val vm = QuizViewModel(repo, mockk<SettingsRepository>(relaxed = true).also { every { it.roundSize } returns flowOf(10) }, testDispatcher, clock)
        vm.startRound("s1", selfCheck = true)
        advanceUntilIdle()
        vm.reveal()
        vm.gradeSelf(correct = false)
        advanceUntilIdle()

        coVerify { repo.recordAnswer("q1", false, any()) }
        assertEquals(0, vm.uiState.value.correctCount)
        assertEquals(0, vm.uiState.value.fastCount)
    }

    @Test
    fun `startRound mischt die Optionen aber die richtige Antwort bleibt korrekt`() = runTest(testDispatcher) {
        val clock: () -> Long = { 0L }
        val repo = mockk<QuizRepository>(relaxed = true)
        val frage = Question(id = "q1", text = "2+2?", options = listOf("3", "4", "5"), correctIndex = 1)
        coEvery { repo.startRound("s1", any()) } returns listOf(frage)
        coEvery { repo.observeLevelDistribution(any()) } returns flowOf(emptyList())

        val vm = QuizViewModel(repo, mockk<SettingsRepository>(relaxed = true).also { every { it.roundSize } returns flowOf(10) }, testDispatcher, clock)
        vm.startRound("s1")
        advanceUntilIdle()

        val shown = vm.uiState.value.question!!
        // Optionen sind eine Permutation der Original-Optionen …
        assertEquals(frage.options.toSortedSet(), shown.options.toSortedSet())
        // … und correctIndex zeigt weiter auf "4"
        assertEquals("4", shown.correctAnswer)
    }

    @Test
    fun `runde endet zuverlaessig nach der letzten Frage (kein Endlos-Loop)`() = runTest(testDispatcher) {
        val clock: () -> Long = { 0L }
        val repo = mockk<QuizRepository>(relaxed = true)
        val fragen = (1..10).map { Question(id = "q$it", text = "F$it?", options = listOf("a", "b"), correctIndex = 0) }
        coEvery { repo.startRound("s1", any(), any()) } returns fragen
        coEvery { repo.observeLevelDistribution(any()) } returns flowOf(emptyList())

        val vm = QuizViewModel(repo, mockk<SettingsRepository>(relaxed = true).also { every { it.roundSize } returns flowOf(10) }, testDispatcher, clock)
        vm.startRound("s1")
        advanceUntilIdle()
        assertEquals(10, vm.uiState.value.total)

        repeat(10) { i ->
            assertFalse("Loop bei Frage ${i + 1}", vm.uiState.value.finished)
            vm.answer(vm.uiState.value.question!!.correctIndex) // richtig beantworten
            vm.next()
            advanceUntilIdle()
        }
        assertTrue("Runde muss nach Frage 10 beendet sein", vm.uiState.value.finished)
        vm.next() // Doppel-Tap schadet nicht
        assertTrue(vm.uiState.value.finished)
    }

    @Test
    fun `abgebrochene runde wird NICHT gewertet (kein recordRoundScore)`() = runTest(testDispatcher) {
        val clock: () -> Long = { 0L }
        val repo = mockk<QuizRepository>(relaxed = true)
        val settings = mockk<com.nedab.quizbit.data.SettingsRepository>(relaxed = true)
        every { settings.roundSize } returns flowOf(10)
        every { settings.roundProgress } returns kotlinx.coroutines.flow.flowOf(null)
        coEvery { repo.startRound("s1", any(), any()) } returns listOf(
            Question(id = "q1", text = "a?", options = listOf("1", "2"), correctIndex = 0),
            Question(id = "q2", text = "b?", options = listOf("1", "2"), correctIndex = 1),
        )
        coEvery { repo.observeLevelDistribution(any()) } returns flowOf(emptyList())

        val vm = QuizViewModel(repo, settings, testDispatcher, clock)
        vm.startRound("s1")
        advanceUntilIdle()
        vm.answer(0)          // eine Frage beantwortet …
        advanceUntilIdle()
        // … und dann ABGEBROCHEN (kein next() bis zum Ende, kein finished) -> keine Wertung
        coVerify(exactly = 0) { repo.recordRoundScore(any(), any(), any(), any()) }
    }

    @Test
    fun `savedRound json roundtrip`() {
        val r = SavedRound("s1", "Set: Mit Quote\"", false, true, listOf("a", "b"), 3, 2, 4, 9000)
        val back = SavedRound.fromJson(r.toJson())!!
        assertEquals(r.setId, back.setId)
        assertEquals(r.setName, back.setName)
        assertEquals(r.queueIds, back.queueIds)
        assertEquals(r.index, back.index)
        assertEquals(r.totalMs, back.totalMs)
    }
}
