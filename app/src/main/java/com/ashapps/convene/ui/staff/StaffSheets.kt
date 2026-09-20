@file:OptIn(ExperimentalMaterial3Api::class)

package com.ashapps.convene.ui.staff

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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.ashapps.convene.data.model.StaffAssignment
import com.ashapps.convene.data.model.StaffCategory
import com.ashapps.convene.data.model.StaffMember
import com.ashapps.convene.data.model.StatusTarget
import com.ashapps.convene.data.model.WorkStatus
import com.ashapps.convene.ui.components.ChoiceChips
import com.ashapps.convene.ui.components.FormSheetColumn

@Composable
fun StaffEditorSheet(
    member: StaffMember?,
    onDismiss: () -> Unit,
    onSave: (StaffMember) -> Unit,
    onDelete: (() -> Unit)? = null,
) {
    var name by remember(member) { mutableStateOf(member?.name.orEmpty()) }
    var email by remember(member) { mutableStateOf(member?.email.orEmpty()) }
    FormSheetColumn {
        Text(if (member == null) "Add Staff Member" else "Edit Staff Member", style = MaterialTheme.typography.headlineSmall)
        OutlinedTextField(name, { name = it }, Modifier.fillMaxWidth(), label = { Text("Name") })
        OutlinedTextField(email, { email = it }, Modifier.fillMaxWidth(), label = { Text("Email") })
        Button(
            {
                onSave(
                    member?.copy(name = name, email = email)
                        ?: StaffMember(name = name, email = email, category = StaffCategory.OTHER),
                )
            },
            enabled = name.isNotBlank() && email.contains('@'),
            modifier = Modifier.fillMaxWidth(),
        ) { Text("Save") }
        if (onDelete != null) TextButton(onDelete, Modifier.fillMaxWidth()) { Text("Delete", color = MaterialTheme.colorScheme.error) }
        TextButton(onDismiss, Modifier.fillMaxWidth()) { Text("Cancel") }
        Spacer(Modifier.height(20.dp))
    }
}

@Composable
fun StaffAssignmentEditorSheet(
    target: StatusTarget,
    members: List<StaffMember>,
    existing: StaffAssignment?,
    onDismiss: () -> Unit,
    onSave: (StaffAssignment) -> Unit,
    onDelete: (() -> Unit)? = null,
) {
    var staffId by remember(existing) { mutableStateOf(existing?.staffId ?: members.firstOrNull()?.id) }
    var role by remember(existing) { mutableStateOf(existing?.role.orEmpty()) }
    var notes by remember(existing) { mutableStateOf(existing?.notes.orEmpty()) }
    var status by remember(existing) { mutableStateOf(existing?.status ?: WorkStatus.UPCOMING) }
    FormSheetColumn {
        Text(if (existing == null) "Add task" else "Edit task", style = MaterialTheme.typography.headlineSmall)
        if (members.isNotEmpty()) {
            Text("Staff member", style = MaterialTheme.typography.labelLarge)
            ChoiceChips(
                options = members,
                selected = members.firstOrNull { it.id == staffId } ?: members.first(),
                onSelect = { staffId = it.id },
                label = { it.name },
            )
        }
        OutlinedTextField(role, { role = it }, Modifier.fillMaxWidth(), label = { Text("Title") })
        OutlinedTextField(
            notes,
            { notes = it },
            Modifier.fillMaxWidth(),
            label = { Text("Description (optional)") },
            minLines = 2,
        )
        ChoiceChips(
            options = WorkStatus.entries,
            selected = status,
            onSelect = { status = it },
            label = { it.name.replace('_', ' ') },
        )
        Button(
            onClick = {
                val sid = staffId ?: return@Button
                onSave(
                    existing?.copy(
                        staffId = sid,
                        role = role,
                        notes = notes.trim().ifBlank { null },
                        status = status,
                    ) ?: StaffAssignment(
                        staffId = sid,
                        target = target,
                        role = role,
                        notes = notes.trim().ifBlank { null },
                        status = status,
                    ),
                )
            },
            enabled = staffId != null && role.isNotBlank(),
            modifier = Modifier.fillMaxWidth(),
        ) { Text("Save") }
        if (onDelete != null) TextButton(onDelete, Modifier.fillMaxWidth()) { Text("Remove", color = MaterialTheme.colorScheme.error) }
        TextButton(onDismiss, Modifier.fillMaxWidth()) { Text("Cancel") }
        Spacer(Modifier.height(20.dp))
    }
}
