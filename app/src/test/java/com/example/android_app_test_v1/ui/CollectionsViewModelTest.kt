package com.example.android_app_test_v1.ui

import app.cash.turbine.test
import com.example.android_app_test_v1.data.CollectionWithCount
import com.example.android_app_test_v1.data.QuizRepository
import io.mockk.coEvery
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
class CollectionsViewModelTest {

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
    fun `init laedt Sammlungen und mappt auf Success`() = runTest(testDispatcher) {
        val repo = mockk<QuizRepository>()
        val collections = listOf(
            CollectionWithCount(id = "c1", name = "Schule", createdAt = 0L, setCount = 3),
            CollectionWithCount(id = "c2", name = "Hobbys", createdAt = 1L, setCount = 0),
        )
        coEvery { repo.observeCollectionsWithCounts() } returns flowOf(collections)

        val vm = CollectionsViewModel(repo, testDispatcher)

        vm.uiState.test {
            assertEquals(CollectionsUiState.Loading, awaitItem())
            val state = awaitItem()
            assertTrue(state is CollectionsUiState.Success)
            val success = state as CollectionsUiState.Success
            assertEquals(2, success.collections.size)
            assertEquals("Schule", success.collections[0].name)
            assertEquals(3, success.collections[0].setCount)
            cancelAndIgnoreRemainingEvents()
        }
    }
}
