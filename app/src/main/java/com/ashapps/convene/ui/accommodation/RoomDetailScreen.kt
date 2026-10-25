@file:OptIn(ExperimentalMaterial3Api::class)

package com.ashapps.convene.ui.accommodation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import com.ashapps.convene.ui.components.ConveneModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.foundation.clickable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import android.content.Intent
import android.net.Uri
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ashapps.convene.data.model.AccommodationRoom
import com.ashapps.convene.data.model.AccommodationRoomDraft
import com.ashapps.convene.data.model.RoomAllotment
import com.ashapps.convene.ui.components.DetailCallout
import com.ashapps.convene.ui.components.DetailContentScaffold
import com.ashapps.convene.ui.components.DetailHeroCard
import com.ashapps.convene.ui.components.DetailHeroHeader
import com.ashapps.convene.ui.components.DetailMetricRow
import com.ashapps.convene.ui.components.DetailMetricTile
import com.ashapps.convene.ui.components.DetailPrimaryAction
import com.ashapps.convene.ui.components.DetailSecondaryAction
import com.ashapps.convene.ui.components.DetailSectionLabel
import com.ashapps.convene.ui.components.EmptyState
import com.ashapps.convene.ui.components.InitialsAvatar
import com.ashapps.convene.ui.components.OpsSection
import com.ashapps.convene.ui.components.StatusTone
import com.ashapps.convene.ui.theme.ConveneSpacing
import com.ashapps.convene.ui.util.formatDayTime
import java.util.UUID

