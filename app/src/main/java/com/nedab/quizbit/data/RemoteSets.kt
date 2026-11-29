package com.nedab.quizbit.data

import java.net.HttpURLConnection
import java.net.URL

/**
 * Online question sets from the community repo (nedab/quizbit-sets).
 *
 * The app is offline by default; the list is only fetched after the user explicitly
 * consents (settings dialog). All network access goes through [fetchText] with
 * timeouts and a hard size cap, on Dispatchers.IO. Parsing is pure (unit-testable).
 */
object RemoteSets {

    const val INDEX_URL = "https://raw.githubusercontent.com/nedab/quizbit-sets/main/sets/index.json"
    const val RAW_BASE = "https://raw.githubusercontent.com/nedab/quizbit-sets/main/"

    /** Hard caps so a broken/malicious endpoint can't exhaust memory. */
    const val MAX_INDEX_BYTES = 256 * 1024
    const val MAX_SET_BYTES = QuestionParser.MAX_CONTENT_CHARS

    /** One entry of the community index. [category] = folder slug in quizbit-sets. */
    data class RemoteSet(
        val file: String,
        val category: String,
        val name: String,
        val lang: String,
        val questions: Int,
        val qr: Int,
        val version: Int = 1,
        val level: String? = null,
    )

    /**
     * Parses sets/index.json (our own [SimpleJson], no external lib).
     * Unknown/missing fields are tolerated; malformed input -> empty list.
     */
    fun parseIndex(json: String): List<RemoteSet> {
        val root = runCatching { SimpleJson.parse(json) }.getOrNull() as? Map<*, *> ?: return emptyList()
        val sets = root["sets"] as? List<*> ?: return emptyList()
        return sets.mapNotNull { item ->
            val m = item as? Map<*, *> ?: return@mapNotNull null
            val file = m["file"]?.toString() ?: return@mapNotNull null
            // path safety: only relative paths inside sets/, no ".."
            if (!file.startsWith("sets/") || file.contains("..")) return@mapNotNull null
            RemoteSet(
                file = file,
                category = m["category"]?.toString() ?: "sonstiges",
                name = m["name"]?.toString() ?: file.substringAfterLast('/'),
                lang = m["lang"]?.toString() ?: "?",
                questions = (m["questions"] as? Number)?.toInt() ?: 0,
                qr = (m["qr"] as? Number)?.toInt() ?: 1,
                version = (m["version"] as? Number)?.toInt() ?: 1,
                level = m["level"]?.toString(),
            )
        }
    }

    /** Result of an index fetch: body + HTTP Last-Modified (for the "Stand" display). */
    data class IndexFetch(val body: String, val lastModified: String?)

    /** Fetches the index and returns body + Last-Modified header (null if absent). */
    @Throws(Exception::class)
    fun fetchIndex(url: String): IndexFetch {
        val conn = (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = 10_000
            readTimeout = 15_000
            setRequestProperty("User-Agent", "QuizBit/${BuildConfigSafe.version}")
        }
        val lastMod = conn.getHeaderField("Last-Modified")
        return IndexFetch(fetchText(url, MAX_INDEX_BYTES), lastMod)
    }

    /** Fetches [url] as UTF-8 text with timeouts and a byte cap. Throws on any failure. */
    @Throws(Exception::class)
    fun fetchText(url: String, maxBytes: Int): String {
        val conn = (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = 10_000
            readTimeout = 15_000
            setRequestProperty("User-Agent", "QuizBit/${BuildConfigSafe.version}")
            instanceFollowRedirects = true
        }
        conn.inputStream.use { input ->
            val buf = java.io.ByteArrayOutputStream()
            val tmp = ByteArray(8192)
            var total = 0
            while (true) {
                val n = input.read(tmp)
                if (n < 0) break
                total += n
                if (total > maxBytes) throw SecurityException("response too large (> $maxBytes bytes)")
                buf.write(tmp, 0, n)
            }
            return String(buf.toByteArray(), Charsets.UTF_8)
        }
    }

    /** URL of a set's CSV file inside a source. */
    fun setUrl(base: String, file: String) = base.trimEnd('/') + "/" + file

    /** Validates a custom source URL (must be a raw.githubusercontent.com base). */
    fun isValidSourceUrl(url: String): Boolean =
        url.startsWith("https://raw.githubusercontent.com/") && !url.contains("..")

    /** Index URL for a source base. */
    fun indexUrl(base: String) = base.trimEnd('/') + "/sets/index.json"
}

/** Build version without depending on generated BuildConfig in this file. */
private object BuildConfigSafe {
    val version: String get() = try {
        Class.forName("com.nedab.quizbit.BuildConfig").getField("VERSION_NAME").get(null) as String
    } catch (e: Exception) {
        "0.5"
    }
}
