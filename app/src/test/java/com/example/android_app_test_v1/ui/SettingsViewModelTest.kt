package com.nedab.quizbit.ui

import app.cash.turbine.test
import com.nedab.quizbit.data.DarkMode
import com.nedab.quizbit.data.QuizRepository
import com.nedab.quizbit.data.SettingsRepository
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
import org.junit.Before
import org.junit.Test

/**
 * ViewModel-Test: Dark Mode wird reaktiv aus dem Repository gelesen,
 * setDarkMode schreibt zurück (MockK + Turbine + virtueller Main-Dispatcher).
 */
@OptIn(ExperimentalCoroutinesApi::class)
class SettingsViewModelTest {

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
    fun `init liest den Dark Mode reaktiv aus dem Repository`() = runTest(testDispatcher) {
        val repo = mockk<SettingsRepository>()
        every { repo.darkMode } returns flowOf(DarkMode.DARK)
        every { repo.reminderEnabled } returns flowOf(false)
        every { repo.reminderHour } returns flowOf(20)
        every { repo.colorScheme } returns flowOf("amber")
        every { repo.onlineSetsConsent } returns flowOf(false)
        every { repo.roundSize } returns flowOf(10)
        every { repo.streak } returns flowOf(3)
        val quizRepo = mockk<QuizRepository>()
        every { quizRepo.observeSetsWithCounts() } returns flowOf(emptyList())
        every { quizRepo.observeTotalAnswered() } returns flowOf(0)
        every { quizRepo.observeMasteredSetCount() } returns flowOf(0)

        val vm = SettingsViewModel(repo, quizRepo, testDispatcher)

        vm.uiState.test {
            val initial = awaitItem() // Initialwert
            assertEquals(DarkMode.SYSTEM, initial.darkMode)
            val fromStore = awaitItem() // kommt aus dem DataStore-Flow
            assertEquals(DarkMode.DARK, fromStore.darkMode)
            assertEquals(20, fromStore.reminderHour)
            assertEquals(5, fromStore.badges.size) // alle Badges vorhanden, noch keins verdient
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `setDarkMode schreibt das Setting ins Repository`() = runTest(testDispatcher) {
        val repo = mockk<SettingsRepository>(relaxed = true)
        every { repo.darkMode } returns flowOf(DarkMode.SYSTEM)
        every { repo.reminderEnabled } returns flowOf(false)
        every { repo.reminderHour } returns flowOf(18)
        every { repo.colorScheme } returns flowOf("amber")
        every { repo.onlineSetsConsent } returns flowOf(false)
        every { repo.roundSize } returns flowOf(10)
        every { repo.streak } returns flowOf(0)
        val quizRepo = mockk<QuizRepository>(relaxed = true)
        every { quizRepo.observeSetsWithCounts() } returns flowOf(emptyList())
        every { quizRepo.observeTotalAnswered() } returns flowOf(0)
        every { quizRepo.observeMasteredSetCount() } returns flowOf(0)

        val vm = SettingsViewModel(repo, quizRepo, testDispatcher)
        vm.setDarkMode(DarkMode.LIGHT)
        advanceUntilIdle()

        coVerify { repo.setDarkMode(DarkMode.LIGHT) }
    }

    @Test
    fun `setReminderHour schreibt die Uhrzeit ins Repository`() = runTest(testDispatcher) {
        val repo = mockk<SettingsRepository>(relaxed = true)
        every { repo.darkMode } returns flowOf(DarkMode.SYSTEM)
        every { repo.reminderEnabled } returns flowOf(true)
        every { repo.reminderHour } returns flowOf(18)
        every { repo.colorScheme } returns flowOf("amber")
        every { repo.onlineSetsConsent } returns flowOf(false)
        every { repo.roundSize } returns flowOf(10)
        every { repo.streak } returns flowOf(0)
        val quizRepo = mockk<QuizRepository>(relaxed = true)
        every { quizRepo.observeSetsWithCounts() } returns flowOf(emptyList())
        every { quizRepo.observeTotalAnswered() } returns flowOf(0)
        every { quizRepo.observeMasteredSetCount() } returns flowOf(0)

        val vm = SettingsViewModel(repo, quizRepo, testDispatcher)
        vm.setReminderHour(20)
        advanceUntilIdle()

        coVerify { repo.setReminderHour(20) }
    }
}
