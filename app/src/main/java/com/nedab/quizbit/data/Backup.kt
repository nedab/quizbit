package com.nedab.quizbit.data

import android.content.Context
import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

/**
 * Full backup of ALL sets as one ZIP (one CSV per set) – shareable via ShareSheet
 * (WhatsApp, mail, Drive …) for backup or transfer to another device (user request 2026-11-29).
 * Import side: [readZipEntries] returns (entryName, content) pairs; each entry goes through the
 * hardened parser, so a malicious zip can't inject anything (per-entry size caps apply).
 */
object Backup {

    const val BACKUP_NAME = "quizbit-backup.zip"
    const val MAX_ZIP_BYTES = 5 * 1024 * 1024        // same cap as single files
    const val MAX_ENTRY_CHARS = QuestionParser.MAX_CONTENT_CHARS

    /** Writes all sets as CSV entries into cacheDir/export/quizbit-backup.zip. Returns the file. */
    fun exportAllZip(context: Context, setsWithQuestions: List<Pair<QuestionSetEntity, List<QuestionEntity>>>): File {
        val dir = File(context.cacheDir, "export").apply { mkdirs() }
        val file = File(dir, BACKUP_NAME)
        ZipOutputStream(file.outputStream()).use { zip ->
            val usedNames = mutableSetOf<String>()
            for ((set, questions) in setsWithQuestions) {
                val base = set.name.replace(Regex("[^A-Za-z0-9._-]"), "_").ifBlank { "set" }.take(60)
                var name = "$base.csv"
                var i = 2
                while (!usedNames.add(name)) name = "$base-$i.csv"; i++
                val csv = SetExporter.export(set.name, questions, SetExporter.Format.CSV)
                zip.putNextEntry(ZipEntry(name))
                zip.write(csv.toByteArray(Charsets.UTF_8))
                zip.closeEntry()
            }
        }
        return file
    }

    /**
     * Reads a backup zip safely: total size cap, per-entry char cap, no path traversal
     * (entry names are sanitized to plain file names), entries parsed later by QuestionParser.
     */
    @Throws(Exception::class)
    fun readZipEntries(bytes: ByteArray): List<Pair<String, String>> {
        if (bytes.size > MAX_ZIP_BYTES) throw SecurityException("zip too large")
        val out = mutableListOf<Pair<String, String>>()
        ZipInputStream(bytes.inputStream()).use { zip ->
            var entry: ZipEntry?
            while (zip.nextEntry.also { entry = it } != null) {
                val e = entry!!
                // no path traversal, only plain csv names
                val safeName = e.name.substringAfterLast('/').takeIf { it.isNotBlank() && !it.contains("..") } ?: continue
                if (!safeName.endsWith(".csv", ignoreCase = true)) continue
                val content = zip.readBytes().toString(Charsets.UTF_8)
                if (content.length > MAX_ENTRY_CHARS) continue
                out.add(safeName to content)
            }
        }
        return out
    }
}
