package com.nedab.quizbit.data

/** Result of file parsing – never let an uncaught exception reach the UI. */
sealed interface ParseResult {
    /** File was valid; [warnings] contains skipped lines (in plain language). */
    data class Success(
        val setName: String,
        val collectionName: String?,
        val questions: List<ParsedQuestion>,
        val warnings: List<String>,
    ) : ParseResult

    /** File was invalid; [message] is a ready-made, plain-language error for the UI. */
    data class Error(val message: String) : ParseResult
}

/** A parsed question – gets a UUID only when imported into the DB. */
data class ParsedQuestion(
    val text: String,
    val options: List<String>,
    val correctIndex: Int,
    val thema: String = "Allgemein",
)

/**
 * Parses questions from JSON or CSV files – hardened against wrong/malicious input:
 *
 * - size/line/field limits (see constants) -> no memory/CPU overload
 * - JSON with depth limit ([SimpleJson.MAX_DEPTH]) -> no StackOverflow
 * - CSV formula injection: cells starting with `= + - @` get a `'` prefix so spreadsheets don't execute them
 * - all errors become [ParseResult.Error] with a plain message, never a crash
 */
object QuestionParser {

    /** Max file size in characters (~5 MB). Before reading, the caller additionally checks OpenableColumns.SIZE. */
    const val MAX_CONTENT_CHARS = 5_000_000
    /** Max lines in a CSV file. */
    const val MAX_LINES = 20_000
    /** Max questions per file. */
    const val MAX_QUESTIONS = 5_000
    /** Max characters per field (question/option/answer/topic). */
    const val MAX_FIELD_CHARS = 2_000
    /** Max answer options per question – 3 are enough (design decision 2026-11-21). */
    const val MAX_OPTIONS = 3
    /** Min answer options per question. */
    const val MIN_OPTIONS = 2

    /**
     * Parses [content]; [fileName] only decides the extension, the content decides the format.
     * Hardened against wrong file types (user request 2026-11-28): binary content (NUL bytes /
     * many replacement chars) and HTML/XML/script content are rejected with a clear message
     * BEFORE any parsing – the file is never interpreted as code, only read as text.
     */
    fun parse(content: String, fileName: String = ""): ParseResult {
        if (content.length > MAX_CONTENT_CHARS)
            return ParseResult.Error("Die Datei ist zu groß (max. ${MAX_CONTENT_CHARS / 1_000_000} MB). Bitte kleinere Datei wählen.")
        // wrong file type guards (before any format detection) – user request 2026-11-28:
        if (content.contains('\u0000') || content.count { it == '\uFFFD' } > content.length / 100) {
            return ParseResult.Error("Das ist keine Textdatei (CSV/Markdown/JSON) – bitte eine Textdatei exportieren.")
        }
        val head = content.trimStart().take(512).lowercase()
        if (head.startsWith("<!doctype html") || head.startsWith("<html") || head.startsWith("<?xml") ||
            head.startsWith("<script") || head.startsWith("<svg")
        ) {
            return ParseResult.Error("HTML/SVG/XML sind keine Fragen-Dateien – bitte CSV oder Markdown verwenden.")
        }
        // Strip UTF-8 BOM at the start of the file – trim() doesn't remove it (U+FEFF > U+0020),
        // otherwise the first header row isn't recognized (known bug 2026-11-21).
        val c = content.removePrefix("\uFEFF").trim()
        if (c.isEmpty()) return ParseResult.Error("Die Datei ist leer.")
        return when {
            fileName.endsWith(".json", ignoreCase = true) || c.startsWith("[") || c.startsWith("{") ->
                parseJson(c, fileName)
            c.startsWith("## ") -> parseMarkdown(c, fileName) // Markdown tasklist (paste text)
            else -> parseCsv(c, fileName)
        }
    }

    // ------------------------------------------------------------------ Markdown (Tasklist)

