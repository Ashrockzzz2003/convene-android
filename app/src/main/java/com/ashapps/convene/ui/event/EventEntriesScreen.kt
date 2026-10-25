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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import com.ashapps.convene.ui.components.ConveneModalBottomSheet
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
import androidx.compose.ui.graphics.Shape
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
import com.ashapps.convene.ui.components.EmptyState
import com.ashapps.convene.ui.components.EnumFilterChips
import com.ashapps.convene.ui.components.FilterChipRow
import com.ashapps.convene.ui.components.ExpressiveGroupHeader
import com.ashapps.convene.ui.components.FormSheetColumn
import com.ashapps.convene.ui.components.InitialsAvatar
import com.ashapps.convene.ui.components.SearchField
import com.ashapps.convene.ui.components.StatusTone
import com.ashapps.convene.ui.components.TonalStatusChip
import com.ashapps.convene.ui.components.expressiveGroupShape
import com.ashapps.convene.ui.components.groupToneForLabel
import com.ashapps.convene.ui.components.rememberJobRefresh
import com.ashapps.convene.ui.theme.ConveneSpacing
import java.util.UUID
import kotlinx.coroutines.Job

private data class EntryOrgGroup(
    val organization: String?,
    val entries: List<EventEntry>,
)

@Composable
fun EventEntriesScreen(
    entries: List<EventEntry>,
    roster: List<RegisteredAttendee>,
    onBack: () -> Unit,
    onAddWalkIn: (EventEntryDraft) -> Unit,
    onAddRegistered: (List<UUID>, String?) -> Unit,
    onRegisterAttendee: (String, String, String?) -> Unit,
    onUpdate: (UUID, EventEntryDraft) -> Unit,
    onRemove: (UUID) -> Unit,
    onRefresh: () -> Job? = { null },
) {
    val refresh = rememberJobRefresh(onRefresh)
    var showAdd by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<EventEntry?>(null) }
    var kindFilter by remember { mutableStateOf<EntryKind?>(null) }
    var showExpected by remember { mutableStateOf(false) }
    var orgFilter by remember { mutableStateOf<String?>(null) }
    var search by remember { mutableStateOf("") }
    val registered = entries.count { it.kind == EntryKind.REGISTERED }
    val walkIn = entries.count { it.kind == EntryKind.AD_HOC }
    val enteredIds = remember(entries) { entries.mapNotNull { it.registeredAttendeeId }.toSet() }
    val expected = remember(roster, enteredIds) { roster.filterNot { it.id in enteredIds } }

    val orgOptions = remember(entries) {
        entries.mapNotNull { it.normalizedOrg() }
            .distinctBy { it.lowercase() }
            .sortedBy { it.lowercase() }
    }
    val filtered = remember(entries, kindFilter, search) {
        entries.filter { entry ->
            (kindFilter == null || entry.kind == kindFilter) &&
                (search.isBlank() ||
                    entry.attendeeName.contains(search, true) ||
                    (entry.organization?.contains(search, true) == true) ||
                    (entry.email?.contains(search, true) == true))
        }
    }
    val groups = remember(filtered, orgFilter) {
        groupEntriesByOrg(filtered, orgFilter)
    }
    val visibleCount = remember(groups) { groups.sumOf { it.entries.size } }

    ConveneDetailScaffold(
        title = "Event › Entries",
        onBack = onBack,
        subtitle = "Check-in desk",
        onRefresh = refresh.onRefresh,
        refreshing = refresh.refreshing,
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
            verticalArrangement = Arrangement.spacedBy(ConveneSpacing.sm),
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
                        "Filter by type and org · grouped by organization.",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            item {
                DetailMetricRow {
                    DetailMetricTile("Total", entries.size.toString(), StatusTone.Info)
                    DetailMetricTile("Expected", expected.size.toString(), StatusTone.Neutral)
                    DetailMetricTile("Walk-in", walkIn.toString(), StatusTone.Attention)
                }
            }
            item { SearchField(search, { search = it }, "Name, organization, email") }
            item {
                FilterChipRow {
                    androidx.compose.material3.FilterChip(
                        selected = showExpected,
                        onClick = { showExpected = !showExpected },
                        label = { Text("Expected (${expected.size})") },
                    )
                }
            }
            item {
                EnumFilterChips(
                    options = EntryKind.entries,
                    selected = kindFilter,
                    onSelect = { kindFilter = it },
                    label = {
                        when (it) {
                            EntryKind.REGISTERED -> "Registered ($registered)"
                            EntryKind.AD_HOC -> "Walk-in ($walkIn)"
                        }
                    },
                    includeAll = true,
                    allLabel = "All types (${entries.size})",
                )
            }
            if (orgOptions.isNotEmpty()) {
                item {
                    EnumFilterChips(
                        options = orgOptions,
                        selected = orgFilter,
                        onSelect = { orgFilter = it },
                        label = { it },
                        allLabel = "All orgs",
                    )
                }
            }
            if (showExpected) {
                if (expected.isEmpty()) {
                    item { EmptyState("Nobody is still expected — everyone on the roster is in.") }
                } else {
                    itemsIndexed(expected, key = { _, a -> "exp-${a.id}" }) { _, attendee ->
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = MaterialTheme.shapes.extraLarge,
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        ) {
                            Row(
                                Modifier.padding(ConveneSpacing.lg),
                                horizontalArrangement = Arrangement.spacedBy(ConveneSpacing.md),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                InitialsAvatar(attendee.name)
                                Column(Modifier.weight(1f)) {
                                    Text(attendee.name, style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        listOfNotNull(attendee.organization, attendee.email).joinToString(" · "),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                TonalStatusChip("Expected", StatusTone.Neutral)
                            }
                        }
                    }
                }
            }
            groups.forEach { group ->
                stickyHeader(key = "header-${group.organization ?: "none"}") {
                    ExpressiveGroupHeader(
                        title = group.organization ?: "No organization",
                        count = group.entries.size,
                        tone = groupToneForLabel(group.organization),
                    )
                }
                itemsIndexed(
                    items = group.entries,
                    key = { _, entry -> "${group.organization ?: "none"}-${entry.id}" },
                ) { index, entry ->
                    EntryCard(
                        entry = entry,
                        shape = expressiveGroupShape(index, group.entries.size),
                        onEdit = { editing = entry },
                        onRemove = { onRemove(entry.id) },
                    )
                }
            }
            if (visibleCount == 0) {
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
        ConveneModalBottomSheet(onDismissRequest = { showAdd = false }) {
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
                onRegisterAttendee = { name, email, org, addAnother ->
                    onRegisterAttendee(name, email, org)
                    if (!addAnother) showAdd = false
                },
            )
        }
    }
    editing?.let { entry ->
        ConveneModalBottomSheet(onDismissRequest = { editing = null }) {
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
    shape: Shape,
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
    val org = entry.normalizedOrg()
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = shape,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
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
                    entry.email?.takeIf { it.isNotBlank() }?.let {
                        Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                TonalStatusChip(kindLabel, tone)
            }
            TonalStatusChip(
                text = org ?: "No organization",
                tone = groupToneForLabel(org),
            )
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
                    Text(
                        if (entry.kind == EntryKind.REGISTERED) "Undo check-in" else "Remove walk-in",
                        color = MaterialTheme.colorScheme.error,
                    )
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
    onRegisterAttendee: (String, String, String?, Boolean) -> Unit,
) {
    var tab by remember { mutableIntStateOf(0) }
    FormSheetColumn {
        Text("Add entry", style = MaterialTheme.typography.headlineSmall)
        SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
            listOf("Check-in", "Walk-in", "Attendee").forEachIndexed { index, label ->
                SegmentedButton(
                    selected = index == tab,
                    onClick = { tab = index },
                    shape = SegmentedButtonDefaults.itemShape(index, 3),
                ) { Text(label) }
            }
        }
        if (tab == 0) {
            var selected by remember { mutableStateOf(setOf<UUID>()) }
            var note by remember { mutableStateOf("") }
            val available = roster.filterNot { it.id in enteredIds }
            val rosterGroups = remember(available) { groupRosterByOrg(available) }
            if (available.isEmpty()) {
                EmptyState("Everyone on the roster is already checked in.")
            } else {
                rosterGroups.forEach { (org, attendees) ->
                    Text(
                        org ?: "No organization",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(top = ConveneSpacing.sm),
                    )
                    attendees.forEach { attendee ->
                        val checked = attendee.id in selected
                        RosterPickRow(
                            attendee = attendee,
                            checked = checked,
                            onToggle = {
                                selected = if (checked) selected - attendee.id else selected + attendee.id
                            },
                        )
                    }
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
        } else if (tab == 1) {
            EventEntrySheet(title = "Add walk-in", submitLabel = "Check in", onAdd = onAddWalkIn)
        } else {
            RegisterAttendeeSheet(onRegister = onRegisterAttendee)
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

@Composable
private fun RegisterAttendeeSheet(
    onRegister: (String, String, String?, Boolean) -> Unit,
) {
    var name by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var org by remember { mutableStateOf("") }
    var addAnother by remember { mutableStateOf(false) }
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("Add attendee", style = MaterialTheme.typography.titleLarge)
        Text(
            "Adds them to the roster and checks them in.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        OutlinedTextField(name, { name = it }, Modifier.fillMaxWidth(), label = { Text("Name") })
        OutlinedTextField(email, { email = it }, Modifier.fillMaxWidth(), label = { Text("Email") })
        OutlinedTextField(org, { org = it }, Modifier.fillMaxWidth(), label = { Text("Organization") })
        Row(verticalAlignment = Alignment.CenterVertically) {
            Checkbox(checked = addAnother, onCheckedChange = { addAnother = it })
            Text("Register & add another", style = MaterialTheme.typography.bodyMedium)
        }
        Button(
            {
                onRegister(name.trim(), email.trim(), org.trim().ifBlank { null }, addAnother)
                if (addAnother) {
                    name = ""
                    email = ""
                    org = ""
                }
            },
            enabled = name.isNotBlank() && email.contains('@'),
            modifier = Modifier.fillMaxWidth(),
        ) { Text("Add and check in") }
        Spacer(Modifier.height(8.dp))
    }
}

private fun EventEntry.normalizedOrg(): String? =
    organization?.trim()?.takeIf { it.isNotBlank() }

private fun RegisteredAttendee.normalizedOrg(): String? =
    organization?.trim()?.takeIf { it.isNotBlank() }

private fun groupEntriesByOrg(
    entries: List<EventEntry>,
    orgFilter: String?,
): List<EntryOrgGroup> {
    if (orgFilter != null) {
        val filtered = entries
            .filter { it.normalizedOrg()?.equals(orgFilter, ignoreCase = true) == true }
            .sortedBy { it.attendeeName.lowercase() }
        return if (filtered.isEmpty()) emptyList() else listOf(EntryOrgGroup(orgFilter, filtered))
    }
    val keyed = entries.groupBy { it.normalizedOrg() }
    val named = keyed
        .filterKeys { it != null }
        .entries
        .sortedBy { it.key!!.lowercase() }
        .map { (org, list) ->
            EntryOrgGroup(org, list.sortedBy { it.attendeeName.lowercase() })
        }
    val unassigned = keyed[null]?.sortedBy { it.attendeeName.lowercase() }.orEmpty()
    return if (unassigned.isEmpty()) named else named + EntryOrgGroup(null, unassigned)
}

private fun groupRosterByOrg(
    attendees: List<RegisteredAttendee>,
): List<Pair<String?, List<RegisteredAttendee>>> {
    val keyed = attendees.groupBy { it.normalizedOrg() }
    val named = keyed
        .filterKeys { it != null }
        .entries
        .sortedBy { it.key!!.lowercase() }
        .map { it.key to it.value.sortedBy { a -> a.name.lowercase() } }
    val unassigned = keyed[null]?.sortedBy { it.name.lowercase() }.orEmpty()
    return if (unassigned.isEmpty()) named else named + (null to unassigned)
}
