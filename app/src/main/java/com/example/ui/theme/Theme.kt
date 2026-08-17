package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import com.example.data.model.ThemeMode

private val DarkColorScheme = darkColorScheme(
    primary = MinimalDarkPrimary,
    onPrimary = MinimalDarkOnPrimary,
    primaryContainer = MinimalDarkSurfaceVariant,
    onPrimaryContainer = MinimalDarkPrimary,
    secondary = MinimalDarkSecondary,
    onSecondary = MinimalDarkOnSecondary,
    secondaryContainer = MinimalDarkSurfaceVariant,
    onSecondaryContainer = MinimalDarkTextPrimary,
    tertiary = MinimalDarkTertiary,
    onTertiary = MinimalDarkOnTertiary,
    background = MinimalDarkBackground,
    onBackground = MinimalDarkTextPrimary,
    surface = MinimalDarkSurface,
    onSurface = MinimalDarkTextPrimary,
    surfaceVariant = MinimalDarkSurfaceVariant,
    onSurfaceVariant = MinimalDarkTextSecondary,
    outline = MinimalDarkOutline,
    outlineVariant = MinimalDarkOutlineSubtle
)

private val LightColorScheme = lightColorScheme(
    primary = MinimalLightPrimary,
    onPrimary = MinimalLightOnPrimary,
    primaryContainer = MinimalLightSurfaceVariant,
    onPrimaryContainer = MinimalLightPrimary,
    secondary = MinimalLightSecondary,
    onSecondary = MinimalLightOnSecondary,
    secondaryContainer = MinimalLightSurfaceVariant,
    onSecondaryContainer = MinimalLightTextPrimary,
    tertiary = MinimalLightTertiary,
    onTertiary = MinimalLightOnTertiary,
    background = MinimalLightBackground,
    onBackground = MinimalLightTextPrimary,
    surface = MinimalLightSurface,
    onSurface = MinimalLightTextPrimary,
    surfaceVariant = MinimalLightSurfaceVariant,
    onSurfaceVariant = MinimalLightTextSecondary,
    outline = MinimalLightOutline,
    outlineVariant = MinimalLightOutlineSubtle
)

@Composable
fun MyApplicationTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val isDark = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
    }

    val context = LocalContext.current
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            if (isDark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        isDark -> DarkColorScheme
        else -> LightColorScheme
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}


