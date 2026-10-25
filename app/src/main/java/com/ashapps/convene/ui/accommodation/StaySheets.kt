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
import com.ashapps.convene.data.model.AccommodationPool
import com.ashapps.convene.data.model.AccommodationPoolDraft
import com.ashapps.convene.data.model.AccommodationRoomDraft
import com.ashapps.convene.data.model.AccommodationRoomGender
import com.ashapps.convene.data.model.AccommodationRoomType
import com.ashapps.convene.data.model.BedAllotDraft
import com.ashapps.convene.data.model.StayRequestDraft
import com.ashapps.convene.ui.components.EnumFilterChips
import com.ashapps.convene.data.model.conferenceStayPresets
import com.ashapps.convene.data.model.defaultStayWindow
import com.ashapps.convene.ui.components.ChoiceChips
import com.ashapps.convene.ui.components.FormSheetColumn
import com.ashapps.convene.ui.util.formatDayTime
import java.util.UUID

@Composable
fun AccommodationRequestSheet(onDone: (StayRequestDraft) -> Unit) {
    val presets = remember { conferenceStayPresets() }
    var selected by remember { mutableStateOf(presets.first().first) }
    val window = presets.firstOrNull { it.first == selected }?.second ?: defaultStayWindow()
    FormSheetColumn {
        Text("Request Stay", style = MaterialTheme.typography.headlineSmall)
        Text(
            "Pick dates inside the conference stay window.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        ChoiceChips(
            options = presets.map { it.first },
            selected = selected,
            onSelect = { selected = it },
            label = { it },
        )
        Text(
            "${formatDayTime(window.first)} → ${formatDayTime(window.second)}",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Button(
            {
                onDone(StayRequestDraft(checkInAt = window.first, checkOutAt = window.second))
            },
            Modifier.fillMaxWidth(),
        ) { Text("Submit request") }
        Spacer(Modifier.height(20.dp))
    }
}

@Composable
fun CreatePoolSheet(
    initial: AccommodationPool? = null,
    onDone: (AccommodationPoolDraft) -> Unit,
) {
    var name by remember(initial?.id) { mutableStateOf(initial?.name.orEmpty()) }
    var location by remember(initial?.id) { mutableStateOf(initial?.location.orEmpty()) }
    FormSheetColumn {
        Text(
            if (initial == null) "New pool" else "Edit pool",
            style = MaterialTheme.typography.headlineSmall,
        )
        OutlinedTextField(name, { name = it }, Modifier.fillMaxWidth(), label = { Text("Name") })
        OutlinedTextField(location, { location = it }, Modifier.fillMaxWidth(), label = { Text("Location") })
        Button(
            { onDone(AccommodationPoolDraft(name.trim(), location.trim())) },
            enabled = name.isNotBlank() && location.isNotBlank(),
            modifier = Modifier.fillMaxWidth(),
        ) { Text(if (initial == null) "Create pool" else "Save pool") }
        Spacer(Modifier.height(20.dp))
    }
}

@Composable
fun MoveRoomSheet(
    currentPoolId: UUID,
    pools: List<AccommodationPool>,
    onMove: (UUID) -> Unit,
) {
    val destinations = pools.filter { it.id != currentPoolId }
    FormSheetColumn {
        Text("Move room", style = MaterialTheme.typography.headlineSmall)
        Text(
            "Keeps guests. Pick the destination pool.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        destinations.forEach { pool ->
            Button(
                onClick = { onMove(pool.id) },
                modifier = Modifier.fillMaxWidth(),
            ) { Text(pool.name) }
        }
        if (destinations.isEmpty()) {
            Text("No other pools yet.", color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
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
    canSubmit: Boolean = true,
    header: @Composable () -> Unit = {},
    onSave: (AccommodationRoomDraft) -> Unit = {},
) {
    var number by remember { mutableStateOf(initial.number) }
    var floor by remember { mutableStateOf(initial.floor) }
    var type by remember { mutableStateOf(initial.type) }
    var capacity by remember { mutableIntStateOf(initial.capacity) }
    var notes by remember { mutableStateOf(initial.notes) }
    var gender by remember { mutableStateOf(initial.gender) }
    var ac by remember { mutableStateOf(initial.ac) }
    FormSheetColumn {
        Text(title, style = MaterialTheme.typography.headlineSmall)
        header()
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
        Text("Gender", style = MaterialTheme.typography.labelLarge)
        EnumFilterChips(
            options = AccommodationRoomGender.entries,
            selected = gender,
            onSelect = { gender = it },
            label = { it.name.lowercase().replaceFirstChar(Char::uppercase) },
            allLabel = "Any",
        )
        Text("AC", style = MaterialTheme.typography.labelLarge)
        ChoiceChips(
            options = listOf(null, true, false),
            selected = ac,
            onSelect = { ac = it },
            label = {
                when (it) {
                    true -> "AC"
                    false -> "Non-AC"
                    null -> "Unset"
                }
            },
        )
        OutlinedTextField(notes, { notes = it }, Modifier.fillMaxWidth(), label = { Text("Notes") }, minLines = 2)
        Button(
            {
                onSave(
                    AccommodationRoomDraft(
                        number.trim(),
                        floor.trim(),
                        type,
                        capacity,
                        notes.trim(),
                        gender,
                        ac,
                    ),
                )
            },
            enabled = canSubmit && number.isNotBlank() && floor.isNotBlank(),
            modifier = Modifier.fillMaxWidth(),
        ) { Text(submitLabel) }
        Spacer(Modifier.height(20.dp))
    }
}
