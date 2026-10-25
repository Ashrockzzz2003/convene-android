@file:OptIn(ExperimentalMaterial3Api::class)

package com.ashapps.convene.ui.event

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ashapps.convene.data.model.EventSpeaker
import com.ashapps.convene.data.model.HubEventItem
import com.ashapps.convene.data.model.Venue
import com.ashapps.convene.ui.components.AclLockedHint
import com.ashapps.convene.ui.components.DetailCallout
import com.ashapps.convene.ui.components.DetailContentScaffold
import com.ashapps.convene.ui.components.DetailHeroCard
import com.ashapps.convene.ui.components.DetailHeroHeader
import com.ashapps.convene.ui.components.DetailMetricRow
import com.ashapps.convene.ui.components.DetailMetricTile
import com.ashapps.convene.ui.components.DetailPrimaryAction
import com.ashapps.convene.ui.components.DetailSectionLabel
import com.ashapps.convene.ui.components.EmptyState
import com.ashapps.convene.ui.components.OpsSection
import com.ashapps.convene.ui.components.StatusTone
import com.ashapps.convene.ui.components.TonalStatusChip
import com.ashapps.convene.ui.components.aclDimmed
import com.ashapps.convene.ui.components.rememberJobRefresh
import com.ashapps.convene.ui.hub.HubViewModel
import com.ashapps.convene.ui.theme.ConveneSpacing
import com.ashapps.convene.ui.util.formatDayTime

@Composable
fun EventDetailScreen(
    item: HubEventItem,
    venues: List<Venue>,
    entryCount: Int,
    onBack: () -> Unit,
    onEntries: () -> Unit,
    onStatus: () -> Unit = {},
    onStaff: () -> Unit = {},
    onNotify: () -> Unit = {},
    onPosters: () -> Unit = {},
    onProposePoster: () -> Unit = {},
    canEditEvent: Boolean = false,
    onRefreshEntries: () -> Unit = {},
    viewModel: HubViewModel,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val current = state.events.firstOrNull { it.event.id == item.event.id } ?: item
    val refresh = rememberJobRefresh {
        onRefreshEntries()
        viewModel.refreshEvent(item.event.id)
    }
    var showEdit by remember { mutableStateOf(false) }
    var showDelete by remember { mutableStateOf(false) }
    var showAddSpeaker by remember { mutableStateOf(false) }
    var editingSpeaker by remember { mutableStateOf<EventSpeaker?>(null) }
    var removingSpeaker by remember { mutableStateOf<EventSpeaker?>(null) }

    DetailContentScaffold(
        title = "Hub › Event",
        onBack = onBack,
        subtitle = current.venueName,
        onRefresh = refresh.onRefresh,
        refreshing = refresh.refreshing,
        actions = {
            IconButton(
                onClick = { if (canEditEvent) showEdit = true },
                enabled = canEditEvent,
            ) {
                Icon(
                    Icons.Default.Edit,
                    contentDescription = "Edit event",
                    modifier = Modifier.aclDimmed(canEditEvent),
                )
            }
            IconButton(
                onClick = { if (canEditEvent) showDelete = true },
                enabled = canEditEvent,
            ) {
                Icon(
                    Icons.Default.Delete,
                    contentDescription = "Delete event",
                    modifier = Modifier.aclDimmed(canEditEvent),
                )
            }
        },
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(ConveneSpacing.lg),
            verticalArrangement = Arrangement.spacedBy(ConveneSpacing.md),
        ) {
            item {
                DetailHeroCard {
                    DetailHeroHeader(
                        title = current.event.name,
                        overline = current.venueName,
                        status = current.event.statusSummary.ifBlank { "Scheduled" },
                        statusTone = StatusTone.Positive,
                    )
                    if (current.event.description.isNotBlank()) {
                        Text(current.event.description, style = MaterialTheme.typography.bodyLarge)
                    }
                    Text(
                        "${formatDayTime(current.event.startTime)} – ${formatDayTime(current.event.endTime)}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            state.saveError?.let { message ->
                item { DetailCallout(message) }
            }
            if (!canEditEvent) {
                item { AclLockedHint("Event edit needs hall admin or general admin.") }
            }
            item {
                DetailMetricRow {
                    DetailMetricTile("Entries", entryCount.toString(), StatusTone.Info)
                    DetailMetricTile(
                        "Speakers",
                        current.event.speakers.size.coerceAtLeast(current.event.speakerCount).toString(),
                        StatusTone.Attention,
                    )
                }
            }
            item {
                OpsSection(
                    onStatus = onStatus,
                    onNotify = onNotify,
                    onStaff = onStaff,
                    onEntries = onEntries,
                    entryCount = entryCount,
                    onPosters = onPosters,
                    onProposePoster = onProposePoster,
                )
            }
            item {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    DetailSectionLabel("Speakers · ${current.event.speakers.size}")
                    IconButton(
                        onClick = { if (canEditEvent) showAddSpeaker = true },
                        enabled = canEditEvent,
                    ) {
                        Icon(
                            Icons.Default.Add,
                            contentDescription = "Add speaker",
                            modifier = Modifier.aclDimmed(canEditEvent),
                        )
                    }
                }
            }
            if (current.event.speakers.isEmpty()) {
                item { EmptyState("No speakers yet.") }
            } else {
                items(current.event.speakers, key = { it.id }) { speaker ->
                    SpeakerCard(
                        speaker = speaker,
                        canEdit = canEditEvent,
                        onEdit = { editingSpeaker = speaker },
                        onRemove = { removingSpeaker = speaker },
                    )
                }
            }
            if (canEditEvent) {
                item {
                    DetailPrimaryAction(
                        title = "Add speaker",
                        onClick = { showAddSpeaker = true },
                        icon = Icons.Default.Add,
                        enabled = !state.saving,
                    )
                }
            }
        }
    }

    if (showEdit && canEditEvent) {
        ConveneModalBottomSheet(onDismissRequest = { showEdit = false }) {
            EventFormSheet(
                venues = venues,
                title = "Edit event",
                submitLabel = "Save changes",
                isSaving = state.saving,
                errorMessage = state.saveError,
                initial = current.event,
                onSave = { draft ->
                    viewModel.updateEvent(current.event.id, draft) { showEdit = false }
                },
            )
        }
    }
    if (showAddSpeaker && canEditEvent) {
        ConveneModalBottomSheet(onDismissRequest = { showAddSpeaker = false }) {
            SpeakerFormSheet(
                isSaving = state.saving,
                errorMessage = state.saveError,
                onSave = { draft ->
                    viewModel.addSpeaker(current.event.id, draft) { showAddSpeaker = false }
                },
            )
        }
    }
    editingSpeaker?.let { speaker ->
        ConveneModalBottomSheet(onDismissRequest = { editingSpeaker = null }) {
            SpeakerFormSheet(
                title = "Edit speaker",
                submitLabel = "Save speaker",
                isSaving = state.saving,
                errorMessage = state.saveError,
                initial = speaker,
                onSave = { draft ->
                    viewModel.updateSpeaker(current.event.id, speaker.id, draft) {
                        editingSpeaker = null
                    }
                },
            )
        }
    }
    if (showDelete) {
        AlertDialog(
            onDismissRequest = { showDelete = false },
            title = { Text("Delete event?") },
            text = { Text("“${current.event.name}” will be removed. This can’t be undone.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.deleteEvent(current.event.id) {
                            showDelete = false
                            onBack()
                        }
                    },
                ) { Text("Delete") }
            },
            dismissButton = {
                TextButton(onClick = { showDelete = false }) { Text("Cancel") }
            },
        )
    }
    removingSpeaker?.let { speaker ->
        AlertDialog(
            onDismissRequest = { removingSpeaker = null },
            title = { Text("Remove speaker?") },
            text = { Text("Remove ${speaker.name} from this event?") },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.removeSpeaker(current.event.id, speaker.id) {
                            removingSpeaker = null
                        }
                    },
                ) { Text("Remove") }
            },
            dismissButton = {
                TextButton(onClick = { removingSpeaker = null }) { Text("Cancel") }
            },
        )
    }
}

