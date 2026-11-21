package com.example.android_app_test_v1

import android.util.JsonReader
import android.util.JsonToken
import java.io.StringReader

/**
 * Parst Fragen aus JSON- oder CSV-Dateien.
 *
 * JSON (Array oder Objekt mit "questions"):
 *   [ { "question": "Hauptstadt von Frankreich?",
 *       "options": ["Berlin", "Paris", "Madrid"],
 *       "answer": 1 } ]
 * "answer" darf ein 0-basierter Index ODER der Text der richtigen Option sein.
 * Alternative Schluessel: frage/q/text, antworten/choices/answers, richtig/correct/loesung/solution.
 *
 * CSV (Trennzeichen ; oder ,, erkannte Kopfzeile wird uebersprungen):
 *   Frage;Opt1|Opt2|Opt3;Richtige Antwort
 * Die Antwortspalte enthaelt den Text der richtigen Option ODER die 1-basierte Nummer.
 */
object QuestionParser {

    fun parse(content: String, fileName: String = ""): List<Question> {
        val c = content.trim()
        return when {
            fileName.endsWith(".json", ignoreCase = true) || c.startsWith("[") || c.startsWith("{") ->
                parseJson(c)
            else -> parseCsv(c)
        }
    }

    // ---------------------------------------------------------------- JSON

    private fun parseJson(content: String): List<Question> {
        val root = JsonReader(StringReader(content)).use { readValue(it) }
        val arr: List<Any?> = when (root) {
            is List<*> -> root.filterNotNull()
            is Map<*, *> -> (root["questions"] as? List<*>)?.filterNotNull()
                ?: throw IllegalArgumentException("JSON-Objekt ohne \"questions\"-Array.")
            else -> throw IllegalArgumentException("Ungueltiges JSON (Array oder Objekt erwartet).")
        }

        val result = mutableListOf<Question>()
        for (item in arr) {
            val o = item as? Map<*, *> ?: continue
            @Suppress("UNCHECKED_CAST")
            val map = o as Map<String, Any?>
            val text = firstString(map, "question", "frage", "q", "text")
            val options = firstList(map, "options", "antworten", "choices", "answers")
                ?.map { it.toString() } ?: emptyList()
            if (text.isBlank() || options.size < 2) continue

            val answerRaw = firstOpt(map, "answer", "richtig", "correct", "loesung", "solution")
            val correctIndex = when (answerRaw) {
                is Number -> answerRaw.toInt().coerceIn(0, options.lastIndex)
                is String -> {
                    val asNumber = answerRaw.trim().toDoubleOrNull()
                    if (asNumber != null) {
                        asNumber.toInt().coerceIn(0, options.lastIndex) // 0-basierter Index
                    } else {
                        options.indexOfFirst { it.trim().equals(answerRaw.trim(), ignoreCase = true) }
                            .takeIf { it >= 0 } ?: 0
                    }
                }
                else -> 0
            }
            result.add(Question(id = "q${text.hashCode()}", text = text, options = options, correctIndex = correctIndex))
        }
        if (result.isEmpty()) throw IllegalArgumentException("Keine gueltigen Fragen in der Datei gefunden.")
        return result
    }

    /** Liest einen beliebigen JSON-Wert: Objekt -> Map, Array -> List, Zahl -> Double, etc. */
    private fun readValue(r: JsonReader): Any? = when (r.peek()) {
        JsonToken.BEGIN_ARRAY -> {
            r.beginArray()
            val list = mutableListOf<Any?>()
            while (r.hasNext()) list.add(readValue(r))
            r.endArray()
            list
        }
        JsonToken.BEGIN_OBJECT -> {
            r.beginObject()
            val map = mutableMapOf<String, Any?>()
            while (r.hasNext()) map[r.nextName()] = readValue(r)
            r.endObject()
            map
        }
        JsonToken.STRING -> r.nextString()
        JsonToken.NUMBER -> r.nextDouble()
        JsonToken.BOOLEAN -> r.nextBoolean()
        JsonToken.NULL -> { r.nextNull(); null }
        else -> throw IllegalArgumentException("Ungueltiges JSON.")
    }