    /**
     * Markdown checkboxes (GFM tasklist): `## question?` as heading, options as
     * `- [ ] wrong` / `- [x] right`. Allows "paste text" without a file (e.g. from WhatsApp/notes).
     */
    private fun parseMarkdown(content: String, fileName: String): ParseResult {
        val questions = mutableListOf<ParsedQuestion>()
        val warnings = mutableListOf<String>()
        var currentText: String? = null
        var currentLine = 0
        val options = mutableListOf<Pair<String, Boolean>>() // (Text, istRichtig)

        fun flush() {
            val text = currentText ?: return
            if (options.size < MIN_OPTIONS) {
                warnings.add("Frage ab Zeile $currentLine („${text.take(40)}“) hat weniger als $MIN_OPTIONS Optionen – übersprungen.")
            } else {
                val correct = options.indexOfFirst { it.second }.takeIf { it >= 0 }
                if (correct == null) {
                    warnings.add("Frage ab Zeile $currentLine („${text.take(40)}“): keine `- [x]`-Option – erste gilt als richtig.")
                }
                questions.add(ParsedQuestion(text, options.map { it.first }.take(MAX_OPTIONS), correct ?: 0, "Allgemein"))
            }
            currentText = null
            options.clear()
        }

        content.lines().forEachIndexed { i, raw ->
            val line = raw.trim()
            when {
                line.startsWith("## ") -> {
                    flush()
                    currentText = line.removePrefix("## ").trim().ifBlank { null }
                    currentLine = i + 1
                }
                line.startsWith("- [ ]") || line.startsWith("- [x]") -> {
                    val opt = line.substringAfter(']').trim()
                    if (opt.isNotBlank()) options.add(opt to line.startsWith("- [x]"))
                }
                // Leerzeilen und anderer Text werden ignoriert
            }
        }
        flush()

        return if (questions.isEmpty()) {
            ParseResult.Error("No questions found in the Markdown – expected: `## Frage` and options as `- [ ]` / `- [x]`.")
        } else {
            ParseResult.Success(defaultSetName(fileName), null, questions, warnings)
        }
    }

    // ------------------------------------------------------------------ JSON

    private fun parseJson(content: String, fileName: String): ParseResult = try {
        val root = SimpleJson.parse(content)
        val obj = root as? Map<*, *>?
        val arr: List<*> = when (root) {
            is List<*> -> root
            is Map<*, *> -> root["questions"] as? List<*> ?: return ParseResult.Error("Die JSON-Datei hat kein \"questions\"-Array.")
            else -> return ParseResult.Error("Ungültiges JSON: Array oder Objekt erwartet.")
        }

        val setName = sanitize(obj?.get("set")?.toString()?.ifBlank { null } ?: defaultSetName(fileName))
        val collectionName = (obj?.get("collection")?.toString() ?: "").ifBlank { null }?.let { sanitize(it) }

        val questions = mutableListOf<ParsedQuestion>()
        val warnings = mutableListOf<String>()
        for (i in arr.indices) {
            if (questions.size >= MAX_QUESTIONS) {
                warnings.add("Nur die ersten $MAX_QUESTIONS Fragen wurden übernommen.")
                break
            }
            val o = arr[i] as? Map<*, *> ?: continue
            val map = o.mapKeys { it.key.toString() }
            val text = sanitize(firstString(map, "question", "frage", "q", "text"))
            val options = firstList(map, "options", "antworten", "choices", "answers")
                ?.mapNotNull { it?.toString()?.let(::sanitize) }?.filter { it.isNotBlank() }?.take(MAX_OPTIONS)
                ?: emptyList()
            if (text.isBlank() || options.size < MIN_OPTIONS) {
                warnings.add("Eintrag ${i + 1} wurde übersprungen (leerer Text oder weniger als $MIN_OPTIONS Optionen).")
                continue
            }
            val thema = sanitize(firstString(map, "thema", "category", "kategorie").ifBlank { "Allgemein" })
            val correctIndex = resolveAnswer(firstOpt(map, "answer", "richtig", "correct", "loesung", "solution"), options)
            if (correctIndex == null) {
                warnings.add("Bei Eintrag ${i + 1} wurde keine passende Antwort gefunden – die erste Option gilt als richtig.")
            }
            questions.add(ParsedQuestion(text, options, correctIndex ?: 0, thema))
        }
        if (questions.isEmpty()) ParseResult.Error("In der Datei wurden keine gültigen Fragen gefunden.")
        else ParseResult.Success(setName, collectionName, questions, warnings)
    } catch (e: SimpleJson.JsonException) {
        ParseResult.Error("Die JSON-Datei ist ungültig oder zu tief verschachtelt.")
    } catch (e: Exception) {
        ParseResult.Error("Die Datei konnte nicht gelesen werden.")
    }