@Composable
private fun SpeakerCard(
    speaker: EventSpeaker,
    canEdit: Boolean,
    onEdit: () -> Unit,
    onRemove: () -> Unit,
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (canEdit) Modifier.clickable(onClick = onEdit) else Modifier),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
    ) {
        Row(
            Modifier.padding(ConveneSpacing.md),
            horizontalArrangement = Arrangement.spacedBy(ConveneSpacing.sm),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(speaker.name, style = MaterialTheme.typography.titleMedium)
                speaker.title?.takeIf { it.isNotBlank() }?.let {
                    Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
                }
                Text(
                    speaker.email,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TonalStatusChip(
                        "Cab · ${speaker.transportStatus.replace('_', ' ')}",
                        speakerCabTone(speaker.transportStatus),
                    )
                    TonalStatusChip(
                        buildString {
                            append("Stay · ${speaker.accommodationState.replace('_', ' ')}")
                            speaker.roomNumber?.let { append(" $it") }
                        },
                        speakerStayTone(speaker.accommodationState),
                    )
                }
            }
            if (canEdit) {
                IconButton(onClick = onEdit) {
                    Icon(Icons.Default.Edit, contentDescription = "Edit speaker")
                }
                IconButton(onClick = onRemove) {
                    Icon(Icons.Default.Delete, contentDescription = "Remove speaker")
                }
            }
        }
    }
}

private fun speakerCabTone(status: String): StatusTone = when (status.uppercase()) {
    "ALLOTTED", "COMPLETED" -> StatusTone.Positive
    "REQUESTED", "PENDING" -> StatusTone.Attention
    "CANCELLED", "REJECTED" -> StatusTone.Critical
    else -> StatusTone.Neutral
}

private fun speakerStayTone(state: String): StatusTone = when (state.uppercase()) {
    "ALLOTTED" -> StatusTone.Positive
    "REQUESTED" -> StatusTone.Attention
    "CANCELLED" -> StatusTone.Critical
    else -> StatusTone.Neutral
}
