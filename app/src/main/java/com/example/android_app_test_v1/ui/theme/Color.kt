package com.example.android_app_test_v1.ui.theme

import androidx.compose.ui.graphics.Color

/**
 * Semantische Farb-Tokens der App (V3 „Modern Ed-Tech", M3-Expressive-inspiriert) –
 * freundlich und kontrastreich für junge UND ältere Nutzer:innen.
 * In Composables nur über MaterialTheme.colorScheme / LocalExtendedColors nutzen,
 * nie hartkodierte Hex-Werte!
 */

// ---- Primärpalette Light (V3: Indigo-600 + weiche Flächen) ----
val LightPrimary = Color(0xFF4F46E5)
val LightOnPrimary = Color(0xFFFFFFFF)
val LightPrimaryContainer = Color(0xFFE0E7FF)
val LightSecondary = Color(0xFFF59E0B)        // Amber-Akzent
val LightOnSecondary = Color(0xFF1F2937)
val LightBackground = Color(0xFFF8FAFC)
val LightSurface = Color(0xFFFFFFFF)
val LightOnSurface = Color(0xFF0F172A)         // sehr dunkles Blau-Grau = hoher Kontrast
val LightCard = Color(0xFFF1F5F9)

// ---- Primärpalette Dark ----
val DarkPrimary = Color(0xFFA5B4FC)
val DarkOnPrimary = Color(0xFF1E1B4B)
val DarkPrimaryContainer = Color(0xFF3730A3)
val DarkSecondary = Color(0xFFFBBF24)
val DarkOnSecondary = Color(0xFF451A03)
val DarkBackground = Color(0xFF0B1020)
val DarkSurface = Color(0xFF111827)
val DarkOnSurface = Color(0xFFF1F5F9)
val DarkCard = Color(0xFF1E293B)

// ---- Semantisch: Erfolg/Fehler (in beiden Modi kontrastreich) ----
val SuccessLight = Color(0xFF16A34A)
val SuccessDark = Color(0xFF4ADE80)
val OnSuccess = Color(0xFFFFFFFF)
val ErrorLight = Color(0xFFDC2626)
val ErrorDark = Color(0xFFF87171)
val OnError = Color(0xFFFFFFFF)
