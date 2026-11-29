package com.nedab.quizbit.ui

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.compose.ui.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import androidx.core.content.ContextCompat
import com.nedab.quizbit.R
import com.nedab.quizbit.ui.theme.DarkBackground
import com.nedab.quizbit.ui.theme.DarkCard
import com.nedab.quizbit.ui.theme.DarkOnSurface
import com.nedab.quizbit.ui.theme.DarkPrimary
import com.nedab.quizbit.ui.theme.LightBackground
import com.nedab.quizbit.ui.theme.LightCard
import com.nedab.quizbit.ui.theme.LightOnSurface
import com.nedab.quizbit.ui.theme.LightPrimary
import java.io.File

/**
 * Renders the share card (result after a round) as a PNG with [Canvas] – no Compose,
 * no new dependency, works on every API level and is deterministic (good for tests).
 *
 * The card is language-neutral by design: score as numbers, app name as brand text,
 * streak as flame + number (icons carry meaning, not baked-in words beyond the brand).
 * Colors come from the theme constants (same palette as the app).
 */
object ShareCardRenderer {

    private const val WIDTH = 1080
    private const val HEIGHT = 1080

    /**
     * Renders the card and writes it to `cacheDir/share/quizbit_result.png`.
     * Always light design (white card on amber bg) – reads well everywhere, incl. dark-mode chats
     * and print (user feedback 2026-11-28: dark variant looked bad). [dark] is kept for API compat.
     * @return the written file (for FileProvider + share sheet)
     */
    fun render(context: Context, correct: Int, total: Int, streak: Int, setName: String, dark: Boolean, badgeIconRes: List<Int> = emptyList(), photo: android.graphics.Bitmap? = null): File {
        val bg = LightBackground
        val card = Color.White
        val onSurface = LightOnSurface
        val primary = LightPrimary

        val bmp = Bitmap.createBitmap(WIDTH, HEIGHT, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        canvas.drawColor(bg.value.toInt())

        // card body
        val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = card.value.toInt() }
        val margin = 60f
        canvas.drawRoundRect(RectF(margin, margin, WIDTH - margin, HEIGHT - margin), 48f, 48f, cardPaint)

        // logo badge: rounded square in primary + "Q" (text on the card is fine – the launcher icon stays text-free)
        val badgePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = primary.value.toInt() }
        val badgeSize = 180f
        val badgeLeft = (WIDTH - badgeSize) / 2f
        canvas.drawRoundRect(RectF(badgeLeft, 140f, badgeLeft + badgeSize, 140f + badgeSize), 44f, 44f, badgePaint)
        val qPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.WHITE
            textSize = 110f
            textAlign = Paint.Align.CENTER
            typeface = android.graphics.Typeface.create(android.graphics.Typeface.DEFAULT, android.graphics.Typeface.BOLD)
        }
        canvas.drawText("Q", WIDTH / 2f, 140f + badgeSize / 2f + 40f, qPaint)

        // app name
        val brandPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = onSurface.value.toInt()
            textSize = 56f
            textAlign = Paint.Align.CENTER
            typeface = android.graphics.Typeface.create(android.graphics.Typeface.DEFAULT, android.graphics.Typeface.BOLD)
        }
        // optional selfie in a white fair-style frame (user request 2026-11-29)
        var textOffset = 0f
        if (photo != null) {
            val frame = RectF(110f, 250f, WIDTH - 110f, 700f)
            val framePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = android.graphics.Color.WHITE }
            canvas.drawRoundRect(frame, 28f, 28f, framePaint)
            val src = android.graphics.Bitmap.createScaledBitmap(photo, 900, 900, true)
            val shader = android.graphics.BitmapShader(src, android.graphics.Shader.TileMode.CLAMP, android.graphics.Shader.TileMode.CLAMP)
            val photoPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.shader = shader }
            val inner = RectF(frame.left + 14f, frame.top + 14f, frame.right - 14f, frame.bottom - 14f)
            canvas.drawRoundRect(inner, 20f, 20f, photoPaint)
            textOffset = 500f
        }
        canvas.drawText(context.getString(R.string.app_name), WIDTH / 2f, 420f + textOffset, brandPaint)

        // big score
        val scorePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = primary.value.toInt()
            textSize = 150f
            textAlign = Paint.Align.CENTER
            typeface = android.graphics.Typeface.create(android.graphics.Typeface.DEFAULT, android.graphics.Typeface.BOLD)
        }
        canvas.drawText("$correct / $total", WIDTH / 2f, 620f + textOffset, scorePaint)

        // score label (localized)
        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = onSurface.value.toInt()
            textSize = 44f
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(context.getString(R.string.correct_of, correct, total), WIDTH / 2f, 690f + textOffset, labelPaint)

        // streak + set name
        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = onSurface.value.toInt()
            textSize = 48f
            textAlign = Paint.Align.CENTER
        }
        val streakText = "🔥 " + context.getString(R.string.streak_days, streak)
        canvas.drawText(streakText, WIDTH / 2f, 800f + textOffset, subPaint)
        if (setName.isNotBlank()) {
            canvas.drawText(setName.take(40), WIDTH / 2f, 880f + textOffset * 0.35f, subPaint)
        }

        // earned badges as icons (language-neutral) above the link – spontaneous "schicke Badges" (user todo 2026-11-28)
        if (badgeIconRes.isNotEmpty()) {
            val iconSize = 64
            val gap = 24
            val totalW = badgeIconRes.size * iconSize + (badgeIconRes.size - 1) * gap
            var x = (WIDTH - totalW) / 2f
            badgeIconRes.take(5).forEach { resId ->
                val d = ContextCompat.getDrawable(context, resId) ?: return@forEach
                d.setBounds(x.toInt(), 920 - iconSize, (x + iconSize).toInt(), 920)
                d.draw(canvas)
                x += iconSize + gap
            }
        }

        // app link at the bottom – every shared card advertises the app (user request 2026-11-28)
        val linkPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = primary.value.toInt()
            textSize = 34f
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(AppLinks.RELEASES_URL.removePrefix("https://"), WIDTH / 2f, 1000f, linkPaint)

        val dir = File(context.cacheDir, "share").apply { mkdirs() }
        val file = File(dir, "quizbit_result.png")
        file.outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        return file
    }
}
