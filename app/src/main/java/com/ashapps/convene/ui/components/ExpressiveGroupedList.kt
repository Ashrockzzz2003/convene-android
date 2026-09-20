package com.ashapps.convene.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.ashapps.convene.ui.theme.ConveneSpacing

/** Sticky tonal section header for org / group lists (staff, entries, …). */
@Composable
fun ExpressiveGroupHeader(
    title: String,
    count: Int,
    tone: StatusTone,
    modifier: Modifier = Modifier,
) {
    val colors = tone.colors()
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.background)
            .padding(top = ConveneSpacing.md, bottom = ConveneSpacing.xs),
        shape = MaterialTheme.shapes.large,
        color = colors.container,
        contentColor = colors.content,
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = ConveneSpacing.md, vertical = ConveneSpacing.sm),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold,
            )
            TonalStatusChip("$count", tone)
        }
    }
}

/** Connected list shape — first/last outer radius, inner items tuck together. */
@Composable
fun expressiveGroupShape(index: Int, count: Int): Shape {
    val outer = 28.dp
    val inner = 8.dp
    if (count == 1) return RoundedCornerShape(outer)
    val top = if (index == 0) outer else inner
    val bottom = if (index == count - 1) outer else inner
    return RoundedCornerShape(
        topStart = top,
        topEnd = top,
        bottomStart = bottom,
        bottomEnd = bottom,
    )
}

/** Stable tone from a free-form org / group name. */
fun groupToneForLabel(label: String?): StatusTone {
    if (label.isNullOrBlank()) return StatusTone.Neutral
    val tones = listOf(StatusTone.Info, StatusTone.Positive, StatusTone.Attention)
    return tones[kotlin.math.abs(label.lowercase().hashCode()) % tones.size]
}
