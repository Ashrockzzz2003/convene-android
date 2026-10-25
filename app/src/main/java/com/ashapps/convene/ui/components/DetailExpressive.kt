package com.ashapps.convene.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.ashapps.convene.ui.theme.ConveneRadius
import com.ashapps.convene.ui.theme.ConveneSpacing

/** Semantic status roles mapped to Dynamic Color containers. */
enum class StatusTone {
    Info,
    Attention,
    Positive,
    Neutral,
    Critical,
}

data class StatusToneColors(
    val container: Color,
    val content: Color,
)

@Composable
fun StatusTone.colors(): StatusToneColors {
    val scheme = MaterialTheme.colorScheme
    return when (this) {
        StatusTone.Info -> StatusToneColors(scheme.primaryContainer, scheme.onPrimaryContainer)
        StatusTone.Attention -> StatusToneColors(scheme.tertiaryContainer, scheme.onTertiaryContainer)
        StatusTone.Positive -> StatusToneColors(scheme.secondaryContainer, scheme.onSecondaryContainer)
        StatusTone.Neutral -> StatusToneColors(scheme.surfaceContainerHighest, scheme.onSurfaceVariant)
        StatusTone.Critical -> StatusToneColors(scheme.errorContainer, scheme.onErrorContainer)
    }
}

@Composable
fun TonalStatusChip(
    text: String,
    tone: StatusTone,
    modifier: Modifier = Modifier,
) {
    val colors = tone.colors()
    StatusCapsule(
        text = text,
        tint = colors.content,
        modifier = modifier,
        containerColor = colors.container,
    )
}

/**
 * Hero surface for detail screens — high-emphasis Dynamic Color container
 * so the primary subject stands out from the page background.
 */
@Composable
fun DetailHeroCard(
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainerHigh,
    contentColor: Color = MaterialTheme.colorScheme.onSurface,
    content: @Composable ColumnScope.() -> Unit,
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.extraLarge,
        colors = CardDefaults.cardColors(
            containerColor = containerColor,
            contentColor = contentColor,
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
    ) {
        Column(
            modifier = Modifier.padding(ConveneSpacing.lg),
            verticalArrangement = Arrangement.spacedBy(ConveneSpacing.sm),
            content = content,
        )
    }
}

/**
 * Hero header for detail screens — entity name lives here.
 *
 * Keep the collapsing app bar as a navigation path (section › screen),
 * not a second copy of this title.
 */
@Composable
fun DetailHeroHeader(
    title: String,
    modifier: Modifier = Modifier,
    status: String? = null,
    statusTone: StatusTone = StatusTone.Info,
    overline: String? = null,
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(ConveneSpacing.xs)) {
        if (overline != null) {
            Text(
                text = overline.uppercase(),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.SemiBold,
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top,
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.headlineSmallEmphasized,
                modifier = Modifier
                    .weight(1f)
                    .padding(end = ConveneSpacing.sm),
            )
            if (status != null) {
                TonalStatusChip(text = status, tone = statusTone)
            }
        }
    }
}

/** Soft callout for notes / VIP hints using secondary container. */
@Composable
fun DetailCallout(
    text: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.secondaryContainer,
        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.padding(ConveneSpacing.md),
        )
    }
}

/** Highlighted metric (amount, capacity) on primary container. */
@Composable
fun DetailHighlightMetric(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.primaryContainer,
        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
    ) {
        Column(
            Modifier.padding(ConveneSpacing.lg),
            verticalArrangement = Arrangement.spacedBy(ConveneSpacing.xxs),
        ) {
            Text(label, style = MaterialTheme.typography.labelLarge)
            Text(value, style = MaterialTheme.typography.headlineMediumEmphasized)
        }
    }
}

@Composable
fun DetailMetricRow(
    modifier: Modifier = Modifier,
    content: @Composable RowScope.() -> Unit,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(ConveneSpacing.sm),
        content = content,
    )
}

@Composable
fun RowScope.DetailMetricTile(
    label: String,
    value: String,
    tone: StatusTone = StatusTone.Info,
    tintSurface: Boolean = true,
) {
    val scheme = MaterialTheme.colorScheme
    val colors = tone.colors()
    val valueColor = if (tintSurface) {
        colors.content
    } else {
        when (tone) {
            StatusTone.Positive -> scheme.secondary
            StatusTone.Critical -> scheme.error
            StatusTone.Attention -> scheme.tertiary
            StatusTone.Info -> scheme.primary
            StatusTone.Neutral -> scheme.onSurface
        }
    }
    Surface(
        modifier = Modifier.weight(1f),
        shape = MaterialTheme.shapes.large,
        color = if (tintSurface) colors.container else scheme.surfaceContainerHighest,
        contentColor = if (tintSurface) colors.content else scheme.onSurfaceVariant,
    ) {
        Column(
            Modifier.padding(ConveneSpacing.md),
            verticalArrangement = Arrangement.spacedBy(ConveneSpacing.xxs),
        ) {
            Text(label, style = MaterialTheme.typography.labelMedium)
            Text(
                value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = valueColor,
            )
        }
    }
}

@Composable
fun DetailPrimaryAction(
    title: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true,
) {
    PrimaryButton(
        title = title,
        onClick = onClick,
        modifier = modifier,
        icon = icon,
        enabled = enabled,
    )
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun DetailTonalAction(
    title: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    FilledTonalButton(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.fillMaxWidth(),
        shapes = ButtonDefaults.shapes(
            shape = RoundedCornerShape(ConveneRadius.pill),
            pressedShape = RoundedCornerShape(ConveneRadius.xl),
        ),
        colors = ButtonDefaults.filledTonalButtonColors(
            containerColor = MaterialTheme.colorScheme.secondaryContainer,
            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
            disabledContainerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
            disabledContentColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f),
        ),
    ) {
        Text(title, style = MaterialTheme.typography.labelLarge)
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun DetailSecondaryAction(
    title: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    critical: Boolean = false,
) {
    val content = if (critical) {
        MaterialTheme.colorScheme.error
    } else {
        MaterialTheme.colorScheme.onSurface
    }
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.fillMaxWidth(),
        shapes = ButtonDefaults.shapes(
            shape = RoundedCornerShape(ConveneRadius.pill),
            pressedShape = RoundedCornerShape(ConveneRadius.xl),
        ),
        colors = ButtonDefaults.outlinedButtonColors(
            contentColor = content,
            disabledContentColor = content.copy(alpha = 0.38f),
        ),
    ) {
        Text(title, style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
fun DetailSectionLabel(
    text: String,
    modifier: Modifier = Modifier,
) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleLarge,
        color = MaterialTheme.colorScheme.onSurface,
        modifier = modifier.padding(top = ConveneSpacing.sm),
    )
}
