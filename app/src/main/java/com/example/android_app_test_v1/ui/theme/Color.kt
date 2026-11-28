package com.example.android_app_test_v1.ui.theme

import androidx.compose.ui.graphics.Color

/**
 * Semantische Farb-Tokens der App (V3 „Modern Ed-Tech", M3-Expressive-inspiriert) –
 * freundlich und kontrastreich für junge UND ältere Nutzer:innen.
 * In Composables nur über MaterialTheme.colorScheme / LocalExtendedColors nutzen,
 * nie hartkodierte Hex-Werte!
 */

// ---- Primärpalette Light: Design-Variante B „Warm Amber" (ausgewählt 2026-11-28, siehe test-v1-figcraft/design-varianten) ----
val LightPrimary = Color(0xFFD97706)           // Amber-600
val LightOnPrimary = Color(0xFFFFFFFF)
val LightPrimaryContainer = Color(0xFFFDE68A)  // Amber-200
val LightSecondary = Color(0xFF0D9488)         // Teal-Akzent (aus Variante B)
val LightOnSecondary = Color(0xFFFFFFFF)
val LightBackground = Color(0xFFFFFBEB)        // Amber-50
val LightSurface = Color(0xFFFFFFFF)
val LightOnSurface = Color(0xFF1C1917)         // Stone-900 = hoher Kontrast
val LightCard = Color(0xFFFFF7ED)              // Orange-50

// ---- Primärpalette Dark (Amber) ----
val DarkPrimary = Color(0xFFFBBF24)            // Amber-400 (dunkel kontrastreich)
val DarkOnPrimary = Color(0xFF451A03)
val DarkPrimaryContainer = Color(0xFF92400E)   // Amber-800
val DarkSecondary = Color(0xFF5EEAD4)          // Teal-300
val DarkOnSecondary = Color(0xFF042F2E)
val DarkBackground = Color(0xFF1C1917)         // Stone-900
val DarkSurface = Color(0xFF292524)            // Stone-800
val DarkOnSurface = Color(0xFFFAFAF9)
val DarkCard = Color(0xFF292524)

// ---- Semantisch: Erfolg/Fehler (in beiden Modi kontrastreich) ----
val SuccessLight = Color(0xFF16A34A)
val SuccessDark = Color(0xFF4ADE80)
val OnSuccess = Color(0xFFFFFFFF)
val ErrorLight = Color(0xFFDC2626)
val ErrorDark = Color(0xFFF87171)
val OnError = Color(0xFFFFFFFF)
