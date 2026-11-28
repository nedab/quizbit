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
