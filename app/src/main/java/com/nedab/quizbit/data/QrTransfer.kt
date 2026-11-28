package com.nedab.quizbit.data

import java.util.zip.Deflater
import java.util.zip.Inflater

/**
 * QR-Code-Transfer-Protokoll (Stufe 1, lokal/offline – kein Internet, keine Cloud).
 *
 * Ein QR-Code fasst ~2.300 Bytes (Version 40, EC-Level M). Unser Set-Text wird deflate-komprimiert
 * und base64-kodiert, dann auf Chunks verteilt:
 * - klein genug: ein Code `LZQ1:<base64>`
 * - large: sequence `LZQ2:<i>/<n>:<hex-chunk>` (i = 1..n)
 *
 * [Assembler] sammelt gescannte Chunks und liefert das fertige Set erst, wenn alle Teile da sind
 * (duplicates are overwritten, inconsistent sequences rejected).
 *
 * Pure JVM classes (own hex codec, because minSdk 24 < java.util.Base64) -> fully unit-testable.
 */
object QrTransfer {
    /** Max hex chars per QR chunk (physical QR limit ~2.3 KB; cap is defense-in-depth). */
    const val MAX_CHUNK_HEX = 4_096
    /** Max parts per sequence (a set never needs more; protects the assembler). */
    const val MAX_TOTAL_PARTS = 512
    /** Max inflated bytes (zip-bomb guard before the parser limits apply). */
    const val MAX_INFLATED_BYTES = 8_000_000


    private const val PREFIX_SINGLE = "LZQ1:"
    private const val PREFIX_MULTI = "LZQ2:"

    /** Hex-Zeichen pro Chunk (1.100 hex = 550 Bytes → sicher unter QR-Byte-Mode V40-M mit 2.331 Bytes). */
    private const val CHUNK_HEX_CHARS = 1100

    /** A scanned QR code, decoded. */
    sealed interface ParsedChunk {
        data class Single(val payloadHex: String) : ParsedChunk
        data class Part(val index: Int, val total: Int, val payloadHex: String) : ParsedChunk
    }

    /** Result when a scanned chunk can be assembled. */
    data class Assembled(val text: String)

    /**
     * Encodes [text] (CSV/Markdown of a set) into a list of QR strings.
     * Result size = number of QR codes needed (for the display in the set detail).
     */
    fun encode(text: String): List<String> {
        val hex = deflate(text.toByteArray(Charsets.UTF_8)).toHex()
        if (hex.length <= CHUNK_HEX_CHARS + 32) return listOf(PREFIX_SINGLE + hex)
        val chunks = hex.chunked(CHUNK_HEX_CHARS)
        val total = chunks.size
        return chunks.mapIndexed { i, c -> "$PREFIX_MULTI${i + 1}/$total:$c" }
    }

    /** Parses a scanned QR string. null = not a valid LZQ code. */
    fun parseChunk(qr: String): ParsedChunk? {
        val q = qr.trim()
        if (q.startsWith(PREFIX_SINGLE)) {
            val payload = q.removePrefix(PREFIX_SINGLE)
            if (payload.length > MAX_CHUNK_HEX) return null // too large -> reject (defense-in-depth)
            return ParsedChunk.Single(payload)
        }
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
            val payload = rest.substring(colon + 1)
            if (payload.length > MAX_CHUNK_HEX) return null // einzelner Chunk zu groß -> ablehnen
            return ParsedChunk.Part(index = i, total = n, payloadHex = payload)
        }
        return null
    }

    /**
     * Collects scanned QR codes. [add] returns [Assembled] once the set is complete
     * (immediately for Single), else null. [progress] = "3/12" for the display.
     */
    class Assembler {
        private val parts = mutableMapOf<Int, String>()
        private var total = -1

        val progress: String get() = if (total <= 0) "" else "${parts.size}/$total"

        fun add(qr: String): Assembled? {
            when (val chunk = parseChunk(qr) ?: return null) {
                is ParsedChunk.Single ->
                    return Assembled(inflateCapped(chunk.payloadHex.hexToBytes()).toString(Charsets.UTF_8))
                is ParsedChunk.Part -> {
                    if (chunk.total > MAX_TOTAL_PARTS) return null // Sequenz zu groß -> ablehnen
                    if (total == -1) total = chunk.total
                    else if (total != chunk.total) return null // inkonsistente Sequenz
                    parts[chunk.index] = chunk.payloadHex
                    if (parts.size == total) {
                        if ((1..total).any { parts[it] == null }) return null
                        val hex = (1..total).joinToString("") { parts[it]!! }
                        return Assembled(inflateCapped(hex.hexToBytes()).toString(Charsets.UTF_8))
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

    /**
     * Inflate with an output cap (zip-bomb guard): a crafted QR sequence must not be able
     * to inflate to gigabytes in memory. Content is re-checked by the parser limits anyway
     * ([QuestionParser.MAX_CONTENT_CHARS]), this cap only protects the inflate step itself.
     */
    private fun inflateCapped(packed: ByteArray): ByteArray {
        val inf = Inflater()
        inf.setInput(packed)
        val buf = java.io.ByteArrayOutputStream()
        val tmp = ByteArray(8192)
        while (!inf.finished()) {
            val n = inf.inflate(tmp)
            if (n == 0) break
            buf.write(tmp, 0, n)
            if (buf.size() > MAX_INFLATED_BYTES) {
                inf.end()
                throw SecurityException("QR payload too large after inflate (> ${MAX_INFLATED_BYTES / 1_000_000} MB)")
            }
        }
        inf.end()
        return buf.toByteArray()
    }
}

/** Hex encoding (2 chars/byte) – simple and test-safe on JVM and Android. */
private fun ByteArray.toHex(): String = joinToString("") { "%02x".format(it) }

private fun String.hexToBytes(): ByteArray =
    chunked(2).map { it.toInt(16).toByte() }.toByteArray()
