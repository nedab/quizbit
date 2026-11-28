package com.example.android_app_test_v1.ui

import app.cash.turbine.test
import com.example.android_app_test_v1.data.DarkMode
import com.example.android_app_test_v1.data.SettingsRepository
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

        val vm = SettingsViewModel(repo, testDispatcher)

        vm.uiState.test {
            assertEquals(SettingsUiState(darkMode = DarkMode.SYSTEM), awaitItem()) // Initialwert
            assertEquals(SettingsUiState(darkMode = DarkMode.DARK), awaitItem())   // kommt aus dem DataStore-Flow
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `setDarkMode schreibt das Setting ins Repository`() = runTest(testDispatcher) {
        val repo = mockk<SettingsRepository>(relaxed = true)
        every { repo.darkMode } returns flowOf(DarkMode.SYSTEM)
        every { repo.reminderEnabled } returns flowOf(false)

        val vm = SettingsViewModel(repo, testDispatcher)
        vm.setDarkMode(DarkMode.LIGHT)
        advanceUntilIdle()

        coVerify { repo.setDarkMode(DarkMode.LIGHT) }
    }
}
