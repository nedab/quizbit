package com.example.android_app_test_v1.ui.theme

import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/**
 * Erweiterte, semantische Farben (über MaterialTheme hinaus):
 * Erfolg/Fehler und Karten-Hintergrund. Werden vom Theme über
 * [LocalExtendedColors] bereitgestellt – nie hartkodiert in Composables verwenden.
 */
data class ExtendedColors(
    val success: Color,
    val onSuccess: Color,
    val error: Color,
    val onError: Color,
    val card: Color,
)

/** Zugriff in Composables: `val colors = LocalExtendedColors.current` */
val LocalExtendedColors = staticCompositionLocalOf {
    ExtendedColors(
        success = SuccessLight,
        onSuccess = OnSuccess,
        error = ErrorLight,
        onError = OnError,
        card = LightCard,
    )
}
