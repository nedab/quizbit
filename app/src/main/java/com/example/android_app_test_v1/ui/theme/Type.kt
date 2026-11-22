package com.example.android_app_test_v1.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

/**
 * Typo-Skala der App: Nur `bodyLarge` wird überschrieben (17 sp statt M3-Standard 16 sp –
 * besser lesbar für ältere Nutzer:innen und bei großer System-Schrift; skaliert weiterhin
 * mit der Systemeinstellung). Alle anderen Stile kommen direkt von Material 3 (kontrastgeprüft).
 */
val Typography = Typography(
    bodyLarge = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Normal,
        fontSize = 17.sp,
        lineHeight = 26.sp,
        letterSpacing = 0.3.sp
    )
)