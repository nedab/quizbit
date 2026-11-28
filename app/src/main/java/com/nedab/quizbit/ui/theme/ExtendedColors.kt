package com.nedab.quizbit.ui.theme

import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/**
 * Extended semantic colors (beyond MaterialTheme):
 * success/error and card background. Provided by the theme via
 * [LocalExtendedColors] bereitgestellt – never hartkodiert in Composables verwenden.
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
