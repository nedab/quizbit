package com.example.android_app_test_v1.data

import java.util.zip.Deflater
import java.util.zip.Inflater

/**
 * QR-Code-Transfer-Protokoll (Stufe 1, lokal/offline – kein Internet, keine Cloud).
 *
 * Ein QR-Code fasst ~2.300 Bytes (Version 40, EC-Level M). Unser Set-Text wird deflate-komprimiert
 * und base64-kodiert, dann auf Chunks verteilt:
 * - klein genug: ein Code `LZQ1:<base64>`
 * - groß: Sequenz `LZQ2:<i>/<n>:<base64-chunk>` (i = 1..n)
 *
 * [Assembler] sammelt gescannte Chunks und liefert das fertige Set erst, wenn alle Teile da sind
 * (Duplikate werden überschrieben, inkonsistente Sequenzen abgelehnt).
 *
 * Reine JVM-Klassen (eigene Base64, weil minSdk 24 < java.util.Base64) → vollständig per Unit-Test prüfbar.
 */
object QrTransfer {

    private const val PREFIX_SINGLE = "LZQ1:"
    private const val PREFIX_MULTI = "LZQ2:"

    /** Hex-Zeichen pro Chunk (1.100 hex = 550 Bytes → sicher unter QR-Byte-Mode V40-M mit 2.331 Bytes). */
    private const val CHUNK_HEX_CHARS = 1100

    /** Ein gescannter QR-Code, dekodiert. */
    sealed interface ParsedChunk {
        data class Single(val payloadHex: String) : ParsedChunk
        data class Part(val index: Int, val total: Int, val payloadHex: String) : ParsedChunk
    }

    /** Ergebnis, wenn ein Scan-Chunk zusammengesetzt werden kann. */
    data class Assembled(val text: String)

    /**
     * Kodiert [text] (CSV/Markdown eines Sets) in eine Liste von QR-Strings.
     * Ergebnisgröße = Anzahl der nötigen QR-Codes (für die Anzeige im Set-Detail).
     */
    fun encode(text: String): List<String> {
        val hex = deflate(text.toByteArray(Charsets.UTF_8)).toHex()
        if (hex.length <= CHUNK_HEX_CHARS + 32) return listOf(PREFIX_SINGLE + hex)
        val chunks = hex.chunked(CHUNK_HEX_CHARS)
        val total = chunks.size
        return chunks.mapIndexed { i, c -> "$PREFIX_MULTI${i + 1}/$total:$c" }
    }

    /** Parst einen gescannten QR-String. null = kein gültiger LZQ-Code. */
    fun parseChunk(qr: String): ParsedChunk? {
        val q = qr.trim()
        if (q.startsWith(PREFIX_SINGLE)) return ParsedChunk.Single(q.removePrefix(PREFIX_SINGLE))
        if (q.startsWith(PREFIX_MULTI)) {
            // LZQ2:<i>/<n>:<payload>
            val rest = q.removePrefix(PREFIX_MULTI)
            val colon = rest.indexOf(':')
            if (colon < 0) return null
            val head = rest.substring(0, colon)
            val slash = head.indexOf('/')
            if (slash < 0) return null
            val i = head.substring(0, slash).toIntOrNull() ?: return null
            val n = head.substring(slash + 1).toIntOrNull() ?: return null
            if (i !in 1..n || n < 2) return null
            return ParsedChunk.Part(index = i, total = n, payloadHex = rest.substring(colon + 1))
        }
        return null
    }

    /**
     * Sammelt gescannte QR-Codes. [add] liefert [Assembled], sobald das Set komplett ist
     * (bei Single sofort), sonst null. [progress] = „3/12" für die Anzeige.
     */
    class Assembler {
        private val parts = mutableMapOf<Int, String>()
        private var total = -1

        val progress: String get() = if (total <= 0) "" else "${parts.size}/$total"

        fun add(qr: String): Assembled? {
            when (val chunk = parseChunk(qr) ?: return null) {
                is ParsedChunk.Single ->
                    return Assembled(inflate(chunk.payloadHex.hexToBytes()).toString(Charsets.UTF_8))
                is ParsedChunk.Part -> {
                    if (total == -1) total = chunk.total
                    else if (total != chunk.total) return null // inkonsistente Sequenz
                    parts[chunk.index] = chunk.payloadHex
                    if (parts.size == total) {
                        if ((1..total).any { parts[it] == null }) return null
                        val hex = (1..total).joinToString("") { parts[it]!! }
                        return Assembled(inflate(hex.hexToBytes()).toString(Charsets.UTF_8))
                    }
                }
            }
            return null
        }
    }

    private fun deflate(raw: ByteArray): ByteArray {
        val d = Deflater(Deflater.BEST_COMPRESSION)
        d.setInput(raw)
        d.finish()
        val out = ByteArray(raw.size + 1024)
        val n = d.deflate(out)
        d.end()
        return out.copyOf(n)
    }

    private fun inflate(packed: ByteArray): ByteArray {
        val inf = Inflater()
        inf.setInput(packed)
        val buf = java.io.ByteArrayOutputStream()
        val tmp = ByteArray(8192)
        while (!inf.finished()) {
            val n = inf.inflate(tmp)
            if (n == 0) break
            buf.write(tmp, 0, n)
        }
        inf.end()
        return buf.toByteArray()
    }
}

/** Hex-Kodierung (2 Zeichen/Byte) – simpel und auf JVM wie Android fehlerfrei testbar. */
private fun ByteArray.toHex(): String = joinToString("") { "%02x".format(it) }

private fun String.hexToBytes(): ByteArray =
    chunked(2).map { it.toInt(16).toByte() }.toByteArray()
