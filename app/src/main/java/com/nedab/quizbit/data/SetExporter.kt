package com.nedab.quizbit.data

/**
 * Exports a set as CSV (our main import format – roundtrip-safe, see test) or as Markdown
 * checkboxes (`## Frage` + `- [ ] wrong` / `- [x] right`, GFM tasklist).
 * Pure text builder, no Android – fully unit-testable.
 */
object SetExporter {

    /** Export format. */
    enum class Format { CSV, MARKDOWN }

    /** Exports the [questions] of set [setName] in the given [format]. */
    fun export(setName: String, questions: List<QuestionEntity>, format: Format): String =
        when (format) {
            Format.CSV -> exportCsv(setName, questions)
            Format.MARKDOWN -> exportMarkdown(questions)
        }

    /** One CSV field: quoted, " doubled, newlines removed (the parser reads line by line). */
    private fun csvField(s: String): String =
        "\"" + s.replace("\"", "\"\"").replace("\n", " ").replace("\r", "") + "\""

    /** Same CSV for already parsed questions (e.g. editor preview). */
    fun exportCsvParsed(setName: String, questions: List<ParsedQuestion>): String =
        exportCsv(setName, questions.map {
            QuestionEntity(id = "", setId = "", text = it.text, options = it.options, correctIndex = it.correctIndex, thema = it.thema)
        })

    /**
     * CSV in our own import format – header `Set;Thema;Frage;Opt1|Opt2|Opt3;Richtige Antwort`,
     * answer as the text of the correct option (parser matches by text).
     */
    fun exportCsv(setName: String, questions: List<QuestionEntity>): String = buildString {
        appendLine("Set;Thema;Frage;Opt1|Opt2|Opt3;Richtige Antwort")
        for (q in questions) {
            val fields = listOf(setName, q.thema, q.text, q.options.joinToString("|"), q.options[q.correctIndex])
            appendLine(fields.joinToString(";") { csvField(it) })
        }
    }

    /** Markdown with GFM tasklist checkboxes (`- [x]` = correct). */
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
