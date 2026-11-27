package com.example.android_app_test_v1.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Tests für das QR-Transfer-Protokoll: Roundtrip klein (1 Code) und groß (Multi-Chunk-Sequenz),
 * Assembler-Logik (Reihenfolge egal, Duplikate ok, erst komplett wenn alle Teile da).
 */
class QrTransferTest {

    @Test
    fun `kleiner Text roundtrip in einem QR-Code`() {
        val text = "Set;Thema;Frage;Opt1|Opt2|Opt3;Richtige Antwort\n\"T\";\"-\";\"2+2?\";\"3|4\";\"4\""
        val codes = QrTransfer.encode(text)
        assertEquals(1, codes.size)
        assertTrue(codes[0].startsWith("LZQ1:"))

        val asm = QrTransfer.Assembler()
        val result = asm.add(codes[0])
        assertEquals(text, result?.text)
    }

    @Test
    fun `grosser Text wird in Sequenz geteilt und roundtrip funktioniert in beliebiger Reihenfolge`() {
        // ~60 KB Text -> mehrere QR-Codes
        val text = buildString {
            repeat(1500) { appendLine("\"Set\";\"Thema $it\";\"Was ist $it + $it?\";\"a|b|c\";\"a\"") }
        }
        val codes = QrTransfer.encode(text)
        assertTrue("erwartet mehrere Codes, waren ${codes.size}", codes.size > 5)
        assertTrue(codes.all { it.startsWith("LZQ2:") })

        val asm = QrTransfer.Assembler()
        // mischen + Duplikat
        val shuffled = codes.shuffled() + codes.first()
        var result: QrTransfer.Assembled? = null
        for (c in shuffled) {
            result = asm.add(c) ?: continue
        }
        assertEquals(text, result?.text)
    }

    @Test
    fun `assembler liefert erst bei kompletter Sequenz ein Ergebnis`() {
        // echter Zufallstext (komprimiert nicht klein) -> zwingt Multi-Chunk
        val text = buildString {
            val r = kotlin.random.Random(42)
            repeat(20_000) { append('a' + r.nextInt(26)) }
        }
        val codes = QrTransfer.encode(text)
        val asm = QrTransfer.Assembler()
        assertNull(asm.add(codes[0]))
        assertEquals("1/${codes.size}", asm.progress)
        var result: QrTransfer.Assembled? = null
        for (c in codes.drop(1)) result = asm.add(c) ?: result
        assertEquals(text, result?.text)
    }

    @Test
    fun `fremder QR-Text wird abgelehnt`() {
        assertNull(QrTransfer.parseChunk("https://example.com"))
        assertNull(QrTransfer.parseChunk("LZQ2:0/3:AAAA")) // ungültiger Index
        val asm = QrTransfer.Assembler()
        assertNull(asm.add("hallo welt"))
    }
}
