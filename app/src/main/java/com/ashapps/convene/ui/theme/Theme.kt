package com.ashapps.convene.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

/** Fallback when dynamic color is unavailable (pre-Android 12) or disabled. */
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

/** Expressive shape scale — fuller corners than stock M3, still on-brand for Convene cards. */
val ConveneShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(20.dp),
    largeIncreased = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp),
    extraLargeIncreased = RoundedCornerShape(36.dp),
    extraExtraLarge = RoundedCornerShape(48.dp),
)

@Composable
fun ConveneTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    /** Material You — wallpaper / system palette for the whole app (API 31+). */
    dynamicColor: Boolean = true,
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> DarkColorScheme
        else -> LightColorScheme
    }

    MaterialExpressiveTheme(
        colorScheme = colorScheme,
        motionScheme = MotionScheme.expressive(),
        shapes = ConveneShapes,
        typography = ConveneTypography,
    ) {
        CompositionLocalProvider(
            LocalTextStyle provides ConveneTypography.bodyLarge,
            content = content,
        )
    }
}
