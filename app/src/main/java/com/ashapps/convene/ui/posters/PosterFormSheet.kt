@file:OptIn(ExperimentalMaterial3Api::class)

package com.ashapps.convene.ui.posters

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.ashapps.convene.data.model.HubEventItem
import com.ashapps.convene.data.model.PosterDraft
import com.ashapps.convene.data.model.PosterType
import com.ashapps.convene.data.model.StaffCategory
import com.ashapps.convene.data.model.Venue
import com.ashapps.convene.data.model.audienceLabel
import com.ashapps.convene.data.model.posterAudienceOptions
import com.ashapps.convene.ui.components.ChoiceChips
import com.ashapps.convene.ui.components.FilterChipRow
import com.ashapps.convene.ui.components.FormSheetColumn
import com.ashapps.convene.ui.util.formatDayTime
import java.util.UUID

@Composable
fun PosterFormSheet(
    initial: PosterDraft? = null,
    venues: List<Venue> = emptyList(),
    events: List<HubEventItem> = emptyList(),
    canPickVenue: Boolean = true,
    title: String = "New Poster",
    submitLabel: String = "Save poster",
    onSave: (PosterDraft) -> Unit,
) {
    var posterTitle by remember { mutableStateOf(initial?.title.orEmpty()) }
    var details by remember { mutableStateOf(initial?.details.orEmpty()) }
    var venueId by remember { mutableStateOf(initial?.venueId) }
    var venueName by remember { mutableStateOf(initial?.venueName.orEmpty()) }
    var eventId by remember { mutableStateOf(initial?.eventId) }
    var eventName by remember { mutableStateOf(initial?.eventName.orEmpty()) }
    var designer by remember { mutableStateOf(initial?.assignedDesigner.orEmpty()) }
    var type by remember { mutableStateOf(initial?.posterType ?: PosterType.BANNER) }
    var audienceType by remember { mutableStateOf(initial?.audienceType ?: StaffCategory.STUDENT.name) }
    var hasDue by remember { mutableStateOf(initial?.dueAt != null) }
    var dueAt by remember {
        mutableStateOf(initial?.dueAt ?: (System.currentTimeMillis() + 3L * 86_400_000))
    }
    val lockVenueEvent = initial?.lockVenueEvent == true || !canPickVenue
    val venueEvents = remember(events, venueId) {
        if (venueId == null) emptyList()
        else events.filter { it.event.venueId == venueId }
    }

    FormSheetColumn {
        Text(title, style = MaterialTheme.typography.headlineSmall)
        OutlinedTextField(posterTitle, { posterTitle = it }, Modifier.fillMaxWidth(), label = { Text("Title") })
        OutlinedTextField(details, { details = it }, Modifier.fillMaxWidth(), label = { Text("Details") }, minLines = 2)
        Text("Type", style = MaterialTheme.typography.labelLarge)
        ChoiceChips(
            options = PosterType.entries,
            selected = type,
            onSelect = { type = it },
            label = { it.name.replace('_', ' ') },
        )
        if (type == PosterType.ID_CARD) {
            Text("Audience", style = MaterialTheme.typography.labelLarge)
            ChoiceChips(
                options = posterAudienceOptions(),
                selected = audienceType,
                onSelect = { audienceType = it },
                label = { it.audienceLabel() },
            )
        }
        if (lockVenueEvent) {
            if (venueName.isNotBlank()) {
                Text("Venue · $venueName", style = MaterialTheme.typography.bodyLarge)
            }
            eventName.takeIf { it.isNotBlank() }?.let {
                Text("Event · $it", style = MaterialTheme.typography.bodyMedium)
            }
        } else {
            Text("Venue (optional)", style = MaterialTheme.typography.labelLarge)
            FilterChipRow {
                FilterChip(
                    selected = venueId == null,
                    onClick = {
                        venueId = null
                        venueName = ""
                        eventId = null
                        eventName = ""
                    },
                    label = { Text("None") },
                )
                venues.forEach { venue ->
                    FilterChip(
                        selected = venueId == venue.id,
                        onClick = {
                            if (venueId != venue.id) {
                                eventId = null
                                eventName = ""
                            }
                            venueId = venue.id
                            venueName = venue.name
                        },
                        label = { Text(venue.name) },
                    )
                }
            }
            Text("Event (optional)", style = MaterialTheme.typography.labelLarge)
            if (venueId == null) {
                Text(
                    "Pick a venue to link an event",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else if (venueEvents.isEmpty()) {
                Text(
                    "No events for this venue",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                FilterChipRow {
                    FilterChip(
                        selected = eventId == null,
                        onClick = {
                            eventId = null
                            eventName = ""
                        },
                        label = { Text("None") },
                    )
                    venueEvents.forEach { item ->
                        FilterChip(
                            selected = eventId == item.event.id,
                            onClick = {
                                eventId = item.event.id
                                eventName = item.event.name
                            },
                            label = { Text(item.event.name) },
                        )
                    }
                }
            }
        }
        OutlinedTextField(
            designer,
            { designer = it },
            Modifier.fillMaxWidth(),
            label = { Text("Designer (optional)") },
        )
        androidx.compose.foundation.layout.Row(Modifier.fillMaxWidth()) {
            Text("Has due date", Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
            Switch(checked = hasDue, onCheckedChange = { hasDue = it })
        }
        if (hasDue) {
            Text(
                "Due · ${formatDayTime(dueAt)}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Button(
                onClick = { dueAt = System.currentTimeMillis() + 3L * 86_400_000 },
                modifier = Modifier.fillMaxWidth(),
            ) { Text("Set due in 3 days") }
        }
        Button(
            {
                onSave(
                    PosterDraft(
                        title = posterTitle,
                        details = details,
                        posterType = type,
                        audienceType = if (type == PosterType.ID_CARD) audienceType else null,
                        venueId = venueId,
                        eventId = eventId,
                        venueName = venueName,
                        eventName = eventName.trim().ifBlank { null },
                        assignedDesigner = designer.trim().ifBlank { null },
                        dueAt = if (hasDue) dueAt else null,
                        lockVenueEvent = lockVenueEvent,
                    ),
                )
            },
            enabled = posterTitle.isNotBlank(),
            modifier = Modifier.fillMaxWidth(),
        ) { Text(submitLabel) }
        Spacer(Modifier.height(20.dp))
    }
}
