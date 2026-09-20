@file:OptIn(ExperimentalMaterial3Api::class)

package com.ashapps.convene.ui.transport

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.ashapps.convene.data.model.CabRequestDraft
import com.ashapps.convene.data.model.PickupLocation
import com.ashapps.convene.data.model.TransportFleetAssignment
import com.ashapps.convene.ui.components.ChoiceChips
import com.ashapps.convene.ui.components.FormSheetColumn
import com.ashapps.convene.ui.theme.ConveneSpacing

@Composable
fun RequestCabSheet(onSubmit: (CabRequestDraft) -> Unit) = CreateCabTaskSheet(onSubmit = onSubmit)

@Composable
fun CreateCabTaskSheet(
    onSubmit: (CabRequestDraft) -> Unit = {},
    onCreateAndAllot: ((CabRequestDraft, TransportFleetAssignment) -> Unit)? = null,
) {
    var name by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var pickup by remember { mutableStateOf(PickupLocation.AIRPORT) }
    var allotNow by remember { mutableStateOf(onCreateAndAllot != null) }
    var reg by remember { mutableStateOf("") }
    var driver by remember { mutableStateOf("") }
    var contact by remember { mutableStateOf("") }
    var model by remember { mutableStateOf("Innova") }
    FormSheetColumn {
        Text("Create Cab Task", style = MaterialTheme.typography.headlineSmall)
        OutlinedTextField(name, { name = it }, Modifier.fillMaxWidth(), label = { Text("Guest name") })
        OutlinedTextField(
            email,
            { email = it },
            Modifier.fillMaxWidth(),
            label = { Text("Guest email") },
            singleLine = true,
        )
        OutlinedTextField(notes, { notes = it }, Modifier.fillMaxWidth(), label = { Text("Notes") })
        Text("Pickup", style = MaterialTheme.typography.labelLarge)
        ChoiceChips(
            options = PickupLocation.entries,
            selected = pickup,
            onSelect = { pickup = it },
            label = { it.name.replace('_', ' ') },
        )
        if (onCreateAndAllot != null) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(allotNow, { allotNow = it })
                Text("Create & allot now")
            }
        }
        if (allotNow && onCreateAndAllot != null) {
            OutlinedTextField(reg, { reg = it }, Modifier.fillMaxWidth(), label = { Text("Registration") })
            OutlinedTextField(driver, { driver = it }, Modifier.fillMaxWidth(), label = { Text("Driver") })
            OutlinedTextField(contact, { contact = it }, Modifier.fillMaxWidth(), label = { Text("Driver contact") })
            OutlinedTextField(model, { model = it }, Modifier.fillMaxWidth(), label = { Text("Car model") })
        }
        val draft = CabRequestDraft(
            guestName = name.trim(),
            guestEmail = email.trim(),
            pickupLocation = pickup,
            expectedAt = System.currentTimeMillis() + 3_600_000,
            notes = notes,
        )
        val emailOk = email.trim().contains('@')
        val canCreate = name.isNotBlank() && emailOk && (!allotNow || (reg.isNotBlank() && driver.isNotBlank()))
        Button(
            {
                if (allotNow && onCreateAndAllot != null) {
                    onCreateAndAllot(
                        draft,
                        TransportFleetAssignment(
                            reg.trim(),
                            driver.trim(),
                            contact.ifBlank { "+91 90000 00000" },
                            model.ifBlank { "Innova" },
                        ),
                    )
                } else {
                    onSubmit(draft)
                }
            },
            enabled = canCreate,
            modifier = Modifier.fillMaxWidth(),
        ) { Text(if (allotNow) "Create & allot" else "Create") }
        Spacer(Modifier.height(20.dp))
    }
}

@Composable
fun AssignCabSheet(
    onAssign: (TransportFleetAssignment) -> Unit,
    initial: TransportFleetAssignment? = null,
    title: String = "Assign Cab",
    confirmLabel: String = "Assign",
) {
    var reg by remember(initial) { mutableStateOf(initial?.registrationNumber.orEmpty()) }
    var driver by remember(initial) { mutableStateOf(initial?.driverName.orEmpty()) }
    var contact by remember(initial) { mutableStateOf(initial?.driverContact.orEmpty()) }
    var model by remember(initial) { mutableStateOf(initial?.carModel ?: "Innova") }
    FormSheetColumn {
        Text(title, style = MaterialTheme.typography.headlineSmall)
        OutlinedTextField(reg, { reg = it }, Modifier.fillMaxWidth(), label = { Text("Registration") })
        OutlinedTextField(driver, { driver = it }, Modifier.fillMaxWidth(), label = { Text("Driver") })
        OutlinedTextField(contact, { contact = it }, Modifier.fillMaxWidth(), label = { Text("Driver contact") })
        OutlinedTextField(model, { model = it }, Modifier.fillMaxWidth(), label = { Text("Car model") })
        Button(
            {
                onAssign(
                    TransportFleetAssignment(
                        reg.trim(),
                        driver.trim(),
                        contact.ifBlank { "+91 90000 00000" },
                        model.ifBlank { "Innova" },
                    ),
                )
            },
            enabled = reg.isNotBlank() && driver.isNotBlank(),
            modifier = Modifier.fillMaxWidth(),
        ) { Text(confirmLabel) }
        Spacer(Modifier.height(20.dp))
    }
}

@Composable
fun NotifyTransportSheet() {
    Text(
        "Notify transport team",
        Modifier.padding(ConveneSpacing.lg),
        style = MaterialTheme.typography.headlineSmall,
    )
}
