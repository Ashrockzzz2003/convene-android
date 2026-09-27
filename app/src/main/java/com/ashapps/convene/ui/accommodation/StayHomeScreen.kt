@file:OptIn(ExperimentalMaterial3Api::class)

package com.ashapps.convene.ui.accommodation

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Apartment
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import com.ashapps.convene.ui.components.ConveneModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ashapps.convene.data.model.AccommodationPool
import com.ashapps.convene.data.model.AccommodationPoolStatus
import com.ashapps.convene.data.model.SelfAccommodationState
import com.ashapps.convene.ui.components.ConveneRootScaffold
import com.ashapps.convene.ui.components.DeskChromeActions
import com.ashapps.convene.ui.components.DetailHeroCard
import com.ashapps.convene.ui.components.DetailHeroHeader
import com.ashapps.convene.ui.components.DetailMetricRow
import com.ashapps.convene.ui.components.DetailMetricTile
import com.ashapps.convene.ui.components.DetailPrimaryAction
import com.ashapps.convene.ui.components.EmptyState
import com.ashapps.convene.ui.components.EnumFilterChips
import com.ashapps.convene.ui.components.ExpressiveGroupHeader
import com.ashapps.convene.ui.components.SearchField
import com.ashapps.convene.ui.components.StatusTone
import com.ashapps.convene.ui.components.TonalStatusChip
import com.ashapps.convene.ui.components.expressiveGroupShape
import com.ashapps.convene.ui.theme.ConveneSpacing
import java.util.UUID

private val poolStatusOrder = listOf(
    AccommodationPoolStatus.FILLING_FAST,
    AccommodationPoolStatus.ATTENTION,
    AccommodationPoolStatus.READY,
    AccommodationPoolStatus.FULL,
)

