package com.nedab.quizbit.data

/**
 * Minimal, safe JSON parser (read-only) in pure Kotlin – no external library.
 *
 * Safety: nesting is limited to [MAX_DEPTH] (throws [JsonException]) so maliciously deep
 * JSON cannot cause a StackOverflow. Fully usable on the JVM (unit tests) and on Android.
 */
object SimpleJson {

    /** Maximale Verschachtelungstiefe von Objekten/Arrays. */
    const val MAX_DEPTH = 64

    class JsonException(message: String) : Exception(message)

    /** Parst einen JSON-Text zu Map / List / String / Double / Boolean / null. */
    fun parse(text: String): Any? {
        val p = Parser(text)
        p.skipWs()
        val value = p.parseValue(0)
        p.skipWs()
        if (!p.atEnd()) throw JsonException("Unerwartete Zeichen nach dem JSON-Wert (Position ${p.pos}).")
        return value
    }

    /** Serializes a string list as a JSON array (correct escaping). */
    fun listToJson(list: List<String>): String =
        list.joinToString(prefix = "[", separator = ",", postfix = "]") { escape(it) }

    /** Reads a JSON array of strings back (for the Room type converter). */
    fun jsonToList(json: String): List<String> {
        val v = parse(json)
        if (v !is List<*>) throw JsonException("Kein JSON-Array.")
        return v.filterIsInstance<String>()
    }

    /** Serializes a string map as a JSON object (correct escaping). */
    fun writeMap(map: Map<String, Any>): String {
        fun esc(v: String) = v.replace("\\", "\\\\").replace("\"", "\\\"")
        return map.entries.joinToString(",", "{", "}") { (k, v) -> "\"${esc(k)}\":${if (v is Number || v is Boolean) v else "\"${esc(v.toString())}\""}" }
    }

    private fun escape(s: String): String = buildString(s.length + 2) {
        append('"')
        for (c in s) {
            when (c) {
                '"' -> append("\\\"")
                '\\' -> append("\\\\")
                '\n' -> append("\\n")
                '\r' -> append("\\r")
                '\t' -> append("\\t")
                else -> append(c)
            }
        }
        append('"')
    }

    // ---------------------------------------------------------- Parser

    private class Parser(private val s: String) {
        var pos = 0
            private set

        fun atEnd() = pos >= s.length

        fun skipWs() {
            while (pos < s.length && s[pos].isWhitespace()) pos++
        }

        fun parseValue(depth: Int): Any? {
            if (depth > MAX_DEPTH) throw JsonException("Zu tief verschachtelt (max. $MAX_DEPTH Ebenen).")
            skipWs()
            if (atEnd()) throw JsonException("Unerwartetes Dateiende.")
            return when (val c = s[pos]) {
                '{' -> parseObject(depth)
                '[' -> parseArray(depth)
                '"' -> parseString()
                't' -> parseLiteral("true", true)
                'f' -> parseLiteral("false", false)
                'n' -> parseLiteral("null", null)
                else -> if (c == '-' || c.isDigit()) parseNumber() else throw JsonException("Ungültiges Zeichen '$c' (Position $pos).")
            }
        }

        private fun parseObject(depth: Int): Map<String, Any?> {
            pos++ // '{'
            val map = mutableMapOf<String, Any?>()
            skipWs()
            if (pos < s.length && s[pos] == '}') { pos++; return map }
            while (true) {
                skipWs()
                if (atEnd() || s[pos] != '"') throw JsonException("Schlüssel (String) erwartet (Position $pos).")
                val key = parseString()
                skipWs()
                if (atEnd() || s[pos] != ':') throw JsonException("':' erwartet (Position $pos).")
                pos++
                map[key] = parseValue(depth + 1)
                skipWs()
                if (atEnd()) throw JsonException("Ungültiges Objekt (Dateiende).")
                when (s[pos]) {
                    ',' -> pos++
                    '}' -> { pos++; return map }
                    else -> throw JsonException("',' oder '}' erwartet (Position $pos).")
                }
            }
        }

        private fun parseArray(depth: Int): List<Any?> {
            pos++ // '['
            val list = mutableListOf<Any?>()
            skipWs()
            if (pos < s.length && s[pos] == ']') { pos++; return list }
            while (true) {
                list.add(parseValue(depth + 1))
                skipWs()
                if (atEnd()) throw JsonException("Ungültiges Array (Dateiende).")
                when (s[pos]) {
                    ',' -> pos++
                    ']' -> { pos++; return list }
                    else -> throw JsonException("',' oder ']' erwartet (Position $pos).")
                }
            }
        }

        private fun parseString(): String {
            pos++ // '"'
            val sb = StringBuilder()
            while (true) {
                if (atEnd()) throw JsonException("Nicht geschlossener String.")
                val c = s[pos++]
                when (c) {
                    '"' -> return sb.toString()
                    '\\' -> {
                        if (atEnd()) throw JsonException("Ungültiges Escape am Dateiende.")
                        when (val e = s[pos++]) {
                            '"' -> sb.append('"')
                            '\\' -> sb.append('\\')
                            '/' -> sb.append('/')
                            'b' -> sb.append('\b')
                            'f' -> sb.append('')
                            'n' -> sb.append('\n')
                            'r' -> sb.append('\r')
                            't' -> sb.append('\t')
                            'u' -> {
                                if (pos + 4 > s.length) throw JsonException("Ungültiges \\u-Escape.")
                                val hex = s.substring(pos, pos + 4)
                                pos += 4
                                sb.append(hex.toInt(16).toChar())
                            }
                            else -> throw JsonException("Ungültiges Escape '\\$e'.")
                        }
                    }
                    else -> sb.append(c)
                }
            }
        }

        private fun parseLiteral(lit: String, value: Any?): Any? {
            if (s.regionMatches(pos, lit, 0, lit.length)) {
                pos += lit.length
                return value
            }
            throw JsonException("Ungültiges Literal (Position $pos).")
        }

        private fun parseNumber(): Double {
            val start = pos
            if (pos < s.length && s[pos] == '-') pos++
            while (pos < s.length && (s[pos].isDigit() || s[pos] in ".eE+-")) pos++
            if (start == pos) throw JsonException("Ungültige Zahl (Position $start).")
            return s.substring(start, pos).toDoubleOrNull()
                ?: throw JsonException("Ungültige Zahl (Position $start).")
        }
    }
}
