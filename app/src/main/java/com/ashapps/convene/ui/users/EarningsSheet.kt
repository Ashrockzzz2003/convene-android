package com.ashapps.convene.ui.users

import android.content.Intent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.ashapps.convene.data.model.ConferenceRevenue
import com.ashapps.convene.data.model.RevenueReceipt
import com.ashapps.convene.data.model.categoryDisplayLabel
import com.ashapps.convene.data.model.cumulativeByDay
import com.ashapps.convene.data.model.earningsCsv
import com.ashapps.convene.data.model.formatRupees
import com.ashapps.convene.data.model.matches
import com.ashapps.convene.data.model.purposeLabel
import com.ashapps.convene.data.model.takenSum
import com.ashapps.convene.ui.components.DetailHeroCard
import com.ashapps.convene.ui.components.DetailPrimaryAction
import com.ashapps.convene.ui.components.DetailSectionLabel
import com.ashapps.convene.ui.components.EmptyState
import com.ashapps.convene.ui.theme.ConveneSpacing

private val PaymentOrder = listOf("registration", "accommodation")
private const val FeaturedCategories = 4

internal data class EarningsSlice(
    val key: String,
    val label: String,
    val value: Long,
    val count: Int = 0,
)

@Composable
fun EarningsSheet(
    revenue: ConferenceRevenue?,
    withGst: Boolean,
    onWithGst: (Boolean) -> Unit,
    loading: Boolean,
) {
    val context = LocalContext.current
    var purpose by remember { mutableStateOf<String?>(null) }
    var category by remember { mutableStateOf<String?>(null) }
    var showAllRoles by remember { mutableStateOf(false) }

    if (revenue == null) {
        Box(Modifier.fillMaxWidth().padding(ConveneSpacing.xl), Alignment.Center) {
            if (loading) {
                CircularProgressIndicator()
            } else {
                EmptyState("No earnings yet.")
            }
        }
        return
    }

    val receipts = revenue.receipts
    val paymentRows = remember(revenue, withGst, category) {
        paymentSlices(revenue, receipts, withGst, category)
    }
    val roleRows = remember(revenue, withGst, purpose) {
        categorySlices(revenue, receipts, withGst, purpose)
    }
    val filtered = purpose != null || category != null
    val earned = revenue.earned.taken(withGst)
    val shown = if (filtered) receipts.takenSum(withGst, purpose, category) else earned
    val payments = if (filtered) {
        receipts.count { it.matches(purpose, category) }
    } else {
        revenue.earned.payments
    }
    val trend = remember(receipts, withGst, purpose, category) {
        receipts.cumulativeByDay(withGst, purpose, category)
    }
    val visibleRoles = if (showAllRoles) roleRows else roleRows.take(FeaturedCategories)
    val hiddenRoles = (roleRows.size - visibleRoles.size).coerceAtLeast(0)
    val export = receipts.filter { it.matches(purpose, category) }

    Column(
        Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(ConveneSpacing.lg),
        verticalArrangement = Arrangement.spacedBy(ConveneSpacing.md),
    ) {
        Text("Earnings", style = MaterialTheme.typography.headlineSmall)
        DetailHeroCard {
            DetailSectionLabel("Total earned")
            Text(
                formatRupees(shown),
                style = MaterialTheme.typography.displaySmall,
                fontWeight = FontWeight.SemiBold,
            )
            GstToggle(withGst = withGst, onWithGst = onWithGst)
            Text(
                buildString {
                    if (filtered) append("of ${formatRupees(earned)} · ")
                    append("$payments ${if (payments == 1) "payment" else "payments"}")
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            EarningsSparkline(trend)
        }

        EarningsSplitCard(
            title = "Payment split",
            rows = paymentRows,
            selected = purpose,
            onSelect = { purpose = if (purpose == it) null else it },
        )
        EarningsSplitCard(
            title = "Conference role",
            rows = visibleRoles,
            selected = category,
            onSelect = { category = if (category == it) null else it },
            footer = if (hiddenRoles > 0) {
                {
                    TextButton(onClick = { showAllRoles = true }) {
                        Text("+$hiddenRoles more")
                    }
                }
            } else if (showAllRoles && roleRows.size > FeaturedCategories) {
                {
                    TextButton(onClick = { showAllRoles = false }) {
                        Text("Show less")
                    }
                }
            } else {
                null
            },
        )

        DetailPrimaryAction(
            if (filtered) "Share filtered CSV" else "Share CSV",
            onClick = {
                context.startActivity(
                    Intent.createChooser(
                        Intent(Intent.ACTION_SEND).setType("text/csv")
                            .putExtra(Intent.EXTRA_SUBJECT, "acm-compute-earnings.csv")
                            .putExtra(Intent.EXTRA_TEXT, earningsCsv(export)),
                        "Share earnings",
                    ),
                )
            },
            enabled = export.isNotEmpty(),
        )
    }
}

@Composable
private fun GstToggle(
    withGst: Boolean,
    onWithGst: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.large)
            .background(MaterialTheme.colorScheme.surfaceContainerHighest)
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        GstToggleOption(
            label = "Incl. GST",
            selected = withGst,
            onClick = { onWithGst(true) },
        )
        GstToggleOption(
            label = "Excl. GST",
            selected = !withGst,
            onClick = { onWithGst(false) },
        )
    }
}

