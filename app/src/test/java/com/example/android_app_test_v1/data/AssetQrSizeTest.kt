package com.example.android_app_test_v1.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Garantiert: jedes Beispiel-Set parst sauber UND passt in genau 1 QR-Code
 * (User-Wunsch 2026-11-27: Erdkunde Nordsee + Chemie Erdöl à max. 1 QR-Code).
 * Unit-Tests laufen mit Arbeitsverzeichnis = app/ → Assets direkt lesbar.
 */
class AssetQrSizeTest {

    private val assetsDir = File("src/main/assets/beispiele")

    @Test
    fun `alle Beispiel-Sets parsen sauber`() {
        val files = assetsDir.listFiles { f -> f.extension == "csv" }!!.toList()
        assertTrue("keine Beispiel-CSVs gefunden", files.isNotEmpty())
        for (f in files) {
            val parsed = QuestionParser.parse(f.readText(), f.name)
            assertTrue("${f.name} parst nicht: $parsed", parsed is ParseResult.Success)
        }
    }

    @Test
    fun `Nordsee- und Erdoel-Set passen in genau 1 QR-Code (User-Wunsch)`() {
        for (name in listOf("erdkunde-nordsee.csv", "chemie-erdoel.csv")) {
            val content = File(assetsDir, name).readText()
            val codes = QrTransfer.encode(content)
            assertEquals("$name braucht ${codes.size} QR-Codes, erlaubt ist 1", 1, codes.size)
        }
    }

    @Test
    fun `Franzoesisch-Set (Kl. 7, Weg fragen) braucht genau 2 QR-Codes (User-Wunsch)`() {
        val content = File(assetsDir, "franzoesisch-weg.csv").readText()
        val parsed = QuestionParser.parse(content, "franzoesisch-weg.csv")
        assertTrue(parsed is ParseResult.Success)
        assertEquals(14, (parsed as ParseResult.Success).questions.size)
        assertEquals(2, QrTransfer.encode(content).size)
    }
}
