@file:OptIn(ExperimentalMaterial3Api::class)

package com.ashapps.convene.ui.event

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.ashapps.convene.data.model.EntryKind
import com.ashapps.convene.data.model.EventEntry
import com.ashapps.convene.data.model.EventEntryDraft
import com.ashapps.convene.data.model.RegisteredAttendee
import com.ashapps.convene.ui.components.ConveneCreateFab
import com.ashapps.convene.ui.components.ConveneDetailScaffold
import com.ashapps.convene.ui.components.DetailHeroCard
import com.ashapps.convene.ui.components.DetailHeroHeader
import com.ashapps.convene.ui.components.DetailMetricRow
import com.ashapps.convene.ui.components.DetailMetricTile
import com.ashapps.convene.ui.components.DetailPrimaryAction
import com.ashapps.convene.ui.components.DetailSectionLabel
import com.ashapps.convene.ui.components.EmptyState
import com.ashapps.convene.ui.components.EnumFilterChips
import com.ashapps.convene.ui.components.FormSheetColumn
import com.ashapps.convene.ui.components.InitialsAvatar
import com.ashapps.convene.ui.components.SearchField
import com.ashapps.convene.ui.components.StatusTone
import com.ashapps.convene.ui.components.TonalStatusChip
import com.ashapps.convene.ui.theme.ConveneSpacing
import java.util.UUID

@Composable
fun EventEntriesScreen(
    entries: List<EventEntry>,
    roster: List<RegisteredAttendee>,
    onBack: () -> Unit,
    onAddWalkIn: (EventEntryDraft) -> Unit,
    onAddRegistered: (List<UUID>, String?) -> Unit,
    onUpdate: (UUID, EventEntryDraft) -> Unit,
    onRemove: (UUID) -> Unit,
) {
    var showAdd by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<EventEntry?>(null) }
    var filter by remember { mutableStateOf<EntryKind?>(null) }
    var search by remember { mutableStateOf("") }
    val registered = entries.count { it.kind == EntryKind.REGISTERED }
    val walkIn = entries.count { it.kind == EntryKind.AD_HOC }
    val visible = entries.filter { entry ->
        (filter == null || entry.kind == filter) &&
            (search.isBlank() ||
                entry.attendeeName.contains(search, true) ||
                (entry.organization?.contains(search, true) == true) ||
                (entry.email?.contains(search, true) == true))
    }

    ConveneDetailScaffold(
        title = "Event › Entries",
        onBack = onBack,
        subtitle = "Check-in desk",
        floatingActionButton = {
            ConveneCreateFab(
                onClick = { showAdd = true },
                contentDescription = "Add entry",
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
                        title = "Attendees",
                        overline = "Check-in",
                        status = "${entries.size} in",
                        statusTone = if (entries.isEmpty()) StatusTone.Neutral else StatusTone.Positive,
                    )
                    Text(
                        "Registered guests and walk-ins for this session.",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            item {
                DetailMetricRow {
                    DetailMetricTile("Total", entries.size.toString(), StatusTone.Info)
                    DetailMetricTile("Registered", registered.toString(), StatusTone.Positive)
                    DetailMetricTile("Walk-in", walkIn.toString(), StatusTone.Attention)
                }
            }
            item { SearchField(search, { search = it }, "Name, organization, email") }
            item {
                EnumFilterChips(
                    options = EntryKind.entries,
                    selected = filter,
                    onSelect = { filter = it },
                    label = {
                        when (it) {
                            EntryKind.REGISTERED -> "Registered ($registered)"
                            EntryKind.AD_HOC -> "Walk-in ($walkIn)"
                        }
                    },
                    includeAll = true,
                    allLabel = "All (${entries.size})",
                )
            }
            item { DetailSectionLabel("Checked in · ${visible.size}") }
            items(visible, key = { it.id }) { entry ->
                EntryCard(
                    entry = entry,
                    onEdit = { editing = entry },
                    onRemove = { onRemove(entry.id) },
                )
            }
            if (visible.isEmpty()) {
                item {
                    EmptyState(
                        if (entries.isEmpty()) "No guests checked in yet. Tap + to start."
                        else "No entries match this filter.",
                    )
                }
            }
        }
    }

    if (showAdd) {
        ModalBottomSheet(onDismissRequest = { showAdd = false }) {
            AddEntrySheet(
                roster = roster,
                enteredIds = entries.mapNotNull { it.registeredAttendeeId }.toSet(),
                onAddWalkIn = {
                    onAddWalkIn(it)
                    showAdd = false
                },
                onAddRegistered = { ids, note ->
                    onAddRegistered(ids, note)
                    showAdd = false
                },
            )
        }
    }
    editing?.let { entry ->
        ModalBottomSheet(onDismissRequest = { editing = null }) {
            FormSheetColumn {
                EventEntrySheet(
                    title = "Edit entry",
                    initial = EventEntryDraft(
                        entry.attendeeName,
                        entry.email.orEmpty(),
                        entry.organization.orEmpty(),
                        entry.gateNote.orEmpty(),
                    ),
                    submitLabel = "Save changes",
                ) { draft ->
                    onUpdate(entry.id, draft)
                    editing = null
                }
            }
        }
    }
}

