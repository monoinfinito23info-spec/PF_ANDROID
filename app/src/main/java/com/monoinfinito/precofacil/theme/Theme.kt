package com.monoinfinito.precofacil.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

enum class AppThemeMode(val key: String) {
    SYSTEM("SYSTEM"),
    SOFT_LIGHT("SOFT_LIGHT"),
    SOFT_DARK("SOFT_DARK"),
    NIGHT_AMBER("NIGHT_AMBER");

    companion object {
        fun fromKey(key: String?): AppThemeMode =
            entries.firstOrNull { it.key.equals(key, ignoreCase = true) } ?: SOFT_LIGHT
    }
}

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

private val SoftDarkColors = DarkColors.copy(
    background = Color(0xFF121A21),
    surface = Color(0xFF18222B),
    surfaceVariant = Color(0xFF22303C)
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
    background = LightSurface,
    onBackground = InkOnLight,
    surface = LightSurfaceAlt,
    onSurface = InkOnLight
)

private val SoftLightColors = LightColors.copy(
    background = Color(0xFFF3F5F2),
    surface = Color(0xFFF7F8F5),
    surfaceVariant = Color(0xFFE6ECEA),
    onBackground = Color(0xFF1E293B),
    onSurface = Color(0xFF1E293B)
)

private val NightAmberColors = darkColorScheme(
    primary = Color(0xFFF59E0B),
    onPrimary = Color(0xFF241605),
    secondary = Color(0xFFD97706),
    onSecondary = Color(0xFF241605),
    background = Color(0xFF1A1612),
    onBackground = Color(0xFFE7DDD0),
    surface = Color(0xFF231D17),
    onSurface = Color(0xFFE7DDD0),
    surfaceVariant = Color(0xFF30271F),
    onSurfaceVariant = Color(0xFFB5A593)
)

@Composable
fun PrecoFacilTheme(
    themeModeKey: String = "SOFT_LIGHT",
    contrasteSuave: Boolean = true,
    content: @Composable () -> Unit
) {
    val mode = AppThemeMode.fromKey(themeModeKey)
    val systemDark = isSystemInDarkTheme()

    val colorScheme = when (mode) {
        AppThemeMode.SYSTEM -> when {
            systemDark && contrasteSuave -> SoftDarkColors
            systemDark -> DarkColors
            contrasteSuave -> SoftLightColors
            else -> LightColors
        }
        AppThemeMode.SOFT_LIGHT -> if (contrasteSuave) SoftLightColors else LightColors
        AppThemeMode.SOFT_DARK -> if (contrasteSuave) SoftDarkColors else DarkColors
        AppThemeMode.NIGHT_AMBER -> NightAmberColors
    }

    MaterialTheme(
        colorScheme = colorScheme,
        content = content
    )
}