@Composable
private fun RowScope.GstToggleOption(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        modifier = Modifier.weight(1f),
        shape = MaterialTheme.shapes.medium,
        color = if (selected) {
            MaterialTheme.colorScheme.surface
        } else {
            Color.Transparent
        },
        contentColor = if (selected) {
            MaterialTheme.colorScheme.onSurface
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        },
        tonalElevation = if (selected) 1.dp else 0.dp,
    ) {
        Text(
            label,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = ConveneSpacing.sm, vertical = ConveneSpacing.sm),
            style = MaterialTheme.typography.labelLarge,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            textAlign = TextAlign.Center,
            maxLines = 1,
        )
    }
}

@Composable
private fun EarningsSplitCard(
    title: String,
    rows: List<EarningsSlice>,
    selected: String?,
    onSelect: (String) -> Unit,
    footer: (@Composable () -> Unit)? = null,
) {
    val total = rows.sumOf { it.value }
    DetailHeroCard {
        DetailSectionLabel(title)
        ShareBar(rows.filter { it.value > 0 }, total)
        if (rows.isEmpty()) {
            Text(
                "Nothing in this split yet.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        } else {
            rows.forEach { row ->
                ShareRow(
                    row = row,
                    total = total,
                    selected = selected == row.key,
                    onClick = { onSelect(row.key) },
                )
            }
        }
        footer?.invoke()
    }
}

@Composable
private fun ShareBar(slices: List<EarningsSlice>, total: Long, modifier: Modifier = Modifier) {
    val colors = sliceColors()
    Row(
        modifier
            .fillMaxWidth()
            .height(8.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.surfaceContainerHighest),
    ) {
        if (slices.isEmpty() || total <= 0) return@Row
        slices.forEachIndexed { index, slice ->
            Box(
                Modifier
                    .weight(slice.value.toFloat().coerceAtLeast(0.01f))
                    .fillMaxHeight()
                    .background(colors[index % colors.size]),
            )
        }
    }
}

@Composable
private fun ShareRow(
    row: EarningsSlice,
    total: Long,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val colors = sliceColors()
    val color = colors[row.key.stableColorIndex() % colors.size]
    val percent = if (total > 0) ((row.value * 100) / total).toInt() else null
    val container = if (selected) {
        MaterialTheme.colorScheme.secondaryContainer
    } else {
        Color.Transparent
    }
    Row(
        Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .background(container)
            .clickable(onClick = onClick)
            .padding(horizontal = ConveneSpacing.sm, vertical = ConveneSpacing.sm),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(ConveneSpacing.sm),
    ) {
        Box(Modifier.size(8.dp).clip(CircleShape).background(color))
        Text(
            row.label,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.weight(1f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        if (row.count > 0) {
            Text(
                row.count.toString(),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Text(
            formatRupees(row.value),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (percent != null) {
            Text(
                "$percent%",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.widthIn(min = 36.dp),
            )
        }
    }
}

@Composable
private fun EarningsSparkline(values: List<Long>, modifier: Modifier = Modifier) {
    if (values.size < 2) return
    val stroke = MaterialTheme.colorScheme.primary
    val fill = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
    Canvas(
        modifier
            .fillMaxWidth()
            .height(40.dp),
    ) {
        val max = values.max().coerceAtLeast(1L).toFloat()
        val width = size.width
        val height = size.height
        val bottomPad = 3.dp.toPx()
        val topPad = 3.dp.toPx()
        val points = values.mapIndexed { index, value ->
            Offset(
                x = if (values.lastIndex == 0) 0f else width * index / values.lastIndex,
                y = height - bottomPad - (value / max) * (height - bottomPad - topPad),
            )
        }
        val line = Path().apply {
            moveTo(points.first().x, points.first().y)
            points.drop(1).forEach { lineTo(it.x, it.y) }
        }
        val area = Path().apply {
            addPath(line)
            lineTo(width, height)
            lineTo(0f, height)
            close()
        }
        drawPath(area, fill)
        drawPath(line, stroke, style = Stroke(width = 2.dp.toPx(), join = StrokeJoin.Round))
    }
}

@Composable
private fun sliceColors(): List<Color> = listOf(
    MaterialTheme.colorScheme.primary,
    MaterialTheme.colorScheme.tertiary,
    MaterialTheme.colorScheme.secondary,
    MaterialTheme.colorScheme.error,
    MaterialTheme.colorScheme.primary.copy(alpha = 0.65f),
    MaterialTheme.colorScheme.tertiary.copy(alpha = 0.65f),
)

private fun String.stableColorIndex(): Int = kotlin.math.abs(hashCode())

internal fun paymentSlices(
    revenue: ConferenceRevenue,
    receipts: List<RevenueReceipt>,
    withGst: Boolean,
    category: String?,
): List<EarningsSlice> {
    val extras = revenue.byPurpose.map { it.purpose }.filter { it.isNotBlank() && it !in PaymentOrder }
    val amounts = revenue.byPurpose.associate { it.purpose to it.money.taken(withGst) }
    return (PaymentOrder + extras).map { key ->
        EarningsSlice(
            key = key,
            label = purposeLabel(key),
            value = if (category != null) receipts.takenSum(withGst, key, category) else amounts[key] ?: 0L,
        )
    }
}

internal fun categorySlices(
    revenue: ConferenceRevenue,
    receipts: List<RevenueReceipt>,
    withGst: Boolean,
    purpose: String?,
): List<EarningsSlice> {
    val amounts = linkedMapOf<String, Long>()
    for (receipt in receipts) {
        val key = receipt.category.ifBlank { "Unknown" }
        amounts[key] = (amounts[key] ?: 0L) + receipt.taken(withGst)
    }
    for (item in revenue.registrationByCategory) {
        val key = item.category.ifBlank { "Unknown" }
        if (key !in amounts) amounts[key] = item.money.taken(withGst)
    }
    return amounts.entries
        .map { (key, amount) ->
            val count = receipts.count { (it.category.ifBlank { "Unknown" }) == key }
            EarningsSlice(
                key = key,
                label = categoryDisplayLabel(key),
                value = if (purpose != null) receipts.takenSum(withGst, purpose, key) else amount,
                count = count,
            )
        }
        .sortedWith(compareByDescending<EarningsSlice> { it.value }.thenBy { it.label })
}
