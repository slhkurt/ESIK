package com.esik.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

enum class EsikThemeMode {
    SYSTEM,
    LIGHT,
    DARK
}

private val EsikLightColorScheme = lightColorScheme(
    primary = EsikColors.LightPrimary,
    onPrimary = EsikColors.LightOnPrimary,
    secondary = EsikColors.LightGold,
    onSecondary = EsikColors.LightOnBackground,
    error = EsikColors.LightError,
    onError = Color.White,
    background = EsikColors.LightBackground,
    onBackground = EsikColors.LightOnBackground,
    surface = EsikColors.LightSurface,
    onSurface = EsikColors.LightOnSurface,
    surfaceVariant = EsikColors.LightSurfaceVariant,
    onSurfaceVariant = EsikColors.LightOnSurfaceVariant,
    outline = Color(0xFF858B84)
)

private val EsikDarkColorScheme = darkColorScheme(
    primary = EsikColors.DarkPrimary,
    onPrimary = EsikColors.DarkOnPrimary,
    secondary = EsikColors.DarkGold,
    onSecondary = EsikColors.DarkOnBackground,
    error = EsikColors.DarkError,
    onError = Color.White,
    background = EsikColors.DarkBackground,
    onBackground = EsikColors.DarkOnBackground,
    surface = EsikColors.DarkSurface,
    onSurface = EsikColors.DarkOnSurface,
    surfaceVariant = EsikColors.DarkSurfaceVariant,
    onSurfaceVariant = EsikColors.DarkOnSurfaceVariant,
    outline = Color(0xFF7C857E)
)

@Composable
fun EsikTheme(
    mode: EsikThemeMode = EsikThemeMode.SYSTEM,
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    require(!dynamicColor) { "Dynamic color is intentionally disabled for EŞİK." }
    val useDarkTheme = when (mode) {
        EsikThemeMode.SYSTEM -> isSystemInDarkTheme()
        EsikThemeMode.LIGHT -> false
        EsikThemeMode.DARK -> true
    }

    MaterialTheme(
        colorScheme = if (useDarkTheme) EsikDarkColorScheme else EsikLightColorScheme,
        typography = EsikTypography,
        content = content
    )
}