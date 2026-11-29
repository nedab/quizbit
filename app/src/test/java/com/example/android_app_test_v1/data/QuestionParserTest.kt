package com.nedab.quizbit.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Unit-Tests für den gehärteten Parser – inkl. Sicherheitsfälle
 * (Formel-Injection, zu große/tiefe Dateien, kaputtes JSON).
 */
class QuestionParserTest {

    private fun success(r: ParseResult): ParseResult.Success =
        r as? ParseResult.Success ?: error("Erwartet: Success, war aber: $r")

    @Test
    fun `CSV mit Kopfzeile und Set und Thema wird korrekt geparst`() {
        val csv = """
            Set;Thema;Frage;Optionen;Antwort
            "Mathe 7a";"Grundrechenarten";"Was ist 7 x 8?";"54|56|63";56
            "Mathe 7a";"Grundrechenarten";"Was ist 9 x 9?";"81|72|99";81
        """.trimIndent()
        val r = success(QuestionParser.parse(csv, "mathe.csv"))
        assertEquals("Mathe 7a", r.setName)
        assertEquals(2, r.questions.size)
        assertEquals("Was ist 7 x 8?", r.questions[0].text)
        assertEquals(listOf("54", "56", "63"), r.questions[0].options)
        assertEquals(1, r.questions[0].correctIndex) // "56" per Text, CSV-Antwort "56" ist 1-basiert? -> Text-Match
        assertEquals("Grundrechenarten", r.questions[0].thema)
    }

    @Test
    fun `CSV ohne Kopfzeile wird positional geparst`() {
        val csv = "Hauptstadt von Frankreich?;Berlin|Paris|Madrid;Paris"
        val r = success(QuestionParser.parse(csv, "geo.csv"))
        assertEquals("geo", r.setName) // aus Dateiname
        assertEquals(1, r.questions[0].correctIndex)
    }

    @Test
    fun `CSV-Formel-Injection wird neutralisiert`() {
        val csv = "Frage;Optionen;Antwort\n=1+1;\"=2+2\"|\"@cmd\"|\"-5\";x"
        val r = success(QuestionParser.parse(csv, "boese.csv"))
        assertEquals("'=1+1", r.questions[0].text)
        assertTrue(r.questions[0].options.all { it.startsWith("'") })
    }

    @Test
    fun `zu viele Zeilen erzeugt Fehler statt Absturz`() {
        val csv = buildString {
            appendLine("Frage;Optionen;Antwort")
            repeat(QuestionParser.MAX_LINES + 1) { appendLine("F$it;A|B;A") }
        }
        val r = QuestionParser.parse(csv, "gross.csv")
        assertTrue(r is ParseResult.Error)
        assertTrue((r as ParseResult.Error).message.contains("zu viele Zeilen"))
    }

    @Test
    fun `leere Datei erzeugt Fehler`() {
        assertTrue(QuestionParser.parse("   ", "leer.csv") is ParseResult.Error)
    }

    @Test
    fun `ungültiges JSON erzeugt Fehler`() {
        val r = QuestionParser.parse("{ das ist kein json", "kaputt.json")
        assertTrue(r is ParseResult.Error)
    }

    @Test
    fun `extrem tief verschachteltes JSON erzeugt Fehler statt StackOverflow`() {
        val bösartig = "[".repeat(100_000) + "]".repeat(100_000)
        val r = QuestionParser.parse(bösartig, "boese.json")
        assertTrue(r is ParseResult.Error) // Tiefenlimit greift, kein Crash
    }

    @Test
    fun `JSON mit set und collection wird geparst`() {
        val json = """
            { "set": "Bio 8c", "collection": "Schule",
              "questions": [ { "question": "Wie heißt H2O?", "options": ["Wasser", "Sauerstoff"], "answer": 0, "thema": "Chemie" } ] }
        """.trimIndent()
        val r = success(QuestionParser.parse(json, "bio.json"))
        assertEquals("Bio 8c", r.setName)
        assertEquals("Schule", r.collectionName)
        assertEquals("Chemie", r.questions[0].thema)
        assertEquals(0, r.questions[0].correctIndex)
    }

    @Test
    fun `ungültige Antwort erzeugt Warnung statt stillem Default`() {
        val csv = "Frage;Optionen;Antwort\nWas ist 2+2?;3|4|5;99"
        val r = success(QuestionParser.parse(csv, "x.csv"))
        assertEquals(0, r.questions[0].correctIndex)
        assertTrue(r.warnings.any { it.contains("keine passende Antwort") })
    }

    @Test
    fun `zu wenige Optionen wird als Warnung übersprungen`() {
        val csv = "Frage;Optionen;Antwort\nAllein?;nur eine;A"
        val r = QuestionParser.parse(csv, "x.csv")
        assertTrue(r is ParseResult.Error) // keine gültige Frage übrig
    }

    @Test
    fun `CSV mit UTF-8-BOM und Kopfzeile Opt1|Opt2|Opt3 wird korrekt geparst`() {
        // BOM + "Opt1|Opt2|Opt3" waren der Bug beim Beispiel-Set „Mathe LaTeX" (2026-11-27)
        val csv = "\uFEFF" + "Set;Thema;Frage;Opt1|Opt2|Opt3;Richtige Antwort\n" +
            "\"Mathe LaTeX\";\"Grundrechenarten\";\"Was ist \$7 x 8\$?\";\"\$54\$|\$56\$|\$63\$\";\"\$56\$\""
        val r = success(QuestionParser.parse(csv, "mathe.csv"))
        assertEquals("Mathe LaTeX", r.setName)
        assertEquals("Was ist \$7 x 8\$?", r.questions[0].text)
        assertEquals(listOf("\$54\$", "\$56\$", "\$63\$"), r.questions[0].options)
        assertEquals(1, r.questions[0].correctIndex) // "$56$" per Text-Match
        assertEquals("Grundrechenarten", r.questions[0].thema)
    }

