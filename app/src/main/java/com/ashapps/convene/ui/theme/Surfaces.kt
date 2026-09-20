package com.ashapps.convene.ui.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

@Composable
fun Modifier.conveneCardSurface(
    shape: Shape = MaterialTheme.shapes.large,
): Modifier {
    return shadow(elevation = 3.dp, shape = shape)
        .clip(shape)
        .background(MaterialTheme.colorScheme.surface)
}

@Composable
fun Modifier.conveneCardSurface(
    cornerRadius: Dp,
): Modifier = conveneCardSurface(shape = RoundedCornerShape(cornerRadius))

@Composable
fun Modifier.conveneFormSurface(
    shape: Shape = MaterialTheme.shapes.large,
): Modifier {
    return clip(shape)
        .background(MaterialTheme.colorScheme.surface)
        .border(1.dp, MaterialTheme.colorScheme.outline, shape)
}

@Composable
fun Modifier.conveneFormSurface(
    cornerRadius: Dp,
): Modifier = conveneFormSurface(shape = RoundedCornerShape(cornerRadius))
