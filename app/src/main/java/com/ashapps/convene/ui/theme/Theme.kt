package com.ashapps.convene.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

private val LightColorScheme = lightColorScheme(
    primary = LightAccent,
    onPrimary = LightOnAccent,
    primaryContainer = LightField,
    onPrimaryContainer = LightTextPrimary,
    secondary = GoogleGreen,
    onSecondary = LightOnAccent,
    tertiary = GoogleYellow,
    error = GoogleRed,
    background = LightBackground,
    onBackground = LightTextPrimary,
    surface = LightSurface,
    onSurface = LightTextPrimary,
    surfaceVariant = LightField,
    onSurfaceVariant = LightTextSecondary,
    outline = LightFieldBorder,
    outlineVariant = LightTextTertiary,
)

private val DarkColorScheme = darkColorScheme(
    primary = DarkAccent,
    onPrimary = DarkOnAccent,
    primaryContainer = DarkField,
    onPrimaryContainer = DarkTextPrimary,
    secondary = GoogleGreen,
    tertiary = GoogleYellow,
    error = GoogleRed,
    background = DarkBackground,
    onBackground = DarkTextPrimary,
    surface = DarkSurface,
    onSurface = DarkTextPrimary,
    surfaceVariant = DarkField,
    onSurfaceVariant = DarkTextSecondary,
    outline = DarkFieldBorder,
    outlineVariant = DarkTextSecondary,
)

@Composable
fun ConveneTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit,
) {
    val colorScheme = when {
        dynamicColor -> if (darkTheme) DarkColorScheme else LightColorScheme
        darkTheme -> DarkColorScheme
        else -> LightColorScheme
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = ConveneTypography,
        content = content,
    )
}