    // ------------------------------------------------------------------ CSV

    private fun parseCsv(content: String, fileName: String): ParseResult {
        // Mehrzeilige Zellen (Anführungszeichen nicht geschlossen) wieder zusammenfügen –
        // Excel & Co. erlauben Zeilenumbrüche innerhalb von "…" (Robustheit 2026-11-29)
        val rawLines = content.lines().map { it.trimEnd() }
        val lines = mutableListOf<String>()
        var buf: String? = null
        for (ln in rawLines) {
            if (ln.isBlank() && buf == null) continue
            buf = if (buf == null) ln else buf + "\n" + ln
            if (buf.count { it == '"' } % 2 == 0) { lines.add(buf!!); buf = null }
        }
        if (buf != null) lines.add(buf) // unbalanciert am Ende -> als letzter Versuch mitnehmen
        lines.removeAll { it.isBlank() }
        if (lines.isEmpty()) return ParseResult.Error("Die Datei ist leer.")
        if (lines.size > MAX_LINES) return ParseResult.Error("Die Datei hat zu viele Zeilen (max. $MAX_LINES).")

        val delimiter = if (lines.first().contains(';')) ';' else ','
        val header = parseCsvLine(lines.first(), delimiter).map { it.trim().lowercase() }
        val hasHeader = header.any { it.contains("frage") || it.contains("question") }

        // column indexes via the header row (or without header: Frage;Optionen;Antwort)
        val colSet = header.indexOfFirst { it == "set" || it.startsWith("set ") }.takeIf { it >= 0 && hasHeader }
        val colThema = header.indexOfFirst { it.contains("thema") || it.contains("kategorie") || it == "category" }.takeIf { it >= 0 && hasHeader }
        val colFrage = if (hasHeader) header.indexOfFirst { it.contains("frage") || it.contains("question") || it == "q" || it == "text" } else 0
        // „opt“ deckt „Optionen“ UND „Opt1|Opt2|Opt3“ ab (Beispiel-CSV)
        val colOpt = if (hasHeader) header.indexOfFirst { it.contains("opt") || it.contains("antworten") || it.contains("choices") || it.contains("answers") } else 1
        val colAntwort = if (hasHeader) header.indexOfFirst { it.contains("antwort") || it == "answer" || it == "richtig" || it == "correct" || it.contains("loesung") || it == "solution" } else 2
        if (colFrage < 0 || colOpt < 0 || colAntwort < 0)
            return ParseResult.Error("Die Kopfzeile enthält keine Spalten für Frage, Optionen und Antwort.")

        val start = if (hasHeader) 1 else 0
        val questions = mutableListOf<ParsedQuestion>()
        val warnings = mutableListOf<String>()
        var setName = defaultSetName(fileName)

        for (lineNo in start until lines.size) {
            if (questions.size >= MAX_QUESTIONS) {
                warnings.add("Nur die ersten $MAX_QUESTIONS Fragen wurden übernommen.")
                break
            }
            val cols = parseCsvLine(lines[lineNo], delimiter)
            fun col(i: Int) = cols.getOrNull(i)?.let(::sanitize) ?: ""
            if (colSet != null) col(colSet).ifBlank { null }?.let { setName = it }

            val text = col(colFrage)
            var options = col(colOpt).split('|').map(::sanitize).filter { it.isNotBlank() }
            if (options.size < MIN_OPTIONS) options = col(colOpt).split(delimiter).map(::sanitize).filter { it.isNotBlank() }
            options = options.take(MAX_OPTIONS)
            if (text.isBlank() || options.size < MIN_OPTIONS) {
                warnings.add("Zeile ${lineNo + 1} wurde übersprungen (leerer Text oder weniger als $MIN_OPTIONS Optionen).")
                continue
            }
            val thema = (colThema?.let { col(it) } ?: "").ifBlank { "Allgemein" }
            val correctIndex = resolveAnswer(col(colAntwort), options)
            if (correctIndex == null)
                warnings.add("Zeile ${lineNo + 1}: keine passende Antwort gefunden – die erste Option gilt als richtig.")
            questions.add(ParsedQuestion(text, options, correctIndex ?: 0, thema))
        }
        return if (questions.isEmpty()) ParseResult.Error("In der Datei wurden keine gültigen Fragen gefunden.")
        else ParseResult.Success(setName, null, questions, warnings)
    }

