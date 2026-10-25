package com.ashapps.convene.ui.event

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.ashapps.convene.data.model.EventDraft
import com.ashapps.convene.data.model.Venue
import com.ashapps.convene.data.model.VenueEvent
import com.ashapps.convene.data.model.VenueType
import com.ashapps.convene.ui.components.ChoiceChips
import com.ashapps.convene.ui.components.FormSheetColumn
import com.ashapps.convene.ui.components.PrimaryButton
import com.ashapps.convene.ui.util.formatDayTime
import java.util.UUID
import java.util.concurrent.TimeUnit

@Composable
fun EventFormSheet(
    venues: List<Venue>,
    title: String = "New event",
    submitLabel: String = "Create event",
    isSaving: Boolean = false,
    errorMessage: String? = null,
    initial: VenueEvent? = null,
    initialVenueId: UUID? = null,
    onSave: (EventDraft) -> Unit,
) {
    val hallVenues = remember(venues) {
        venues.filter { it.venueType == VenueType.HALL }.ifEmpty { venues }
    }
    var venueId by remember(initial?.id, initialVenueId, hallVenues) {
        mutableStateOf(initial?.venueId ?: initialVenueId ?: hallVenues.firstOrNull()?.id)
    }
    val selectedVenue = hallVenues.firstOrNull { it.id == venueId } ?: hallVenues.firstOrNull()
    var name by remember(initial?.id) { mutableStateOf(initial?.name.orEmpty()) }
    var description by remember(initial?.id) { mutableStateOf(initial?.description.orEmpty()) }
    val hourMs = TimeUnit.HOURS.toMillis(1)
    var startAt by remember(initial?.id) {
        mutableLongStateOf(initial?.startTime ?: (System.currentTimeMillis() + hourMs * 24))
    }
    var endAt by remember(initial?.id) {
        mutableLongStateOf(initial?.endTime ?: (startAt + hourMs * 2))
    }
    val canSubmit = name.isNotBlank() && selectedVenue != null && endAt > startAt && !isSaving
    val venueLocked = initial != null || initialVenueId != null

    FormSheetColumn {
        Text(title, style = MaterialTheme.typography.headlineSmall)
        if (selectedVenue == null) {
            Text(
                "Create a venue first, then schedule an event.",
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodyMedium,
            )
        } else if (!venueLocked) {
            Text("Venue", style = MaterialTheme.typography.labelLarge)
            ChoiceChips(
                options = hallVenues,
                selected = selectedVenue,
                onSelect = { venueId = it.id },
                label = { it.name },
            )
        } else {
            Text("Venue", style = MaterialTheme.typography.labelLarge)
            Text(selectedVenue.name, style = MaterialTheme.typography.bodyLarge)
        }
        OutlinedTextField(
            value = name,
            onValueChange = { name = it },
            modifier = Modifier.fillMaxWidth(),
            label = { Text("Name") },
            singleLine = true,
        )
        OutlinedTextField(
            value = description,
            onValueChange = { description = it },
            modifier = Modifier.fillMaxWidth(),
            label = { Text("Description") },
            minLines = 2,
        )
        Text("Starts", style = MaterialTheme.typography.labelLarge)
        Text(formatDayTime(startAt), style = MaterialTheme.typography.bodyLarge)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            TextButton({ startAt += hourMs; if (endAt <= startAt) endAt = startAt + hourMs }) {
                Text("+1h")
            }
            TextButton({ startAt += hourMs * 24; if (endAt <= startAt) endAt = startAt + hourMs * 2 }) {
                Text("+1 day")
            }
            TextButton({
                startAt = (startAt - hourMs).coerceAtLeast(System.currentTimeMillis() - hourMs * 24 * 7)
                if (endAt <= startAt) endAt = startAt + hourMs
            }) { Text("−1h") }
        }
        Text("Ends", style = MaterialTheme.typography.labelLarge)
        Text(formatDayTime(endAt), style = MaterialTheme.typography.bodyLarge)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            TextButton({ endAt += hourMs }) { Text("+1h") }
            TextButton({ endAt = (endAt - hourMs).coerceAtLeast(startAt + hourMs / 2) }) { Text("−1h") }
            TextButton({ endAt = startAt + hourMs * 2 }) { Text("Reset 2h") }
        }
        errorMessage?.let {
            Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
        }
        Spacer(Modifier.height(4.dp))
        PrimaryButton(
            title = submitLabel,
            onClick = {
                val venue = selectedVenue ?: return@PrimaryButton
                onSave(
                    EventDraft(
                        venueId = venue.id,
                        name = name,
                        description = description,
                        startAt = startAt,
                        endAt = endAt,
                    ),
                )
            },
            enabled = canSubmit,
            isLoading = isSaving,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}
