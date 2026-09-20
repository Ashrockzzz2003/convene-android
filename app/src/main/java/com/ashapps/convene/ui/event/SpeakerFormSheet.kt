package com.ashapps.convene.ui.event

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.ashapps.convene.data.model.EventSpeaker
import com.ashapps.convene.data.model.EventSpeakerDraft
import com.ashapps.convene.ui.components.FormSheetColumn
import com.ashapps.convene.ui.components.PrimaryButton

@Composable
fun SpeakerFormSheet(
    title: String = "Add speaker",
    submitLabel: String = "Save speaker",
    isSaving: Boolean = false,
    errorMessage: String? = null,
    initial: EventSpeaker? = null,
    onSave: (EventSpeakerDraft) -> Unit,
) {
    var name by remember(initial?.id) { mutableStateOf(initial?.name.orEmpty()) }
    var email by remember(initial?.id) { mutableStateOf(initial?.email.orEmpty()) }
    var speakerTitle by remember(initial?.id) { mutableStateOf(initial?.title.orEmpty()) }
    val canSubmit = name.isNotBlank() && email.contains('@') && !isSaving

    FormSheetColumn {
        Text(title, style = MaterialTheme.typography.headlineSmall)
        OutlinedTextField(
            value = name,
            onValueChange = { name = it },
            modifier = Modifier.fillMaxWidth(),
            label = { Text("Name") },
            singleLine = true,
        )
        OutlinedTextField(
            value = email,
            onValueChange = { email = it },
            modifier = Modifier.fillMaxWidth(),
            label = { Text("Email") },
            singleLine = true,
        )
        OutlinedTextField(
            value = speakerTitle,
            onValueChange = { speakerTitle = it },
            modifier = Modifier.fillMaxWidth(),
            label = { Text("Title (optional)") },
            singleLine = true,
        )
        errorMessage?.let {
            Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
        }
        Spacer(Modifier.height(4.dp))
        PrimaryButton(
            title = submitLabel,
            onClick = {
                onSave(
                    EventSpeakerDraft(
                        name = name,
                        email = email,
                        title = speakerTitle,
                    ),
                )
            },
            enabled = canSubmit,
            isLoading = isSaving,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}
