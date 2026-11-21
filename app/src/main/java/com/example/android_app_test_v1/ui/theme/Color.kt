package com.example.android_app_test_v1.ui.theme

import androidx.compose.ui.graphics.Color

/**
 * Semantische Farb-Tokens der App – freundlich und kontrastreich
 * (Zielgruppe: Jugendliche UND ältere Nutzer:innen).
 * In Composables nur über MaterialTheme.colorScheme / LocalExtendedColors nutzen,
 * nie hartkodierte Hex-Werte!
 */

// ---- Primärpalette Light ----
val LightPrimary = Color(0xFF4361EE)          // Indigo-Blau, freundlich
val LightOnPrimary = Color(0xFFFFFFFF)
val LightPrimaryContainer = Color(0xFFDDE3FF)
val LightSecondary = Color(0xFF00897B)        // Teal
val LightOnSecondary = Color(0xFFFFFFFF)
val LightBackground = Color(0xFFF6F7FB)
val LightSurface = Color(0xFFFFFFFF)
val LightOnSurface = Color(0xFF1A1B25)         // sehr dunkles Grau = hoher Kontrast
val LightCard = Color(0xFFEEF1FB)

// ---- Primärpalette Dark ----
val DarkPrimary = Color(0xFFAAB9FF)
val DarkOnPrimary = Color(0xFF0B1B66)
val DarkPrimaryContainer = Color(0xFF2A3A8F)
val DarkSecondary = Color(0xFF80CBC4)
val DarkOnSecondary = Color(0xFF00332C)
val DarkBackground = Color(0xFF0F1017)
val DarkSurface = Color(0xFF14151D)
val DarkOnSurface = Color(0xFFF2F3FA)
val DarkCard = Color(0xFF1E2130)

// ---- Semantisch: Erfolg/Fehler (in beiden Modi kontrastreich) ----
val SuccessLight = Color(0xFF2E9E5B)
val SuccessDark = Color(0xFF6FDB9B)
val OnSuccess = Color(0xFFFFFFFF)
val ErrorLight = Color(0xFFD64545)
val ErrorDark = Color(0xFFFF8A8A)
val OnError = Color(0xFFFFFFFF)
