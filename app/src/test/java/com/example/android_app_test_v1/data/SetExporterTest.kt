package com.example.android_app_test_v1.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Tests für den Set-Export: CSV muss roundtrip-sicher sein (Export -> QuestionParser.parse
 * liefert dasselbe Set), Markdown nutzt die GFM-Tasklist-Syntax.
 */
class SetExporterTest {

    private val questions = listOf(
        QuestionEntity(id = "q1", setId = "s1", text = "Was ist 2+2?", options = listOf("3", "4", "5"), correctIndex = 1, thema = "Mathe"),
        QuestionEntity(id = "q2", setId = "s1", text = "Hauptstadt von Frankreich?", options = listOf("Berlin", "Paris"), correctIndex = 1, thema = "Geo"),
    )

    @Test
    fun `CSV-Export ist roundtrip-sicher zum Parser`() {
        val csv = SetExporter.export("Test-Set", questions, SetExporter.Format.CSV)

        val parsed = QuestionParser.parse(csv, "export.csv")

        assertTrue(parsed is ParseResult.Success)
        val success = parsed as ParseResult.Success
        assertEquals("Test-Set", success.setName)
        assertEquals(2, success.questions.size)
        assertEquals("Was ist 2+2?", success.questions[0].text)
        assertEquals(listOf("3", "4", "5"), success.questions[0].options)
        assertEquals(1, success.questions[0].correctIndex) // per Text-Match
        assertEquals("Mathe", success.questions[0].thema)
        assertEquals(1, success.questions[1].correctIndex)
        assertEquals("Geo", success.questions[1].thema)
    }

    @Test
    fun `CSV escapt Anführungszeichen und entfernt Zeilenumbrüche`() {
        val q = listOf(QuestionEntity("q1", "s1", "Sag \"Hallo\"\nzeile2", listOf("a", "b"), 0, "T"))
        val csv = SetExporter.export("S", q, SetExporter.Format.CSV)

        val parsed = QuestionParser.parse(csv, "e.csv") as ParseResult.Success
        assertEquals("Sag \"Hallo\" zeile2", parsed.questions[0].text) // Umbruch -> Leerzeichen
    }

    @Test
    fun `Markdown-Export nutzt Tasklist-Syntax`() {
        val md = SetExporter.export("S", questions, SetExporter.Format.MARKDOWN)
        assertTrue(md.contains("## Was ist 2+2?"))
        assertTrue(md.contains("- [x] 4")) // richtige Option markiert
        assertTrue(md.contains("- [ ] 3"))
        assertTrue(md.contains("## Hauptstadt von Frankreich?"))
    }
}