    /** Splits a CSV line incl. "quoted fields" (escaped ""). */
    private fun parseCsvLine(line: String, delimiter: Char): List<String> {
        val fields = mutableListOf<String>()
        val sb = StringBuilder()
        var inQuotes = false
        var i = 0
        while (i < line.length) {
            val c = line[i]
            if (inQuotes) {
                if (c == '"') {
                    if (i + 1 < line.length && line[i + 1] == '"') { sb.append('"'); i++ } else inQuotes = false
                } else sb.append(c)
            } else {
                when (c) {
                    '"' -> inQuotes = true
                    delimiter -> { fields.add(sb.toString()); sb.setLength(0) }
                    else -> sb.append(c)
                }
            }
            i++
        }
        fields.add(sb.toString())
        return fields
    }

    // ------------------------------------------------------------------ Helfer

    /**
     * Finds the correct option: [answer] is a number (CSV: 1-based, JSON: 0-based or number)
     * or the text of an option. Returns null if nothing matches.
     */
    private fun resolveAnswer(answerRaw: Any?, options: List<String>): Int? = when (answerRaw) {
        null -> null
        is Number -> answerRaw.toInt().takeIf { it in options.indices }
        is String -> {
            val a = answerRaw.trim()
            a.toDoubleOrNull()?.toInt()?.takeIf { it in options.indices } // JSON: 0-basiert
                ?: a.toIntOrNull()?.let { (it - 1).takeIf { n -> n in options.indices } } // CSV: 1-basiert
                ?: options.indexOfFirst { it.equals(a, ignoreCase = true) }.takeIf { it >= 0 }
        }
        else -> null
    }

    /**
     * Neutralizes CSV formula injection and truncates the field: cells starting with
     * `=`, `+`, `-`, `@` or a tab get a `'` prefix so Excel/LibreOffice don't execute them as formulas.
     */
    private fun sanitize(s: String): String {
        val t = s.trim().take(MAX_FIELD_CHARS)
        return if (t.isNotEmpty() && t.first() in "=+-@\t") "'$t" else t
    }

    private fun defaultSetName(fileName: String): String =
        fileName.substringBeforeLast('.').ifBlank { "Importiertes Set" }

    private fun firstString(map: Map<String, Any?>, vararg keys: String): String =
        keys.firstNotNullOfOrNull { map[it]?.toString() }?.ifBlank { "" } ?: ""

    private fun firstList(map: Map<String, Any?>, vararg keys: String): List<Any?>? =
        keys.firstNotNullOfOrNull { map[it] as? List<*> }

    private fun firstOpt(map: Map<String, Any?>, vararg keys: String): Any? =
        keys.firstNotNullOfOrNull { map[it] }
}
