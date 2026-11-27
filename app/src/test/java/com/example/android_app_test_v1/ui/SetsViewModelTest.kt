package com.example.android_app_test_v1.ui

import app.cash.turbine.test
import com.example.android_app_test_v1.data.CollectionWithCount
import com.example.android_app_test_v1.data.QuizRepository
import com.example.android_app_test_v1.data.SetWithCount
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/**
 * ViewModel-Test mit MockK (Repository) + Turbine (StateFlow) + virtuellem Main-Dispatcher.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class SetsViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher) // viewModelScope läuft auf Main
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `init laedt Sets und mappt auf Success`() = runTest(testDispatcher) {
        val repo = mockk<QuizRepository>()
        val sets = listOf(
            SetWithCount(id = "1", name = "Mathe 7a", sourceFileName = "mathe.csv", createdAt = 0L, collectionId = null, questionCount = 8),
            SetWithCount(id = "2", name = "Bio", sourceFileName = "bio.csv", createdAt = 1L, collectionId = "c1", questionCount = 5),
        )
        coEvery { repo.observeSetsWithCounts() } returns flowOf(sets)
        coEvery { repo.observeCollectionsWithCounts() } returns flowOf(
            listOf(CollectionWithCount("c1", "Schule", 0L, 1))
        )

        val settings = mockk<com.example.android_app_test_v1.data.SettingsRepository>()
        every { settings.streak } returns flowOf(0)
        every { settings.studiedToday } returns flowOf(false)
        val vm = SetsViewModel(repo, settings, testDispatcher)

        vm.uiState.test {
            assertEquals(SetsUiState.Loading, awaitItem())
            val state = awaitItem()
            assertTrue(state is SetsUiState.Success)
            val success = state as SetsUiState.Success
            assertEquals(2, success.sets.size)
            assertEquals("Mathe 7a", success.sets[0].name)
            assertEquals(8, success.sets[0].questionCount)
            assertEquals("Schule", success.sets[1].collectionName) // Name wird aus der Sammlung aufgelöst
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `setCollectionFilter blendet Sets anderer Sammlungen aus`() = runTest(testDispatcher) {
        val repo = mockk<QuizRepository>()
        val sets = listOf(
            SetWithCount(id = "1", name = "Mathe 7a", sourceFileName = "mathe.csv", createdAt = 0L, collectionId = null, questionCount = 8),
            SetWithCount(id = "2", name = "Bio", sourceFileName = "bio.csv", createdAt = 1L, collectionId = "c1", questionCount = 5),
        )
        coEvery { repo.observeSetsWithCounts() } returns flowOf(sets)
        coEvery { repo.observeCollectionsWithCounts() } returns flowOf(
            listOf(CollectionWithCount("c1", "Schule", 0L, 1))
        )

        val settings = mockk<com.example.android_app_test_v1.data.SettingsRepository>()
        every { settings.streak } returns flowOf(0)
        every { settings.studiedToday } returns flowOf(false)
        val vm = SetsViewModel(repo, settings, testDispatcher)

        vm.uiState.test {
            assertEquals(SetsUiState.Loading, awaitItem())
            awaitItem() // Success mit allen Sets
            vm.setCollectionFilter("c1")
            val state = awaitItem()
            assertTrue(state is SetsUiState.Success)
            val success = state as SetsUiState.Success
            assertEquals(listOf("Bio"), success.sets.map { it.name })
            assertEquals("c1", success.activeFilter)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `fehler aus dem Flow wird als Error-State gemeldet`() = runTest(testDispatcher) {
        val repo = mockk<QuizRepository>()
        coEvery { repo.observeSetsWithCounts() } returns kotlinx.coroutines.flow.flow { throw RuntimeException("DB kaputt") }
        coEvery { repo.observeCollectionsWithCounts() } returns flowOf(emptyList())

        val settings = mockk<com.example.android_app_test_v1.data.SettingsRepository>()
        every { settings.streak } returns flowOf(0)
        every { settings.studiedToday } returns flowOf(false)
        val vm = SetsViewModel(repo, settings, testDispatcher)

        vm.uiState.test {
            assertEquals(SetsUiState.Loading, awaitItem())
            val state = awaitItem()
            assertTrue(state is SetsUiState.Error)
            assertEquals("DB kaputt", (state as SetsUiState.Error).message)
            cancelAndIgnoreRemainingEvents()
        }
    }
}
