package com.ashapps.convene.ui.components

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.carousel.CarouselItemScope
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp

/**
 * Softens non-focal carousel items so masked/peeking cards don't show mid-word text cutouts.
 * Uses size progress from [CarouselItemScope.carouselItemDrawInfo] (1 = fully focal).
 *
 * @param blur When false, skips [BlurEffect] (useful for compact CTAs like “+ New”).
 */
@Composable
fun CarouselItemScope.carouselPeekEffect(
    modifier: Modifier = Modifier,
    blur: Boolean = true,
): Modifier {
    val info = carouselItemDrawInfo
    val maxBlurPx = with(LocalDensity.current) { 10.dp.toPx() }
    val shape = MaterialTheme.shapes.extraLarge
    val range = (info.maxSize - info.minSize).coerceAtLeast(1f)
    val progress = ((info.size - info.minSize) / range).coerceIn(0f, 1f)

    return modifier
        .graphicsLayer {
            alpha = 0.38f + 0.62f * progress
            if (blur) {
                val blurPx = maxBlurPx * (1f - progress)
                renderEffect = if (blurPx > 0.6f) {
                    BlurEffect(blurPx, blurPx, TileMode.Clamp)
                } else {
                    null
                }
            }
        }
        .maskClip(shape)
}
