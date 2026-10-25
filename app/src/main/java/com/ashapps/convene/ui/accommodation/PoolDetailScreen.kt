@file:OptIn(ExperimentalMaterial3Api::class)

package com.ashapps.convene.ui.accommodation

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.outlined.MeetingRoom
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
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.ashapps.convene.data.model.AccommodationPool
import com.ashapps.convene.data.model.AccommodationRoom
import com.ashapps.convene.ui.components.ConveneCreateFab
import com.ashapps.convene.ui.components.ConveneDetailScaffold
import com.ashapps.convene.ui.components.DetailCallout
import com.ashapps.convene.ui.components.DetailHeroCard
import com.ashapps.convene.ui.components.DetailHeroHeader
import com.ashapps.convene.ui.components.DetailMetricRow
import com.ashapps.convene.ui.components.DetailMetricTile
import com.ashapps.convene.ui.components.DetailSectionLabel
import com.ashapps.convene.ui.components.EmptyState
import com.ashapps.convene.ui.components.OpsSection
import com.ashapps.convene.ui.components.StatusTone
import com.ashapps.convene.ui.components.TonalStatusChip
import com.ashapps.convene.ui.components.rememberJobRefresh
import com.ashapps.convene.ui.theme.ConveneSpacing
import java.util.UUID

@Composable
fun PoolDetailScreen(
    pool: AccommodationPool,
    onBack: () -> Unit,
    onRoom: (UUID) -> Unit,
    onStatus: () -> Unit = {},
    onNotify: () -> Unit = {},
    viewModel: StayViewModel = hiltViewModel(),
) {
    var showCreate by remember { mutableStateOf(false) }
    var showEdit by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }
    val openBeds = (pool.capacity - pool.allottedCount).coerceAtLeast(0)
    val refresh = rememberJobRefresh { viewModel.refresh() }
    ConveneDetailScaffold(
        title = "Stay › Pool",
        onBack = onBack,
        subtitle = pool.location,
        onRefresh = refresh.onRefresh,
        refreshing = refresh.refreshing,
        floatingActionButton = {
            ConveneCreateFab(
                onClick = { showCreate = true },
                contentDescription = "Add room",
                icon = Icons.Default.Add,
            )
        },
    ) { padding ->
        LazyColumn(
            Modifier.padding(padding),
            contentPadding = PaddingValues(ConveneSpacing.lg),
            verticalArrangement = Arrangement.spacedBy(ConveneSpacing.md),
        ) {
            item {
                DetailHeroCard {
                    DetailHeroHeader(
                        title = pool.name,
                        overline = pool.location,
                        status = pool.status.name.replace('_', ' '),
                        statusTone = pool.status.tone(),
                    )
                    Text(
                        "${pool.rooms.size} rooms · $openBeds beds open",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            item { DetailCallout(pool.latestStatus) }
            item {
                DetailMetricRow {
                    DetailMetricTile("Rooms", pool.rooms.size.toString(), StatusTone.Info)
                    DetailMetricTile("Capacity", pool.capacity.toString(), StatusTone.Positive)
                    DetailMetricTile("Allotted", pool.allottedCount.toString(), StatusTone.Attention)
                }
            }
            item {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(ConveneSpacing.sm),
                ) {
                    com.ashapps.convene.ui.components.DetailSecondaryAction(
                        "Edit pool",
                        onClick = { showEdit = true },
                        modifier = Modifier.weight(1f),
                    )
                    com.ashapps.convene.ui.components.DetailSecondaryAction(
                        "Delete pool",
                        onClick = { confirmDelete = true },
                        modifier = Modifier.weight(1f),
                        critical = true,
                    )
                }
            }
            item { OpsSection(onStatus = onStatus, onNotify = onNotify) }
            item { DetailSectionLabel("Rooms · ${pool.rooms.size}") }
            items(pool.rooms, key = { it.id }) { room ->
                RoomRow(
                    room = room,
                    modifier = Modifier.clickable { onRoom(room.id) },
                )
            }
            if (pool.rooms.isEmpty()) item { EmptyState("No rooms in this pool yet. Tap + to add one.") }
        }
    }
    if (showEdit) {
        ConveneModalBottomSheet(onDismissRequest = { showEdit = false }) {
            CreatePoolSheet(initial = pool) { draft ->
                viewModel.updatePool(pool.id, draft) { showEdit = false }
            }
        }
    }
    if (confirmDelete) {
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Delete pool?") },
            text = { Text("“${pool.name}” and its rooms will be removed.") },
            confirmButton = {
                androidx.compose.material3.TextButton({
                    viewModel.deletePool(pool.id) { onBack() }
                    confirmDelete = false
                }) { Text("Delete") }
            },
            dismissButton = {
                androidx.compose.material3.TextButton({ confirmDelete = false }) { Text("Cancel") }
            },
        )
    }
    if (showCreate) {
        ConveneModalBottomSheet(onDismissRequest = { showCreate = false }) {
            AccommodationRoomFormSheet(title = "Add room", submitLabel = "Create room") { draft ->
                viewModel.saveRoomDraft(pool.id, draft)
                showCreate = false
            }
        }
    }
}

@Composable
private fun RoomRow(
    room: AccommodationRoom,
    modifier: Modifier = Modifier,
) {
    val available = room.availableBeds > 0
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
    ) {
        Row(
            Modifier.padding(ConveneSpacing.lg),
            horizontalArrangement = Arrangement.spacedBy(ConveneSpacing.md),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Surface(
                shape = MaterialTheme.shapes.large,
                color = if (available) {
                    MaterialTheme.colorScheme.secondaryContainer
                } else {
                    MaterialTheme.colorScheme.errorContainer
                },
                contentColor = if (available) {
                    MaterialTheme.colorScheme.onSecondaryContainer
                } else {
                    MaterialTheme.colorScheme.onErrorContainer
                },
            ) {
                Icon(
                    imageVector = Icons.Outlined.MeetingRoom,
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
                    Text("Room ${room.number}", style = MaterialTheme.typography.titleMedium)
                    TonalStatusChip(
                        if (available) "Open" else "Full",
                        if (available) StatusTone.Positive else StatusTone.Critical,
                    )
                }
                Text(
                    "${room.floor} · ${room.type.name.replace('_', ' ')}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    "${room.allotments.size}/${room.capacity} allotted · ${room.availableBeds} beds free",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