@Composable
private fun EntryCard(
    entry: EventEntry,
    onEdit: () -> Unit,
    onRemove: () -> Unit,
) {
    val kindLabel = when (entry.kind) {
        EntryKind.REGISTERED -> "Registered"
        EntryKind.AD_HOC -> "Walk-in"
    }
    val tone = when (entry.kind) {
        EntryKind.REGISTERED -> StatusTone.Positive
        EntryKind.AD_HOC -> StatusTone.Attention
    }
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
                InitialsAvatar(entry.attendeeName)
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(entry.attendeeName, style = MaterialTheme.typography.titleMedium)
                    entry.organization?.takeIf { it.isNotBlank() }?.let {
                        Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
                    }
                    entry.email?.takeIf { it.isNotBlank() }?.let {
                        Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                TonalStatusChip(kindLabel, tone)
            }
            entry.gateNote?.takeIf { it.isNotBlank() }?.let { note ->
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                ) {
                    Text(
                        note,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(horizontal = ConveneSpacing.md, vertical = ConveneSpacing.sm),
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(ConveneSpacing.sm)) {
                TextButton(onClick = onEdit) { Text("Edit") }
                TextButton(onClick = onRemove) {
                    Text("Remove", color = MaterialTheme.colorScheme.error)
                }
            }
        }
    }
}

@Composable
private fun AddEntrySheet(
    roster: List<RegisteredAttendee>,
    enteredIds: Set<UUID>,
    onAddWalkIn: (EventEntryDraft) -> Unit,
    onAddRegistered: (List<UUID>, String?) -> Unit,
) {
    var tab by remember { mutableIntStateOf(0) }
    FormSheetColumn {
        Text("Add entry", style = MaterialTheme.typography.headlineSmall)
        SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
            listOf("Registered", "Walk-in").forEachIndexed { index, label ->
                SegmentedButton(
                    selected = index == tab,
                    onClick = { tab = index },
                    shape = SegmentedButtonDefaults.itemShape(index, 2),
                ) { Text(label) }
            }
        }
        if (tab == 0) {
            var selected by remember { mutableStateOf(setOf<UUID>()) }
            var note by remember { mutableStateOf("") }
            val available = roster.filterNot { it.id in enteredIds }
            if (available.isEmpty()) {
                EmptyState("Everyone on the roster is already checked in.")
            } else {
                available.forEach { attendee ->
                    val checked = attendee.id in selected
                    RosterPickRow(
                        attendee = attendee,
                        checked = checked,
                        onToggle = {
                            selected = if (checked) selected - attendee.id else selected + attendee.id
                        },
                    )
                }
                OutlinedTextField(
                    note,
                    { note = it },
                    Modifier.fillMaxWidth(),
                    label = { Text("Gate note (optional)") },
                )
                DetailPrimaryAction(
                    title = "Check in selected (${selected.size})",
                    onClick = { onAddRegistered(selected.toList(), note.ifBlank { null }) },
                    enabled = selected.isNotEmpty(),
                )
            }
        } else {
            EventEntrySheet(title = "Add walk-in", submitLabel = "Check in", onAdd = onAddWalkIn)
        }
        Spacer(Modifier.height(20.dp))
    }
}

@Composable
private fun RosterPickRow(
    attendee: RegisteredAttendee,
    checked: Boolean,
    onToggle: () -> Unit,
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onToggle),
        shape = MaterialTheme.shapes.large,
        color = if (checked) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainerLow
        },
    ) {
        Row(
            Modifier.padding(ConveneSpacing.md),
            horizontalArrangement = Arrangement.spacedBy(ConveneSpacing.sm),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Checkbox(checked = checked, onCheckedChange = { onToggle() })
            InitialsAvatar(attendee.name)
            Column(Modifier.weight(1f)) {
                Text(attendee.name, style = MaterialTheme.typography.titleSmall)
                Text(
                    listOfNotNull(attendee.organization, attendee.email).joinToString(" · "),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun EventEntrySheet(
    title: String = "Add walk-in",
    initial: EventEntryDraft = EventEntryDraft(""),
    submitLabel: String = "Check in",
    onAdd: (EventEntryDraft) -> Unit,
) {
    var name by remember { mutableStateOf(initial.attendeeName) }
    var email by remember { mutableStateOf(initial.email) }
    var org by remember { mutableStateOf(initial.organization) }
    var note by remember { mutableStateOf(initial.gateNote) }
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if (title.isNotBlank()) {
            Text(title, style = MaterialTheme.typography.titleLarge)
        }
        OutlinedTextField(name, { name = it }, Modifier.fillMaxWidth(), label = { Text("Attendee name") })
        OutlinedTextField(email, { email = it }, Modifier.fillMaxWidth(), label = { Text("Email") })
        OutlinedTextField(org, { org = it }, Modifier.fillMaxWidth(), label = { Text("Organization") })
        OutlinedTextField(note, { note = it }, Modifier.fillMaxWidth(), label = { Text("Gate note") })
        Button(
            { onAdd(EventEntryDraft(name, email, org, note)) },
            enabled = name.isNotBlank(),
            modifier = Modifier.fillMaxWidth(),
        ) { Text(submitLabel) }
        Spacer(Modifier.height(8.dp))
    }
}
