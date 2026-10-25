@file:OptIn(ExperimentalMaterial3Api::class)

package com.ashapps.convene.ui.staff

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.ashapps.convene.data.model.ConferenceRole
import com.ashapps.convene.data.model.StaffAssignment
import com.ashapps.convene.data.model.StaffCategory
import com.ashapps.convene.data.model.StaffMember
import com.ashapps.convene.data.model.label
import com.ashapps.convene.data.model.StaffOrgMembership
import com.ashapps.convene.data.model.StaffOrgRole
import com.ashapps.convene.data.model.StatusTarget
import com.ashapps.convene.data.model.Vertical
import com.ashapps.convene.data.model.WorkStatus
import com.ashapps.convene.ui.components.ChoiceChips
import com.ashapps.convene.ui.components.EnumFilterChips
import com.ashapps.convene.ui.components.FormSheetColumn
import com.ashapps.convene.ui.components.MultiChoiceChips
import com.ashapps.convene.ui.theme.ConveneSpacing

@Composable
fun StaffEditorSheet(
    member: StaffMember?,
    onDismiss: () -> Unit,
    onSave: (StaffMember) -> Unit,
    onDelete: (() -> Unit)? = null,
    canCreateGeneralAdmin: Boolean = false,
    canAssignOrgAdmin: Boolean = false,
    /** Orgs the caller may attach/detach. Empty → no org chips (should not open write UI). */
    writableVerticals: Set<Vertical> = emptySet(),
) {
    var name by remember(member) { mutableStateOf(member?.name.orEmpty()) }
    var email by remember(member) { mutableStateOf(member?.email.orEmpty()) }
    var phone by remember(member) { mutableStateOf(member?.phone.orEmpty()) }
    var category by remember(member) {
        mutableStateOf(member?.category ?: StaffCategory.OTHER)
    }
    var conferenceRole by remember(member) { mutableStateOf(member?.conferenceRole) }
    var affiliation by remember(member) { mutableStateOf(member?.affiliation.orEmpty()) }
    var demoPassword by remember(member) { mutableStateOf(member?.demoPassword == true) }
    var memberships by remember(member) {
        mutableStateOf(member?.memberships.orEmpty())
    }
    var isGeneralAdmin by remember(member) {
        mutableStateOf(member?.isGeneralAdmin == true)
    }
    val isEditing = member != null
    val showGeneralAdminOption = canCreateGeneralAdmin || member?.isGeneralAdmin == true
    val needsOrg = !isGeneralAdmin
    val canManageAnyOrg = writableVerticals.isNotEmpty()
    val availableOrgs = writableVerticals
        .sortedBy { it.name }
        .filter { vertical -> memberships.none { it.vertical == vertical } }
    val roleOptions = if (canAssignOrgAdmin) {
        listOf(StaffOrgRole.MEMBER, StaffOrgRole.ADMIN)
    } else {
        listOf(StaffOrgRole.MEMBER)
    }
    val editableMemberships = memberships.filter { it.vertical in writableVerticals }
    val lockedMemberships = memberships.filter { it.vertical !in writableVerticals }
    val canSave = name.isNotBlank() &&
        email.contains('@') &&
        (isGeneralAdmin || memberships.isNotEmpty()) &&
        (isEditing || isGeneralAdmin || canManageAnyOrg)

    FormSheetColumn {
        Text(
            if (!isEditing) "Add Staff Member" else "Edit Staff Member",
            style = MaterialTheme.typography.headlineSmall,
        )
        OutlinedTextField(name, { name = it }, Modifier.fillMaxWidth(), label = { Text("Name") })
        OutlinedTextField(
            email,
            { if (!isEditing) email = it },
            Modifier.fillMaxWidth(),
            enabled = !isEditing,
            label = { Text("Email") },
            supportingText = if (isEditing) {
                { Text("Email can’t be changed after create.") }
            } else {
                null
            },
        )
        OutlinedTextField(
            phone,
            { phone = it },
            Modifier.fillMaxWidth(),
            label = { Text("Phone (optional)") },
        )
        if (showGeneralAdminOption && !isEditing) {
            Text("Account type", style = MaterialTheme.typography.labelLarge)
            ChoiceChips(
                options = listOf(false, true),
                selected = isGeneralAdmin,
                onSelect = {
                    isGeneralAdmin = it
                    if (it) memberships = emptyList()
                },
                label = { if (it) "General admin" else "Vertical staff" },
            )
            if (isGeneralAdmin) {
                Text(
                    "Cross-vertical ops admin. Org memberships are optional.",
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
        Text("Type", style = MaterialTheme.typography.labelLarge)
        ChoiceChips(
            options = StaffCategory.entries,
            selected = category,
            onSelect = { category = it },
            label = { it.label() },
        )
        OutlinedTextField(
            affiliation,
            { affiliation = it },
            Modifier.fillMaxWidth(),
            label = { Text("Affiliation (optional)") },
        )
        Text("Conference role", style = MaterialTheme.typography.labelLarge)
        EnumFilterChips(
            options = ConferenceRole.entries,
            selected = conferenceRole,
            onSelect = { conferenceRole = it },
            label = { it.label() },
            allLabel = "None",
        )
        if (!isEditing) {
            Text("Password", style = MaterialTheme.typography.labelLarge)
            ChoiceChips(
                options = listOf(false, true),
                selected = demoPassword,
                onSelect = { demoPassword = it },
                label = { if (it) "Shared demo" else "Provisional" },
            )
        }

        if (!isGeneralAdmin) {
            Text("Org memberships", style = MaterialTheme.typography.labelLarge)
            Text(
                if (canAssignOrgAdmin) {
                    "Each org has its own role. You can attach any org."
                } else {
                    "You can only attach people to orgs you administer."
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (lockedMemberships.isNotEmpty()) {
                Text(
                    "Other orgs (view only)",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                lockedMemberships.forEach { membership ->
                    OrgMembershipRow(
                        membership = membership,
                        roleOptions = listOf(membership.role),
                        canAssignOrgAdmin = false,
                        editable = false,
                        onRoleChange = {},
                        onRemove = {},
                    )
                }
            }
            if (memberships.isEmpty()) {
                Text(
                    if (needsOrg) "Add at least one org below." else "No vertical memberships.",
                    style = MaterialTheme.typography.bodySmall,
                    color = if (needsOrg) {
                        MaterialTheme.colorScheme.error
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                )
            }
            editableMemberships.forEach { membership ->
                OrgMembershipRow(
                    membership = membership,
                    roleOptions = roleOptions,
                    canAssignOrgAdmin = canAssignOrgAdmin,
                    editable = true,
                    onRoleChange = { role ->
                        memberships = memberships.map {
                            if (it.vertical == membership.vertical) it.copy(role = role) else it
                        }
                    },
                    onRemove = {
                        memberships = memberships.filterNot { it.vertical == membership.vertical }
                    },
                )
            }
            if (availableOrgs.isNotEmpty()) {
                Text("Add org", style = MaterialTheme.typography.labelLarge)
                MultiChoiceChips(
                    options = availableOrgs,
                    selected = emptySet(),
                    onToggle = { org ->
                        memberships = memberships + StaffOrgMembership(org, StaffOrgRole.MEMBER)
                    },
                    label = { it.label() },
                )
                if (!canAssignOrgAdmin) {
                    Text(
                        "New memberships start as member. Org admin can only be assigned by platform or general admin.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            } else if (!canManageAnyOrg && !isEditing) {
                Text(
                    "You don’t have staff.write on any org, so you can’t attach memberships.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                )
            }
        } else if (canAssignOrgAdmin) {
            Text("Org memberships (optional)", style = MaterialTheme.typography.labelLarge)
            memberships.forEach { membership ->
                OrgMembershipRow(
                    membership = membership,
                    roleOptions = roleOptions,
                    canAssignOrgAdmin = canAssignOrgAdmin,
                    editable = membership.vertical in writableVerticals,
                    onRoleChange = { role ->
                        memberships = memberships.map {
                            if (it.vertical == membership.vertical) it.copy(role = role) else it
                        }
                    },
                    onRemove = {
                        if (membership.vertical in writableVerticals) {
                            memberships = memberships.filterNot { it.vertical == membership.vertical }
                        }
                    },
                )
            }
            if (availableOrgs.isNotEmpty()) {
                Text("Add org", style = MaterialTheme.typography.labelLarge)
                MultiChoiceChips(
                    options = availableOrgs,
                    selected = emptySet(),
                    onToggle = { org ->
                        memberships = memberships + StaffOrgMembership(org, StaffOrgRole.MEMBER)
                    },
                    label = { it.label() },
                )
            }
        }

        Button(
            {
                val phoneValue = phone.trim().ifBlank { null }
                onSave(
                    member?.copy(
                        name = name,
                        phone = phoneValue,
                        category = category,
                        conferenceRole = conferenceRole,
                        affiliation = affiliation.trim().ifBlank { null },
                        memberships = memberships,
                        isGeneralAdmin = member.isGeneralAdmin,
                    ) ?: StaffMember(
                        name = name,
                        email = email.trim().lowercase(),
                        phone = phoneValue,
                        category = category,
                        conferenceRole = conferenceRole,
                        affiliation = affiliation.trim().ifBlank { null },
                        demoPassword = demoPassword,
                        memberships = memberships,
                        isGeneralAdmin = isGeneralAdmin,
                    ),
                )
            },
            enabled = canSave,
            modifier = Modifier.fillMaxWidth(),
        ) { Text("Save") }
        if (onDelete != null) {
            TextButton(onDelete, Modifier.fillMaxWidth()) {
                Text("Delete", color = MaterialTheme.colorScheme.error)
            }
        }
        TextButton(onDismiss, Modifier.fillMaxWidth()) { Text("Cancel") }
        Spacer(Modifier.height(20.dp))
    }
}

@Composable
private fun OrgMembershipRow(
    membership: StaffOrgMembership,
    roleOptions: List<StaffOrgRole>,
    canAssignOrgAdmin: Boolean,
    editable: Boolean,
    onRoleChange: (StaffOrgRole) -> Unit,
    onRemove: () -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
    ) {
        Column(
            Modifier.padding(ConveneSpacing.md),
            verticalArrangement = Arrangement.spacedBy(ConveneSpacing.sm),
        ) {
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    membership.vertical.label(),
                    style = MaterialTheme.typography.titleMedium,
                )
                if (editable) {
                    IconButton(onClick = onRemove) {
                        Icon(
                            Icons.Default.Close,
                            contentDescription = "Remove ${membership.vertical.label()}",
                        )
                    }
                }
            }
            if (!editable) {
                Text(
                    if (membership.role == StaffOrgRole.ADMIN) "Role · Admin · locked" else "Role · Member · locked",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else if (canAssignOrgAdmin || membership.role in roleOptions) {
                val options = if (membership.role !in roleOptions) {
                    roleOptions + membership.role
                } else {
                    roleOptions
                }
                ChoiceChips(
                    options = options,
                    selected = membership.role,
                    onSelect = onRoleChange,
                    label = { if (it == StaffOrgRole.ADMIN) "Admin" else "Member" },
                )
            } else {
                Text(
                    if (membership.role == StaffOrgRole.ADMIN) "Role · Admin" else "Role · Member",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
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
