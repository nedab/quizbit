package com.nedab.quizbit.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

private fun darkSchemeFor(p: AppPalette) = darkColorScheme(
    primary = p.darkPrimary,
    onPrimary = p.darkOnPrimary,
    primaryContainer = p.darkPrimaryContainer,
    secondary = DarkSecondary,
    onSecondary = DarkOnSecondary,
    background = DarkBackground,
    surface = DarkSurface,
    onSurface = DarkOnSurface,
)

private fun lightSchemeFor(p: AppPalette) = lightColorScheme(
    primary = p.lightPrimary,
    onPrimary = p.lightOnPrimary,
    primaryContainer = p.lightPrimaryContainer,
    secondary = LightSecondary,
    onSecondary = LightOnSecondary,
    background = LightBackground,
    surface = LightSurface,
    onSurface = LightOnSurface,
)

/** Central corner radii – design variant B "Warm Amber" (2026-11-28): soft, radius 16 (instead of 28). */
private val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(14.dp),
    extraLarge = RoundedCornerShape(16.dp),
)

@Composable
fun Androidapptestv1Theme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    paletteKey: String = "amber",
    // Dynamic Color bleibt aus, damit das Branding (eigene Palette) konsistent bleibt:
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val palette = paletteByKey(paletteKey)
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> darkSchemeFor(palette)
        else -> lightSchemeFor(palette)
    }

    // Semantische Zusatzfarben an the Modus anpassen (Erfolg/error kontrastreich in light+dark)
    val extended = ExtendedColors(
        success = if (darkTheme) SuccessDark else SuccessLight,
        onSuccess = OnSuccess,
        error = if (darkTheme) ErrorDark else ErrorLight,
        onError = OnError,
        card = if (darkTheme) palette.darkCard else palette.lightCard,
    )

    CompositionLocalProvider(LocalExtendedColors provides extended) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            shapes = AppShapes,
            content = content
        )
    }
}
