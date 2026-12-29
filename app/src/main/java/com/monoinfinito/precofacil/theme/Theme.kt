package com.monoinfinito.precofacil.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

private val DarkColors = darkColorScheme(
    primary = SkyBlue,
    onPrimary = DeepNavyBg,
    primaryContainer = DeepNavyVariant,
    onPrimaryContainer = CyanBright,
    secondary = NeonGreen,
    onSecondary = DeepNavyBg,
    secondaryContainer = AquaTeal,
    onSecondaryContainer = InkOnDark,
    tertiary = CyanBright,
    background = DeepNavyBg,
    onBackground = InkOnDark,
    surface = DeepNavySurface,
    onSurface = InkOnDark,
    surfaceVariant = DeepNavyVariant,
    onSurfaceVariant = MutedOnDark
)

private val LightColors = lightColorScheme(
    primary = CyanBright,
    onPrimary = LightSurface,
    primaryContainer = LightSurfaceAlt,
    onPrimaryContainer = InkOnLight,
    secondary = AquaTeal,
    onSecondary = LightSurface,
    secondaryContainer = NeonGreenSoft,
    onSecondaryContainer = InkOnLight,
    tertiary = SkyBlue,
    background = LightBg,
    onBackground = InkOnLight,
    surface = LightSurface,
    onSurface = InkOnLight,
    surfaceVariant = LightSurfaceAlt,
    onSurfaceVariant = MutedOnLight
)

@Composable
fun PrecoFacilTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val scheme = if (darkTheme) DarkColors else LightColors
    MaterialTheme(
        colorScheme = scheme,
        typography = AppTypography,
        content = content
    )
}
