package com.nedab.quizbit.ui

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import java.io.File

/**
 * Retro-arcade leaderboard image (User 2026-11-30): dark bg, neon-ish rows with medals,
 * shareable via FileProvider. Pure Canvas, no deps.
 */
object LeaderboardImage {

    fun render(context: Context, entries: List<RankedEntry>): File {
        val w = 1080
        val rowH = 110
        val h = 260 + entries.size * rowH + 60
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(0xFF0F172A.toInt()) // dark arcade bg
        val neon = 0xFF2DD4BF.toInt()
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = neon; textSize = 64f; textAlign = Paint.Align.CENTER
            typeface = android.graphics.Typeface.create(android.graphics.Typeface.MONOSPACE, android.graphics.Typeface.BOLD)
        }
        c.drawText("🏆 " + context.getString(com.nedab.quizbit.R.string.leaderboard), w / 2f, 120f, titlePaint)
        val rowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFFFFFFF.toInt(); textSize = 44f; typeface = android.graphics.Typeface.create(android.graphics.Typeface.MONOSPACE, android.graphics.Typeface.NORMAL) }
        val medalPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { textSize = 56f }
        val ptsPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = neon; textSize = 40f; textAlign = Paint.Align.RIGHT; typeface = android.graphics.Typeface.create(android.graphics.Typeface.MONOSPACE, android.graphics.Typeface.BOLD) }
        entries.forEachIndexed { i, e ->
            val y = 220f + i * rowH
            c.drawText(e.medalOrRank, 60f, y + 50f, medalPaint)
            c.drawText(e.row.name.take(24), 170f, y + 50f, rowPaint)
            c.drawText(context.getString(com.nedab.quizbit.R.string.points, e.row.points), w - 60f, y + 50f, ptsPaint)
            c.drawLine(60f, y + rowH - 14f, w - 60f, y + rowH - 14f, Paint().apply { color = 0xFF334155.toInt(); strokeWidth = 2f })
        }
        val dir = File(context.cacheDir, "share").apply { mkdirs() }
        val file = File(dir, "quizbit-leaderboard.png")
        file.outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        return file
    }
}
