package com.example.android_app_test_v1.data

/**
 * Exportiert ein Set als CSV (unser Haupt-Importformat – Roundtrip-sicher, siehe Test)
 * oder als Markdown-Checkboxen (`## Frage` + `- [ ] falsch` / `- [x] richtig`, GFM-Tasklist).
 * Reiner Text-Builder, kein Android – daher komplett per Unit-Test prüfbar.
 */
object SetExporter {

    /** Export-Format. */
    enum class Format { CSV, MARKDOWN }

    /** Exportiert [questions] des Sets [setName] im gewünschten [format]. */
    fun export(setName: String, questions: List<QuestionEntity>, format: Format): String =
        when (format) {
            Format.CSV -> exportCsv(setName, questions)
            Format.MARKDOWN -> exportMarkdown(questions)
        }

    /** Ein CSV-Feld: in Anführungszeichen, " verdoppelt, Zeilenumbrüche entfernt (Parser liest zeilenweise). */
    private fun csvField(s: String): String =
        "\"" + s.replace("\"", "\"\"").replace("\n", " ").replace("\r", "") + "\""

    /** Gleiche CSV für bereits geparste Fragen (z. B. Editor-Vorschau). */
    fun exportCsv(setName: String, questions: List<ParsedQuestion>): String =
        exportCsv(setName, questions.map {
            QuestionEntity(id = "", setId = "", text = it.text, options = it.options, correctIndex = it.correctIndex, thema = it.thema)
        })

    /**
     * CSV im eigenen Importformat – Kopfzeile `Set;Thema;Frage;Opt1|Opt2|Opt3;Richtige Antwort`,
     * Antwort als Text der richtigen Option (Parser matcht per Text).
     */
    fun exportCsv(setName: String, questions: List<QuestionEntity>): String = buildString {
        appendLine("Set;Thema;Frage;Opt1|Opt2|Opt3;Richtige Antwort")
        for (q in questions) {
            val fields = listOf(setName, q.thema, q.text, q.options.joinToString("|"), q.options[q.correctIndex])
            appendLine(fields.joinToString(";") { csvField(it) })
        }
    }

    /** Markdown mit GFM-Tasklist-Checkboxen (`- [x]` = richtig). */
    fun exportMarkdown(questions: List<QuestionEntity>): String = buildString {
        for (q in questions) {
            appendLine("## ${q.text}")
            q.options.forEachIndexed { i, opt ->
                appendLine(if (i == q.correctIndex) "- [x] $opt" else "- [ ] $opt")
            }
            appendLine()
        }
    }
}