    // ---------------------------------------------------------------- CSV

    private fun parseCsv(content: String): List<Question> {
        val lines = content.lines().map { it.trimEnd() }.filter { it.isNotBlank() }
        if (lines.isEmpty()) throw IllegalArgumentException("Datei ist leer.")

        val delimiter = if (lines.first().contains(';')) ';' else ','
        var start = 0
        val header = parseCsvLine(lines.first(), delimiter).map { it.lowercase() }
        if (header.any { it.contains("question") || it.contains("frage") }) start = 1

        val result = mutableListOf<Question>()
        for (line in lines.drop(start)) {
            val cols = parseCsvLine(line, delimiter)
            if (cols.size < 3) continue
            val text = cols[0].trim()
            if (text.isBlank()) continue

            var options = cols[1].split('|').map { it.trim() }.filter { it.isNotEmpty() }
            if (options.size < 2) {
                options = cols[1].split(delimiter).map { it.trim() }.filter { it.isNotEmpty() }
            }
            if (options.size < 2) continue

            val answer = cols[2].trim()
            val correctIndex = answer.toIntOrNull()?.let { (it - 1).coerceIn(0, options.lastIndex) } // 1-basiert
                ?: options.indexOfFirst { it.equals(answer, ignoreCase = true) }.takeIf { it >= 0 }
                ?: 0

            result.add(Question(id = "q${text.hashCode()}", text = text, options = options, correctIndex = correctIndex))
        }
        if (result.isEmpty()) throw IllegalArgumentException("Keine gueltigen Fragen in der Datei gefunden.")
        return result
    }

    /** Zerlegt eine CSV-Zeile unter Beruecksichtigung von "quoted fields" (Verdopplung ""). */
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
                } else {
                    sb.append(c)
                }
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

    // ---------------------------------------------------------------- Helfer

    private fun firstString(map: Map<String, Any?>, vararg keys: String): String =
        keys.firstNotNullOfOrNull { map[it]?.toString()?.takeIf { s -> s.isNotBlank() } } ?: ""

    private fun firstList(map: Map<String, Any?>, vararg keys: String): List<Any?>? =
        keys.firstNotNullOfOrNull { map[it] as? List<*> }

    private fun firstOpt(map: Map<String, Any?>, vararg keys: String): Any? =
        keys.firstNotNullOfOrNull { map[it] }
}

/** Kleine Beispielfragen, damit die App auch ohne Datei sofort ausprobiert werden kann. */
fun sampleQuestions(): List<Question> = listOf(
    Question("s1", "Hauptstadt von Frankreich?", listOf("Berlin", "Paris", "Madrid", "Rom"), 1),
    Question("s2", "Wie viele Kontinente gibt es?", listOf("5", "6", "7", "8"), 2),
    Question("s3", "Welche Sprache laeuft primaer auf der JVM?", listOf("Python", "Kotlin", "PHP", "Ruby"), 1),
    Question("s4", "Was ist 2 + 2?", listOf("3", "4", "5", "6"), 1),
    Question("s5", "Groesster Planet unseres Sonnensystems?", listOf("Mars", "Jupiter", "Erde", "Venus"), 1),
    Question("s6", "Wie nennt man H2O?", listOf("Sauerstoff", "Wasser", "Kohlendioxid", "Kochsalz"), 1),
    Question("s7", "Groesstes Landsäugetier der Welt?", listOf("Afrikanischer Elefant", "Nashorn", "Nilpferd", "Giraffe"), 0),
    Question("s8", "Welche Farbe entsteht aus Blau + Gelb?", listOf("Gruen", "Orange", "Lila", "Braun"), 0),
)
