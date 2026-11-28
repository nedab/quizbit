package com.example.android_app_test_v1.data

import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class SetEditorAndSortTest {

    private val dao = mockk<QuizDao>(relaxed = true)
    private val settings = mockk<SettingsRepository>(relaxed = true)
    private val repo = QuizRepository(dao, settings)

    @Test
    fun `saveEditedSet legt neues Set mit L0 an`() = runTest {
        coEvery { dao.getSet(any()) } returns null
        val fragen = listOf(ParsedQuestion("2+2?", listOf("3", "4"), 1))
        val id = repo.saveEditedSet(null, "Test", fragen)
        coVerify {
            dao.importSetWithLevels(
                match { it.name == "Test" && it.sourceFileName == "editor" },
                match { qs -> qs.size == 1 && qs[0].setId == id },
                match { levels -> levels.all { it.level == NEW_LEVEL } },
            )
        }
    }

    @Test
    fun `saveEditedSet behaelt Level pro gleichem Fragetext`() = runTest {
        coEvery { dao.getSet("s1") } returns QuestionSetEntity("s1", "Alt", "editor", 0L)
        coEvery { dao.getQuestionsOfSet("s1") } returns listOf(
            QuestionEntity("q1", "s1", "alt?", listOf("a", "b"), 0),
        )
        coEvery { dao.getLevelState("q1") } returns LevelStateEntity("q1", level = 3)

        repo.saveEditedSet("s1", "Neu", listOf(ParsedQuestion("alt?", listOf("a", "b"), 0), ParsedQuestion("neu?", listOf("x", "y"), 0)))

        coVerify {
            dao.deleteQuestionsOfSetTransaction(
                "s1",
                match { qs -> qs.size == 2 },
                match { old -> old["alt?"] == 3 }, // L3 bleibt erhalten
            )
        }
    }
}
