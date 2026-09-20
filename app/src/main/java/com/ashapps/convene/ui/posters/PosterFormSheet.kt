@file:OptIn(ExperimentalMaterial3Api::class)

package com.ashapps.convene.ui.posters

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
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
import com.ashapps.convene.data.model.PosterDraft
import com.ashapps.convene.data.model.PosterType
import com.ashapps.convene.ui.components.ChoiceChips
import com.ashapps.convene.ui.components.FormSheetColumn
import com.ashapps.convene.ui.util.formatDayTime

@Composable
fun PosterFormSheet(
    initial: PosterDraft? = null,
    title: String = "New Poster",
    submitLabel: String = "Save poster",
    onSave: (PosterDraft) -> Unit,
) {
    var posterTitle by remember { mutableStateOf(initial?.title.orEmpty()) }
    var details by remember { mutableStateOf(initial?.details.orEmpty()) }
    var venue by remember { mutableStateOf(initial?.venueName ?: "Main Auditorium") }
    var event by remember { mutableStateOf(initial?.eventName.orEmpty()) }
    var designer by remember { mutableStateOf(initial?.assignedDesigner.orEmpty()) }
    var type by remember { mutableStateOf(initial?.posterType ?: PosterType.BANNER) }
    var hasDue by remember { mutableStateOf(initial?.dueAt != null) }
    var dueAt by remember {
        mutableStateOf(initial?.dueAt ?: (System.currentTimeMillis() + 3L * 86_400_000))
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
        OutlinedTextField(venue, { venue = it }, Modifier.fillMaxWidth(), label = { Text("Venue") })
        OutlinedTextField(
            event,
            { event = it },
            Modifier.fillMaxWidth(),
            label = { Text("Event (optional)") },
            placeholder = { Text("Venue-wide") },
        )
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
                        venueName = venue,
                        eventName = event.trim().ifBlank { null },
                        assignedDesigner = designer.trim().ifBlank { null },
                        dueAt = if (hasDue) dueAt else null,
                    ),
                )
            },
            enabled = posterTitle.isNotBlank() && venue.isNotBlank(),
            modifier = Modifier.fillMaxWidth(),
        ) { Text(submitLabel) }
        Spacer(Modifier.height(20.dp))
    }
}
