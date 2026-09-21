package com.ashapps.convene.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.AltRoute
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin

@Composable
fun PulsingDottedLogo(
    modifier: Modifier = Modifier,
    diameter: Dp = 116.dp,
) {
    val scheme = MaterialTheme.colorScheme
    val darkTheme = isSystemInDarkTheme()
    val brandColors = remember(scheme) {
        listOf(scheme.primary, scheme.error, scheme.tertiary, scheme.secondary)
    }
    // Dark surfaces mute translucent dots — keep a higher floor so the ring stays visible.
    val minDotAlpha = if (darkTheme) 0.55f else 0.25f
    val iconTint = scheme.primary
    val transition = rememberInfiniteTransition(label = "logo")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "phase",
    )

    Box(
        modifier = modifier.size(diameter),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.size(diameter)) {
            val count = 24
            val dotSize = size.minDimension * 0.075f
            val ringRadius = size.minDimension / 2f - dotSize / 2f - 1f
            val center = Offset(size.width / 2f, size.height / 2f)
            repeat(count) { index ->
                val fraction = index / count.toFloat()
                val raw = kotlin.math.abs(fraction - phase)
                val distance = min(raw, 1f - raw) * 2f
                val intensity = (1f - distance).toDouble().pow(6.0).toFloat()
                val angle = fraction * 2f * PI.toFloat() - PI.toFloat() / 2f
                val x = center.x + cos(angle) * ringRadius
                val y = center.y + sin(angle) * ringRadius
                val color: Color = brandColors[index % brandColors.size]
                val scale = 0.75f + 0.6f * intensity
                drawCircle(
                    color = color.copy(alpha = minDotAlpha + (1f - minDotAlpha) * intensity),
                    radius = dotSize / 2f * scale,
                    center = Offset(x, y),
                )
            }
        }
        Icon(
            imageVector = Icons.AutoMirrored.Filled.AltRoute,
            contentDescription = null,
            tint = iconTint,
            modifier = Modifier.size(diameter * 0.3f),
        )
    }
}
