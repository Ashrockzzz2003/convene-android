package com.ashapps.convene.ui.venue

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.ashapps.convene.data.model.Venue
import com.ashapps.convene.data.model.VenueDraft
import com.ashapps.convene.data.model.VenueType
import com.ashapps.convene.data.model.label
import com.ashapps.convene.ui.components.ChoiceChips
import com.ashapps.convene.ui.components.FormSheetColumn
import com.ashapps.convene.ui.components.PrimaryButton

@Composable
fun VenueFormSheet(
    initial: Venue? = null,
    title: String = if (initial == null) "New venue" else "Edit venue",
    submitLabel: String = if (initial == null) "Create venue" else "Save changes",
    isSaving: Boolean = false,
    errorMessage: String? = null,
    onSave: (VenueDraft) -> Unit,
) {
    var name by remember(initial?.id) { mutableStateOf(initial?.name.orEmpty()) }
    var description by remember(initial?.id) { mutableStateOf(initial?.description.orEmpty()) }
    var venueType by remember(initial?.id) {
        mutableStateOf(initial?.venueType ?: VenueType.HALL)
    }
    var isHidden by remember(initial?.id) { mutableStateOf(initial?.isHidden == true) }
    val canSubmit = name.isNotBlank() && !isSaving

    FormSheetColumn {
        Text(title, style = MaterialTheme.typography.headlineSmall)
        OutlinedTextField(
            value = name,
            onValueChange = { name = it },
            modifier = Modifier
                .fillMaxWidth()
                .testTag("venue_name_field"),
            label = { Text("Name") },
            singleLine = true,
        )
        OutlinedTextField(
            value = description,
            onValueChange = { description = it },
            modifier = Modifier
                .fillMaxWidth()
                .testTag("venue_description_field"),
            label = { Text("Description") },
            minLines = 2,
        )
        if (initial == null) {
            Text("Type", style = MaterialTheme.typography.labelLarge)
            ChoiceChips(
                options = VenueType.entries,
                selected = venueType,
                onSelect = { venueType = it },
                label = { it.label() },
            )
        }
        androidx.compose.foundation.layout.Row(Modifier.fillMaxWidth()) {
            Text("Hidden", Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
            Switch(
                checked = isHidden,
                onCheckedChange = { isHidden = it },
                modifier = Modifier.testTag("venue_hidden_switch"),
            )
        }
        errorMessage?.let {
            Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
        }
        Spacer(Modifier.height(4.dp))
        PrimaryButton(
            title = submitLabel,
            onClick = {
                onSave(
                    VenueDraft(
                        id = initial?.id,
                        name = name,
                        description = description,
                        venueType = venueType,
                        orgId = initial?.orgId,
                        isHidden = isHidden,
                    ),
                )
            },
            enabled = canSubmit,
            isLoading = isSaving,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("save_venue_button"),
        )
    }
}