    @Test
    fun `Markdown-Tasklist wird geparst (Text einfügen)`() {
        val md = """
            ## Was ist 2+2?
            - [ ] 3
            - [x] 4
            - [ ] 5

            ## Hauptstadt von Frankreich?
            - [x] Paris
            - [ ] Berlin
        """.trimIndent()
        val r = success(QuestionParser.parse(md, "paste.md"))
        assertEquals(2, r.questions.size)
        assertEquals("Was ist 2+2?", r.questions[0].text)
        assertEquals(listOf("3", "4", "5"), r.questions[0].options)
        assertEquals(1, r.questions[0].correctIndex)
        assertEquals(0, r.questions[1].correctIndex)
    }

    @Test
    fun `Markdown ohne Tasklist-Fragen liefert Fehler statt Absturz`() {
        assertTrue(QuestionParser.parse("nur normaler text", "x.md") is ParseResult.Error)
    }

    @Test
    fun `Markdown-Frage mit zu wenig Optionen wird mit Warnung uebersprungen`() {
        val md = "## Allein?\n- [x] nur eine\n\n## Ok?\n- [ ] a\n- [x] b"
        val r = success(QuestionParser.parse(md, "x.md"))
        assertEquals(1, r.questions.size)
        assertEquals("Ok?", r.questions[0].text)
        assertTrue(r.warnings.any { it.contains("weniger als") })
    }

    @Test
    fun `SimpleJson listToJson und jsonToList sind rundreise-sicher`() {
        val liste = listOf("a\"b", "zeile\numbruch", "\\slash")
        assertEquals(liste, SimpleJson.jsonToList(SimpleJson.listToJson(liste)))
    }

    @Test
    fun `falsche dateitypen werden sauber abgelehnt`() {
        // Binär
        val binary = "Set;Frage\n" + "a" + Char(0) + "b" + "x".repeat(100)
        assertTrue(QuestionParser.parse(binary, "x.csv") is ParseResult.Error)
        // HTML
        val html = "<html><body><h1>Hallo</h1></body></html>"
        val r = QuestionParser.parse(html, "seite.html")
        assertTrue(r is ParseResult.Error)
        // SVG
        assertTrue(QuestionParser.parse("<svg><rect/></svg>", "icon.svg") is ParseResult.Error)
        // valide CSV geht trotzdem
        val ok = "Set;Frage;Opt1|Opt2;Antwort\n" + "\"S\";\"2+2?\";\"3|4\";4"
        assertTrue(QuestionParser.parse(ok, "ok.csv") is ParseResult.Success)
    }

    @Test
    fun `robustheit leere und kaputte dateien crashen nicht`() {
        assertTrue(QuestionParser.parse("", "x.csv") is ParseResult.Error)
        assertTrue(QuestionParser.parse("   \n  ", "x.csv") is ParseResult.Error)
        assertTrue(QuestionParser.parse("Set;Thema;Frage;Opt1|Opt2|Opt3;Richtige Antwort\n", "x.csv") is ParseResult.Error) // nur Header
        assertTrue(QuestionParser.parse("a;b;c", "x.txt") is ParseResult.Error)
        // JSON kaputt
        assertTrue(QuestionParser.parse("{\"questions\": [", "x.json") is ParseResult.Error)
    }

    @Test
    fun `robustheit fiese set-namen und felder crashen nicht`() {
        val evilName = "../../etc/passwd" + "x".repeat(500)
        val csv = "Set;Thema;Frage;Opt1|Opt2|Opt3;Richtige Antwort\n" +
            "\"$evilName\";\"T\";\"F?\";\"a|b|c\";a"
        val r = QuestionParser.parse(csv, "bösartig.csv")
        assertTrue(r is ParseResult.Success)
        val setName = (r as ParseResult.Success).setName
        assertTrue(setName.length <= QuestionParser.MAX_FIELD_CHARS) // Feld-Cap greift auch beim Namen
    }

    @Test
    fun `robustheit zu viele optionen und zeilenumbrueche in feldern`() {
        val manyOpts = (1..6000).joinToString("|") { "o$it" }
        val csv = "Set;Thema;Frage;Opt1|Opt2|Opt3;Richtige Antwort\n\"S\";\"T\";\"F?\";\"$manyOpts\";o1"
        val r = QuestionParser.parse(csv, "x.csv")
        assertTrue(r is ParseResult.Success)
        assertTrue((r as ParseResult.Success).questions[0].options.size <= QuestionParser.MAX_OPTIONS)
        // Newlines/Quotes im Feld
        val csv2 = "Set;Thema;Frage;Opt1|Opt2|Opt3;Richtige Antwort\n\"S\";\"T\";\"F\nmit\";\"a\"|\"b\"|\"c\";b" // echtes mehrzeiliges Feld (Excel-Style)
        assertTrue(QuestionParser.parse(csv2, "x.csv") is ParseResult.Success)
    }
}
