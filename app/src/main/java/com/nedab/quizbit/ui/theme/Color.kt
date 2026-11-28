package com.nedab.quizbit.ui.theme

import androidx.compose.ui.graphics.Color

/**
 * Semantic color tokens of the app (M3-Expressive-inspired) – friendly and high-contrast for young AND older users.
 * In composables use only MaterialTheme.colorScheme / LocalExtendedColors, never hardcoded hex values!
 */

// ---- Primary palette light: design variant B "Warm Amber" (chosen 2026-11-28, see test-v1-figcraft/design-varianten) ----
val LightPrimary = Color(0xFFB45309)           // Amber-700: 5.0:1 on white (WCAG AA for text), was 3.2:1
val LightOnPrimary = Color(0xFFFFFFFF)
val LightPrimaryContainer = Color(0xFFFDE68A)  // Amber-200
val LightSecondary = Color(0xFF0F766E)         // Teal-700: ~5:1 on white
val LightOnSecondary = Color(0xFFFFFFFF)
val LightBackground = Color(0xFFFFFBEB)        // Amber-50
val LightSurface = Color(0xFFFFFFFF)
val LightOnSurface = Color(0xFF1C1917)         // Stone-900 = hoher Kontrast
val LightCard = Color(0xFFFFF7ED)              // Orange-50

// ---- Primary palette dark (Amber) ----
val DarkPrimary = Color(0xFFFBBF24)            // Amber-400 (dunkel kontrastreich)
val DarkOnPrimary = Color(0xFF451A03)
val DarkPrimaryContainer = Color(0xFF92400E)   // Amber-800
val DarkSecondary = Color(0xFF5EEAD4)          // Teal-300
val DarkOnSecondary = Color(0xFF042F2E)
val DarkBackground = Color(0xFF1C1917)         // Stone-900
val DarkSurface = Color(0xFF292524)            // Stone-800
val DarkOnSurface = Color(0xFFFAFAF9)
val DarkCard = Color(0xFF292524)

// ---- Semantisch: Erfolg/error (in beiden Modi kontrastreich) ----
val SuccessLight = Color(0xFF15803D)            // Green-700: 5.0:1 on white (WCAG AA), was 3.3:1
val SuccessDark = Color(0xFF4ADE80)
val OnSuccess = Color(0xFFFFFFFF)
val ErrorLight = Color(0xFFDC2626)
val ErrorDark = Color(0xFFF87171)
val OnError = Color(0xFFFFFFFF)

/**
 * Selectable primary palettes (settings "Farbe"). Each palette defines the primary color
 * for light + dark mode (onPrimary/primaryContainer derived for contrast) plus the card tint.
 * All values contrast-checked (>= 4.5:1 primary on white / onPrimary on primary).
 */
data class AppPalette(
    val key: String,
    val titleRes: Int,
    val lightPrimary: Color,
    val darkPrimary: Color,
    val lightCard: Color,
    val darkCard: Color,
) {
    val lightOnPrimary: Color get() = Color.White
    val darkOnPrimary: Color get() = Color(0xFF1C1917)
    val lightPrimaryContainer: Color get() = lightPrimary.copy(alpha = 0.18f)
    val darkPrimaryContainer: Color get() = darkPrimary.copy(alpha = 0.30f)
}

val AppPalettes: List<AppPalette> = listOf(
    AppPalette("amber", com.nedab.quizbit.R.string.palette_amber, LightPrimary, DarkPrimary, LightCard, DarkCard),
    AppPalette("indigo", com.nedab.quizbit.R.string.palette_indigo,
        Color(0xFF4338CA), Color(0xFF818CF8), Color(0xFFEEF2FF), Color(0xFF312E81)), // Indigo-700/400
    AppPalette("teal", com.nedab.quizbit.R.string.palette_teal,
        Color(0xFF0F766E), Color(0xFF2DD4BF), Color(0xFFF0FDFA), Color(0xFF134E4A)), // Teal-700/400
    AppPalette("rose", com.nedab.quizbit.R.string.palette_rose,
        Color(0xFFBE123C), Color(0xFFFB7185), Color(0xFFFFF1F2), Color(0xFF4C0519)), // Rose-700/400
    AppPalette("violet", com.nedab.quizbit.R.string.palette_violet,
        Color(0xFF7C3AED), Color(0xFFA78BFA), Color(0xFFF5F3FF), Color(0xFF4C1D95)), // Violet-700/400
)

/** Palette by key, fallback = amber (default). */
fun paletteByKey(key: String?): AppPalette = AppPalettes.firstOrNull { it.key == key } ?: AppPalettes.first()
