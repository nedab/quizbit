package com.nedab.quizbit.ui

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import com.nedab.quizbit.R
import java.io.File

/**
 * Ad-hoc result image (score card) for sharing after a quiz (User 2026-11-30):
 * white card, trophy icon, big score, percent, set name, timestamp – rendered with Canvas,
 * no Compose, no deps. Written to cacheDir/share/ and shared via FileProvider.
 */
object ScoreCard {

    fun render(context: Context, correct: Int, total: Int, setName: String, stamp: String): File {
        val w = 1080
        val h = 720
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(android.graphics.Color.WHITE)

        val primary = com.nedab.quizbit.ui.theme.LightPrimary.value.toInt()
        val ink = com.nedab.quizbit.ui.theme.LightOnSurface.value.toInt()

        // card
        val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFFFF7ED.toInt() }
        c.drawRoundRect(RectF(40f, 40f, w - 40f, h - 40f), 48f, 48f, cardPaint)

        // trophy icon (tinted primary) centered top
        val icon = BitmapFactory.decodeResource(context.resources, R.drawable.ic_trophy)
        val size = 160
        val tinted = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val tc = Canvas(tinted)
        val tp = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            colorFilter = android.graphics.PorterDuffColorFilter(primary, android.graphics.PorterDuff.Mode.SRC_IN)
        }
        tc.drawBitmap(Bitmap.createScaledBitmap(icon, size, size, true), 0f, 0f, tp)
        c.drawBitmap(tinted, (w - size) / 2f, 90f, null)

        val center = Paint(Paint.ANTI_ALIAS_FLAG).apply { textAlign = Paint.Align.CENTER }
        val scorePaint = Paint(center).apply {
            color = primary; textSize = 130f
            typeface = android.graphics.Typeface.create(android.graphics.Typeface.DEFAULT, android.graphics.Typeface.BOLD)
        }
        val pct = if (total > 0) correct * 100 / total else 0
        c.drawText("$correct / $total", w / 2f, 380f, scorePaint)
        val subPaint = Paint(center).apply { color = ink; textSize = 52f }
        c.drawText("$pct % richtig", w / 2f, 450f, subPaint)
        if (setName.isNotBlank()) c.drawText(setName.take(40), w / 2f, 520f, subPaint)
        val stampPaint = Paint(center).apply { color = 0xFF57534E.toInt(); textSize = 34f }
        c.drawText(stamp, w / 2f, 620f, stampPaint)
        c.drawText(context.getString(R.string.app_name), w / 2f, 680f, stampPaint)

        val dir = File(context.cacheDir, "share").apply { mkdirs() }
        val file = File(dir, "quizbit-score.png")
        file.outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        return file
    }
}
