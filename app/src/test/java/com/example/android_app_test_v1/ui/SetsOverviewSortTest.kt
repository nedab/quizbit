package com.nedab.quizbit.ui

import com.nedab.quizbit.data.SetWithCount
import org.junit.Assert.assertEquals
import org.junit.Test

class SetsOverviewSortTest {

    private fun set(id: String, name: String, created: Long, used: Long) =
        SetWithCount(id, name, "x.csv", created, null, 5, used)

    private val sets = listOf(
        set("1", "Zebra", 100, 0),
        set("2", "Apfel", 300, 500),
        set("3", "Mitte", 200, 900),
    )

    @Test
    fun `sortierung name`() {
        assertEquals(listOf("2", "3", "1"), SetsOverviewViewModel.sortSets(sets, SetsSortMode.NAME).map { it.id })
    }

    @Test
    fun `sortierung erstellt neueste zuerst`() {
        assertEquals(listOf("2", "3", "1"), SetsOverviewViewModel.sortSets(sets, SetsSortMode.CREATED).map { it.id })
    }

    @Test
    fun `sortierung zuletzt genutzt neueste zuerst`() {
        assertEquals(listOf("3", "2", "1"), SetsOverviewViewModel.sortSets(sets, SetsSortMode.LAST_USED).map { it.id })
    }
}
