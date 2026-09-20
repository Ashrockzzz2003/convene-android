@file:OptIn(ExperimentalMaterial3Api::class)

package com.ashapps.convene.ui.accommodation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import com.ashapps.convene.data.model.AccommodationRoomDraft
import com.ashapps.convene.data.model.AccommodationRoomType
import com.ashapps.convene.data.model.BedAllotDraft
import com.ashapps.convene.data.model.StayRequestDraft
import com.ashapps.convene.data.model.defaultStayWindow
import com.ashapps.convene.ui.components.ChoiceChips
import com.ashapps.convene.ui.components.FormSheetColumn

@Composable
fun AccommodationRequestSheet(onDone: (StayRequestDraft) -> Unit) {
    val (defaultIn, defaultOut) = remember { defaultStayWindow() }
    FormSheetColumn {
        Text("Request Stay", style = MaterialTheme.typography.headlineSmall)
        Text(
            "Your stay request will be sent to the accommodation desk with a default 3-night window.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Button(
            {
                onDone(StayRequestDraft(checkInAt = defaultIn, checkOutAt = defaultOut))
            },
            Modifier.fillMaxWidth(),
        ) { Text("Submit request") }
        Spacer(Modifier.height(20.dp))
    }
}

@Composable
fun AssignGuestSheet(onAssign: (BedAllotDraft) -> Unit) {
    var name by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    val (defaultIn, defaultOut) = remember { defaultStayWindow() }
    FormSheetColumn {
        Text("Assign guest", style = MaterialTheme.typography.headlineSmall)
        OutlinedTextField(name, { name = it }, Modifier.fillMaxWidth(), label = { Text("Name") })
        OutlinedTextField(email, { email = it }, Modifier.fillMaxWidth(), label = { Text("Email") })
        OutlinedTextField(notes, { notes = it }, Modifier.fillMaxWidth(), label = { Text("Notes") })
        Text(
            "Stay defaults to the next 3 nights (check-in / check-out required by API).",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Button(
            {
                onAssign(
                    BedAllotDraft(
                        guestName = name.trim(),
                        guestEmail = email.trim(),
                        notes = notes.ifBlank { null },
                        checkInAt = defaultIn,
                        checkOutAt = defaultOut,
                    ),
                )
            },
            enabled = name.isNotBlank() && email.contains('@'),
            modifier = Modifier.fillMaxWidth(),
        ) { Text("Assign") }
        Spacer(Modifier.height(20.dp))
    }
}

@Composable
fun AccommodationRoomFormSheet(
    title: String = "Room editor",
    submitLabel: String = "Save room",
    initial: AccommodationRoomDraft = AccommodationRoomDraft("", "", AccommodationRoomType.TWIN, 2),
    onSave: (AccommodationRoomDraft) -> Unit = {},
) {
    var number by remember { mutableStateOf(initial.number) }
    var floor by remember { mutableStateOf(initial.floor) }
    var type by remember { mutableStateOf(initial.type) }
    var capacity by remember { mutableIntStateOf(initial.capacity) }
    var notes by remember { mutableStateOf(initial.notes) }
    FormSheetColumn {
        Text(title, style = MaterialTheme.typography.headlineSmall)
        OutlinedTextField(number, { number = it }, Modifier.fillMaxWidth(), label = { Text("Room number") })
        OutlinedTextField(floor, { floor = it }, Modifier.fillMaxWidth(), label = { Text("Floor") })
        Text("Type", style = MaterialTheme.typography.labelLarge)
        ChoiceChips(
            options = AccommodationRoomType.entries,
            selected = type,
            onSelect = { type = it },
            label = { it.name },
        )
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("Capacity: $capacity")
            Row {
                TextButton({ capacity = (capacity - 1).coerceAtLeast(1) }) { Text("−") }
                TextButton({ capacity = (capacity + 1).coerceAtMost(20) }) { Text("+") }
            }
        }
        OutlinedTextField(notes, { notes = it }, Modifier.fillMaxWidth(), label = { Text("Notes") }, minLines = 2)
        Button(
            { onSave(AccommodationRoomDraft(number.trim(), floor.trim(), type, capacity, notes.trim())) },
            enabled = number.isNotBlank() && floor.isNotBlank(),
            modifier = Modifier.fillMaxWidth(),
        ) { Text(submitLabel) }
        Spacer(Modifier.height(20.dp))
    }
}