@Composable
fun StayHomeScreen(
    onPool: (UUID) -> Unit,
    viewModel: StayViewModel = hiltViewModel(),
    onStaff: (() -> Unit)? = null,
    onAccount: (() -> Unit)? = null,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var filter by remember { mutableStateOf("") }
    var statusFilter by remember { mutableStateOf<AccommodationPoolStatus?>(null) }
    var request by remember { mutableStateOf(false) }

    val pools = remember(state.pools, statusFilter, filter) {
        state.pools.filter {
            (statusFilter == null || it.status == statusFilter) &&
                (
                    filter.isBlank() ||
                        it.name.contains(filter, true) ||
                        it.location.contains(filter, true) ||
                        it.latestStatus.contains(filter, true)
                    )
        }
    }
    val groups = remember(pools) {
        poolStatusOrder.mapNotNull { status ->
            val items = pools.filter { it.status == status }
            if (items.isEmpty()) null else status to items
        }
    }
    val openBeds = state.pools.sumOf { (it.capacity - it.allottedCount).coerceAtLeast(0) }
    val fillingFast = state.pools.count { it.status == AccommodationPoolStatus.FILLING_FAST }
    val fullCount = state.pools.count { it.status == AccommodationPoolStatus.FULL }
    val myTone = when (state.myStay.state) {
        SelfAccommodationState.ALLOTTED -> StatusTone.Positive
        SelfAccommodationState.REQUESTED -> StatusTone.Attention
        SelfAccommodationState.NOT_REQUESTED -> StatusTone.Neutral
    }

    ConveneRootScaffold(
        title = "Stay",
        subtitle = "Accommodation",
        onRefresh = { viewModel.refresh() },
        refreshing = state.loading,
        actions = { DeskChromeActions(onStaff = onStaff, onAccount = onAccount) },
    ) { padding ->
        LazyColumn(
            Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(ConveneSpacing.lg),
            verticalArrangement = Arrangement.spacedBy(ConveneSpacing.sm),
        ) {
            item {
                DetailHeroCard {
                    DetailHeroHeader(
                        title = "My stay",
                        overline = "Personal",
                        status = state.myStay.state.name.replace('_', ' '),
                        statusTone = myTone,
                    )
                    Text(
                        buildString {
                            append(state.myStay.poolName ?: "No pool assigned")
                            state.myStay.roomNumber?.let { append(" · Room $it") }
                        },
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (state.myStay.state == SelfAccommodationState.NOT_REQUESTED) {
                        DetailPrimaryAction("Request stay", onClick = { request = true })
                    }
                }
            }
            item {
                DetailHeroCard {
                    DetailHeroHeader(
                        title = "Pool desk",
                        overline = "Accommodation",
                        status = "${state.pools.size} pools",
                        statusTone = if (fillingFast > 0) StatusTone.Attention else StatusTone.Info,
                    )
                    Text(
                        "Browse housing inventory by urgency and open beds.",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    DetailMetricRow {
                        DetailMetricTile("Pools", state.pools.size.toString(), StatusTone.Info)
                        DetailMetricTile("Open beds", openBeds.toString(), StatusTone.Positive)
                        DetailMetricTile("Full", fullCount.toString(), StatusTone.Attention)
                    }
                    state.errorMessage?.let { message ->
                        Text(message, color = MaterialTheme.colorScheme.error)
                    }
                }
            }
            item { SearchField(filter, { filter = it }, "Search pools or locations") }
            item {
                EnumFilterChips(
                    options = AccommodationPoolStatus.entries,
                    selected = statusFilter,
                    onSelect = { statusFilter = it },
                    label = { it.name.replace('_', ' ') },
                    includeAll = true,
                )
            }
            groups.forEach { (status, items) ->
                stickyHeader(key = "pool-$status") {
                    ExpressiveGroupHeader(
                        title = status.name.replace('_', ' '),
                        count = items.size,
                        tone = status.tone(),
                    )
                }
                itemsIndexed(items, key = { _, pool -> pool.id }) { index, pool ->
                    PoolCard(
                        pool = pool,
                        shape = expressiveGroupShape(index, items.size),
                        modifier = Modifier.clickable { onPool(pool.id) },
                    )
                }
            }
            if (pools.isEmpty()) {
                item {
                    EmptyState(
                        if (filter.isBlank() && statusFilter == null) {
                            "No accommodation pools yet."
                        } else {
                            "No accommodation pools match this filter."
                        },
                    )
                }
            }
        }
    }
    if (request) {
        ConveneModalBottomSheet(onDismissRequest = { request = false }) {
            AccommodationRequestSheet { draft ->
                viewModel.requestStay(draft)
                request = false
            }
        }
    }
}

@Composable
private fun PoolCard(
    pool: AccommodationPool,
    modifier: Modifier = Modifier,
    shape: Shape = MaterialTheme.shapes.extraLarge,
) {
    val tone = pool.status.tone()
    val open = (pool.capacity - pool.allottedCount).coerceAtLeast(0)
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = shape,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        ),
    ) {
        Row(
            Modifier.padding(ConveneSpacing.lg),
            horizontalArrangement = Arrangement.spacedBy(ConveneSpacing.md),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            ) {
                Icon(
                    imageVector = Icons.Outlined.Apartment,
                    contentDescription = null,
                    modifier = Modifier.padding(ConveneSpacing.md),
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        pool.name,
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.weight(1f).padding(end = ConveneSpacing.sm),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    TonalStatusChip(pool.status.name.replace('_', ' '), tone)
                }
                Text(
                    pool.location,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    "${pool.allottedCount}/${pool.capacity} allotted · $open open · ${pool.rooms.size} rooms",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
                if (pool.latestStatus.isNotBlank()) {
                    Text(
                        pool.latestStatus,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

internal fun AccommodationPoolStatus.tone(): StatusTone = when (this) {
    AccommodationPoolStatus.READY -> StatusTone.Positive
    AccommodationPoolStatus.FILLING_FAST -> StatusTone.Attention
    AccommodationPoolStatus.FULL -> StatusTone.Critical
    AccommodationPoolStatus.ATTENTION -> StatusTone.Critical
}
