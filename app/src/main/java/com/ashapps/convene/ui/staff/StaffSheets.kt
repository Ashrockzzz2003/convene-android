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
import com.ashapps.convene.data.model.StaffOrgRole
import com.ashapps.convene.data.model.StatusTarget
import com.ashapps.convene.data.model.Vertical
import com.ashapps.convene.data.model.WorkStatus
import com.ashapps.convene.ui.components.ChoiceChips
import com.ashapps.convene.ui.components.FormSheetColumn
import com.ashapps.convene.ui.components.MultiChoiceChips

@Composable
fun StaffEditorSheet(
    member: StaffMember?,
    onDismiss: () -> Unit,
    onSave: (StaffMember) -> Unit,
    onDelete: (() -> Unit)? = null,
    canCreateGeneralAdmin: Boolean = false,
    canAssignOrgAdmin: Boolean = false,
) {
    var name by remember(member) { mutableStateOf(member?.name.orEmpty()) }
    var email by remember(member) { mutableStateOf(member?.email.orEmpty()) }
    var category by remember(member) {
        mutableStateOf(member?.category ?: StaffCategory.OTHER)
    }
    var orgs by remember(member) {
        mutableStateOf(member?.verticals.orEmpty())
    }
    var isGeneralAdmin by remember(member) {
        mutableStateOf(member?.isGeneralAdmin == true)
    }
    var orgRole by remember(member) {
        mutableStateOf(member?.orgRole ?: StaffOrgRole.MEMBER)
    }
    val showGeneralAdminOption = canCreateGeneralAdmin || member?.isGeneralAdmin == true
    val needsOrg = !isGeneralAdmin
    val showOrgRole = member == null && needsOrg
    val canSave = name.isNotBlank() && email.contains('@') && (!needsOrg || orgs.isNotEmpty())
    FormSheetColumn {
        Text(if (member == null) "Add Staff Member" else "Edit Staff Member", style = MaterialTheme.typography.headlineSmall)
        OutlinedTextField(name, { name = it }, Modifier.fillMaxWidth(), label = { Text("Name") })
        OutlinedTextField(email, { email = it }, Modifier.fillMaxWidth(), label = { Text("Email") })
        if (showGeneralAdminOption && member == null) {
            Text("Account type", style = MaterialTheme.typography.labelLarge)
            ChoiceChips(
                options = listOf(false, true),
                selected = isGeneralAdmin,
                onSelect = { isGeneralAdmin = it },
                label = { if (it) "General admin" else "Vertical staff" },
            )
            if (isGeneralAdmin) {
                Text(
                    "Cross-vertical ops admin. Orgs are optional.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        if (member?.isGeneralAdmin == true) {
            Text(
                "General admin",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
            )
        }
        if (showOrgRole) {
            Text("Org role", style = MaterialTheme.typography.labelLarge)
            val roleOptions = if (canAssignOrgAdmin) {
                listOf(StaffOrgRole.MEMBER, StaffOrgRole.ADMIN)
            } else {
                listOf(StaffOrgRole.MEMBER)
            }
            ChoiceChips(
                options = roleOptions,
                selected = if (orgRole in roleOptions) orgRole else StaffOrgRole.MEMBER,
                onSelect = { orgRole = it },
                label = { if (it == StaffOrgRole.ADMIN) "Admin" else "Member" },
            )
            if (!canAssignOrgAdmin) {
                Text(
                    "Org admin can only be assigned by platform or general admin.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        if (member != null && !member.isGeneralAdmin) {
            Text(
                "Org role · ${if (member.orgRole == StaffOrgRole.ADMIN) "Admin" else "Member"}",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Text("Type", style = MaterialTheme.typography.labelLarge)
        ChoiceChips(
            options = StaffCategory.entries,
            selected = category,
            onSelect = { category = it },
            label = {
                when (it) {
                    StaffCategory.COLLEGE_STAFF -> "College staff"
                    StaffCategory.STUDENT -> "Student"
                    StaffCategory.OTHER -> "Other"
                }
            },
        )
        Text(if (needsOrg) "Orgs" else "Orgs (optional)", style = MaterialTheme.typography.labelLarge)
        MultiChoiceChips(
            options = Vertical.entries,
            selected = orgs,
            onToggle = { org ->
                orgs = if (org in orgs) orgs - org else orgs + org
            },
            label = { it.name.lowercase().replaceFirstChar(Char::uppercase) },
        )
        if (needsOrg && orgs.isEmpty()) {
            Text(
                "Pick at least one org.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
            )
        }
        Button(
            {
                onSave(
                    member?.copy(
                        name = name,
                        email = email,
                        category = category,
                        verticals = orgs,
                        isGeneralAdmin = member.isGeneralAdmin,
                        orgRole = member.orgRole,
                    ) ?: StaffMember(
                        name = name,
                        email = email,
                        category = category,
                        verticals = orgs,
                        isGeneralAdmin = isGeneralAdmin,
                        orgRole = if (isGeneralAdmin) StaffOrgRole.MEMBER else orgRole,
                    ),
                )
            },
            enabled = canSave,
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
