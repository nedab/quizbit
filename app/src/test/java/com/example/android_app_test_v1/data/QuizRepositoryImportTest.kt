package com.nedab.quizbit.data

import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Tests für den Datei-Import im Repository: Erfolg, Duplikat (Conflict),
 * ungültige Datei (Invalid) und Legacy-Migration (Kasten 3 -> L2).
 */
class QuizRepositoryImportTest {

    private val dao = mockk<QuizDao>(relaxed = true)
    private val repo = QuizRepository(dao, mockk<SettingsRepository>(relaxed = true))

    @Test
    fun `import legt Set Fragen und Level L0 an`() = runTest {
        coEvery { dao.findSetByName(any()) } returns null
        val csv = "Set;Thema;Frage;Optionen;Antwort\n\"Test\";\"Allgemein\";\"2+2?\";\"3|4\";4"

        val outcome = repo.importText(csv, "test.csv")

        assertTrue(outcome is ImportOutcome.Imported)
        assertEquals(1, (outcome as ImportOutcome.Imported).questionCount)
        coVerify {
            dao.importSetWithLevels(any(), any(), match { levels -> levels.all { it.level == NEW_LEVEL } })
        }
    }

    @Test
    fun `duplikat wird als Conflict gemeldet ohne DB Schreibzugriff`() = runTest {
        coEvery { dao.findSetByName("Test") } returns QuestionSetEntity("id1", "Test", "alt.csv", 0L)
        val csv = "Set;Thema;Frage;Optionen;Antwort\n\"Test\";-;\"2+2?\";\"3|4\";4"

        val outcome = repo.importText(csv, "neu.csv")

        assertTrue(outcome is ImportOutcome.Conflict)
        assertEquals("id1", (outcome as ImportOutcome.Conflict).existingSetId)
        coVerify(exactly = 0) { dao.importSetWithLevels(any(), any(), any()) }
    }

    @Test
    fun `ungueltige Datei wird zu Invalid ohne DB Zugriff`() = runTest {
        val outcome = repo.importText("   ", "leer.csv")
        assertTrue(outcome is ImportOutcome.Invalid)
        coVerify(exactly = 0) { dao.importSetWithLevels(any(), any(), any()) }
    }

    @Test
    fun `legacy kasten 3 wird zu L2 migriert`() = runTest {
        coEvery { dao.findSetByName(any()) } returns null
        val text = "2+2?"
        val legacyBoxes = mapOf("q${text.hashCode()}" to 3) // alter Kasten 3 -> L2

        repo.importText("Frage;Optionen;Antwort\n$text;3|4;4", "t.csv", legacyBoxes)

        coVerify {
            dao.importSetWithLevels(any(), any(), match { levels -> levels.single().level == 2 })
        }
    }

    @Test
    fun `appendToSet hängt nur neue Fragen an und überspringt Duplikate per Text`() = runTest {
        val existing = QuestionEntity("q1", "set1", "2+2?", listOf("3", "4"), 1)
        coEvery { dao.getQuestionsOfSet("set1") } returns listOf(existing)
        val csv = "Frage;Optionen;Antwort\n2+2?;3|4;4\n3+3?;5|6;6"

        val outcome = repo.appendToSet("set1", csv, "neu.csv")

        assertTrue(outcome is ImportOutcome.Imported)
        val imported = outcome as ImportOutcome.Imported
        assertEquals(1, imported.questionCount) // nur „3+3?“ ist neu
        assertTrue(imported.warnings.any { it.contains("übersprungen") })
        coVerify {
            dao.appendQuestionsToSet(
                match { fragen -> fragen.size == 1 && fragen.single().setId == "set1" && fragen.single().text == "3+3?" },
                any(),
            )
        }
    }

    @Test
    fun `appendToSet mit nur Duplikaten hängt nichts an`() = runTest {
        val existing = QuestionEntity("q1", "set1", "2+2?", listOf("3", "4"), 1)
        coEvery { dao.getQuestionsOfSet("set1") } returns listOf(existing)

        val outcome = repo.appendToSet("set1", "Frage;Optionen;Antwort\n2+2?;3|4;4", "neu.csv")

        assertTrue(outcome is ImportOutcome.Imported)
        assertEquals(0, (outcome as ImportOutcome.Imported).questionCount)
        coVerify(exactly = 0) { dao.appendQuestionsToSet(any(), any()) }
    }

    @Test
    fun `importText mit setNameOverride ueberschreibt den Set-Namen (Import-Vorschau)`() = runTest {
        coEvery { dao.findSetByName("Mein Name") } returns null
        val csv = "Frage;Optionen;Antwort\n2+2?;3|4;4"

        val outcome = repo.importText(csv, "egal.csv", emptyMap(), setNameOverride = "  Mein Name  ")

        assertTrue(outcome is ImportOutcome.Imported)
        assertEquals("Mein Name", (outcome as ImportOutcome.Imported).setName)
        coVerify { dao.importSetWithLevels(match { it.name == "Mein Name" }, any(), any()) }
    }

    @Test
    fun `replaceSet löscht das alte Set und importiert die Datei neu`() = runTest {
        coEvery { dao.findSetByName(any()) } returns null
        val csv = "Frage;Optionen;Antwort\n2+2?;3|4;4"

        val outcome = repo.replaceSet("altes-set", csv, "neu.csv")

        assertTrue(outcome is ImportOutcome.Imported)
        coVerify { dao.deleteSet("altes-set") }
        coVerify { dao.importSetWithLevels(any(), any(), any()) }
    }

    @Test
    fun `startRound rotiert bei kleinem Set auf ROUND_SIZE`() = runTest {
        val q = listOf(
            QuestionEntity(id = "q1", setId = "s1", text = "a?", options = listOf("1", "2"), correctIndex = 0),
            QuestionEntity(id = "q2", setId = "s1", text = "b?", options = listOf("1", "2"), correctIndex = 1),
            QuestionEntity(id = "q3", setId = "s1", text = "c?", options = listOf("1", "2"), correctIndex = 0),
        )
        coEvery { dao.getQuestionsOfSet("s1") } returns q
        coEvery { dao.getLevelState(any()) } returns null // alle L0

        val round = repo.startRound("s1")

        assertEquals(ROUND_SIZE, round.size)               // volle Runde trotz nur 3 Fragen
        assertEquals(setOf("q1", "q2", "q3"), round.map { it.id }.toSet()) // alle Fragen kommen vor
    }

    @Test
    fun `startRound priorisiert niedrige Level`() = runTest {
        val low = QuestionEntity(id = "low", setId = "s1", text = "neu?", options = listOf("1", "2"), correctIndex = 0)
        val high = QuestionEntity(id = "high", setId = "s1", text = "sitzt?", options = listOf("1", "2"), correctIndex = 0)
        coEvery { dao.getQuestionsOfSet("s1") } returns listOf(high, low)
        coEvery { dao.getLevelState("low") } returns LevelStateEntity(questionId = "low", level = 0)
        coEvery { dao.getLevelState("high") } returns LevelStateEntity(questionId = "high", level = 4)

        val round = repo.startRound("s1", onlyDue = true)

        assertEquals(ROUND_SIZE, round.size) // rotiert
        assertEquals(setOf("low"), round.map { it.id }.toSet()) // nur fällig = L0..L1
    }
}