@Composable
fun RoomDetailScreen(
    poolId: UUID,
    room: AccommodationRoom,
    onBack: () -> Unit,
    onStatus: () -> Unit = {},
    onNotify: () -> Unit = {},
    viewModel: StayViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var showAssign by remember { mutableStateOf(false) }
    var showEdit by remember { mutableStateOf(false) }
    var showMove by remember { mutableStateOf(false) }
    val available = room.availableBeds > 0
    DetailContentScaffold(
        "Stay › Room",
        onBack,
        subtitle = room.floor,
        onRefresh = { viewModel.refresh() },
        refreshing = state.loading,
    ) {
        LazyColumn(
            contentPadding = PaddingValues(ConveneSpacing.lg),
            verticalArrangement = Arrangement.spacedBy(ConveneSpacing.md),
        ) {
            state.errorMessage?.let { message ->
                item {
                    Text(message, color = MaterialTheme.colorScheme.error)
                }
            }
            item {
                DetailHeroCard {
                    DetailHeroHeader(
                        title = "Room ${room.number}",
                        overline = room.type.name.replace('_', ' '),
                        status = if (available) "Available" else "Full",
                        statusTone = if (available) StatusTone.Positive else StatusTone.Critical,
                    )
                    Text(
                        "${room.floor} · ${room.allotments.size}/${room.capacity} beds filled",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            item {
                DetailMetricRow {
                    DetailMetricTile("Capacity", room.capacity.toString(), StatusTone.Info)
                    DetailMetricTile("Available", room.availableBeds.toString(), StatusTone.Positive)
                    DetailMetricTile("Guests", room.allotments.size.toString(), StatusTone.Attention)
                }
            }
            if (room.notes.isNotBlank()) item { DetailCallout(room.notes) }
            item { OpsSection(onStatus = onStatus, onNotify = onNotify) }
            if (available) {
                item { DetailPrimaryAction("Assign guest", onClick = { showAssign = true }) }
            }
            item {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(ConveneSpacing.sm),
                ) {
                    DetailSecondaryAction(
                        "Edit room",
                        onClick = { showEdit = true },
                        modifier = Modifier.weight(1f),
                    )
                    DetailSecondaryAction(
                        "Move pool",
                        onClick = { showMove = true },
                        modifier = Modifier.weight(1f),
                    )
                    DetailSecondaryAction(
                        "Delete",
                        onClick = {
                            viewModel.deleteRoom(poolId, room.id)
                            onBack()
                        },
                        modifier = Modifier.weight(1f),
                        critical = true,
                    )
                }
            }
            item { DetailSectionLabel("Guests · ${room.allotments.size}") }
            val now = System.currentTimeMillis()
            val live = room.allotments.filter { it.isActive(now) }
            val past = room.allotments.filterNot { it.isActive(now) }
            if (live.isNotEmpty()) {
                item { DetailSectionLabel("Live · ${live.size}") }
                items(live, key = { it.id }) { allotment ->
                    GuestCard(
                        allotment = allotment,
                        onUnassign = { viewModel.unassign(poolId, room.id, allotment.id) },
                    )
                }
            }
            if (past.isNotEmpty()) {
                item { DetailSectionLabel("Past · ${past.size}") }
                items(past, key = { it.id }) { allotment ->
                    GuestCard(
                        allotment = allotment,
                        onUnassign = { viewModel.unassign(poolId, room.id, allotment.id) },
                    )
                }
            }
            if (room.allotments.isEmpty()) item { EmptyState("No guests assigned to this room.") }
        }
    }
    if (showAssign) {
        ConveneModalBottomSheet(onDismissRequest = { showAssign = false }) {
            AssignGuestSheet { draft ->
                viewModel.assignGuest(poolId, room.id, draft)
                showAssign = false
            }
        }
    }
    if (showMove) {
        ConveneModalBottomSheet(onDismissRequest = { showMove = false }) {
            MoveRoomSheet(
                currentPoolId = poolId,
                pools = state.pools,
                onMove = { dest ->
                    viewModel.moveRoom(poolId, room.id, dest) {
                        showMove = false
                        onBack()
                    }
                },
            )
        }
    }
    if (showEdit) {
        ConveneModalBottomSheet(onDismissRequest = { showEdit = false }) {
            AccommodationRoomFormSheet(
                title = "Edit room",
                submitLabel = "Save changes",
                initial = AccommodationRoomDraft(room.number, room.floor, room.type, room.capacity, room.notes),
            ) { draft ->
                viewModel.saveRoomDraft(poolId, draft, room.id)
                showEdit = false
            }
        }
    }
    state.provisionalPassword?.let { password ->
        AlertDialog(
            onDismissRequest = viewModel::dismissProvisionalPassword,
            title = { Text("Guest account created") },
            text = {
                Text(
                    "Share this one-time password with the guest — it won’t be shown again.\n\n$password",
                )
            },
            confirmButton = {
                TextButton(onClick = viewModel::dismissProvisionalPassword) { Text("Got it") }
            },
        )
    }
}

@Composable
private fun GuestCard(
    allotment: RoomAllotment,
    onUnassign: () -> Unit,
) {
    val context = LocalContext.current
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
    ) {
        Column(
            Modifier.padding(ConveneSpacing.lg),
            verticalArrangement = Arrangement.spacedBy(ConveneSpacing.sm),
        ) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(ConveneSpacing.md),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                InitialsAvatar(allotment.guest.name)
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(allotment.guest.name, style = MaterialTheme.typography.titleMedium)
                    Text(
                        allotment.guest.email,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.clickable {
                            context.startActivity(
                                Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:${allotment.guest.email}")),
                            )
                        },
                    )
                    allotment.guest.phone?.takeIf { it.isNotBlank() }?.let { phone ->
                        Text(
                            phone,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.clickable {
                                context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$phone")))
                            },
                        )
                    }
                    Text(
                        "Allotted ${formatDayTime(allotment.allottedAt)}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    if (allotment.checkInAt != null && allotment.checkOutAt != null) {
                        Text(
                            "${formatDayTime(allotment.checkInAt)} → ${formatDayTime(allotment.checkOutAt)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
            allotment.notes?.takeIf { it.isNotBlank() }?.let { note ->
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                ) {
                    Text(
                        note,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(
                            horizontal = ConveneSpacing.md,
                            vertical = ConveneSpacing.sm,
                        ),
                    )
                }
            }
            TextButton(onClick = onUnassign) {
                Text("Unassign", color = MaterialTheme.colorScheme.error)
            }
        }
    }
}
