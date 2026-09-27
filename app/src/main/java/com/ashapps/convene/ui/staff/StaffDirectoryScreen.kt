@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)

package com.ashapps.convene.ui.staff

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import com.ashapps.convene.ui.components.ConveneModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ashapps.convene.data.model.StaffCategory
import com.ashapps.convene.data.model.StaffMember
import com.ashapps.convene.data.model.StaffOrgRole
import com.ashapps.convene.data.model.Vertical
import com.ashapps.convene.ui.components.ConveneCreateFab
import com.ashapps.convene.ui.components.ConveneDetailScaffold
import com.ashapps.convene.ui.components.DetailHeroCard
import com.ashapps.convene.ui.components.DetailHeroHeader
import com.ashapps.convene.ui.components.EmptyState
import com.ashapps.convene.ui.components.EnumFilterChips
import com.ashapps.convene.ui.components.ExpressiveGroupHeader
import com.ashapps.convene.ui.components.InitialsAvatar
import com.ashapps.convene.ui.components.SearchField
import com.ashapps.convene.ui.components.StatusTone
import com.ashapps.convene.ui.components.TonalStatusChip
import com.ashapps.convene.ui.components.expressiveGroupShape
import com.ashapps.convene.ui.theme.ConveneSpacing

private data class StaffOrgGroup(
    val org: Vertical?,
    val members: List<StaffMember>,
    val isGeneralAdminSection: Boolean = false,
)

@Composable
fun StaffDirectoryScreen(onBack: () -> Unit, viewModel: StaffViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var editing by remember { mutableStateOf<StaffMember?>(null) }
    var showEditor by remember { mutableStateOf(false) }
    var orgFilter by remember { mutableStateOf<Vertical?>(null) }
    var typeFilter by remember { mutableStateOf<StaffCategory?>(null) }

    val orgOptions = remember(state.members) {
        Vertical.entries.filter { org -> state.members.any { org in it.verticals } }
    }
    val filteredMembers = remember(state.members, typeFilter) {
        if (typeFilter == null) state.members
        else state.members.filter { it.category == typeFilter }
    }
    val groups = remember(filteredMembers, orgFilter) {
        groupStaffByOrg(filteredMembers, orgFilter)
    }
    val visibleCount = remember(groups) { groups.sumOf { it.members.size } }

    ConveneDetailScaffold(
        title = "Hub › Staff",
        onBack = onBack,
        subtitle = "Directory",
        onRefresh = { viewModel.load() },
        refreshing = state.loading,
        floatingActionButton = {
            ConveneCreateFab(
                onClick = {
                    editing = null
                    showEditor = true
                },
                contentDescription = "Add staff",
                icon = Icons.Default.Add,
                enabled = state.canWrite,
            )
        },
    ) { padding ->
        LazyColumn(
            Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(ConveneSpacing.lg),
            verticalArrangement = Arrangement.spacedBy(ConveneSpacing.sm),
        ) {
            item {
                DetailHeroCard {
                    DetailHeroHeader(
                        title = "Staff directory",
                        overline = "People",
                        status = "${state.members.size} people",
                        statusTone = StatusTone.Info,
                    )
                    Text(
                        "Filter by type and org · grouped by org.",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    state.errorMessage?.let { message ->
                        Text(
                            message,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                }
            }
            item { SearchField(state.query, viewModel::search, "Search staff") }
            item {
                EnumFilterChips(
                    options = StaffCategory.entries,
                    selected = typeFilter,
                    onSelect = { typeFilter = it },
                    label = { it.label() },
                    allLabel = "All types",
                )
            }
            if (orgOptions.isNotEmpty()) {
                item {
                    EnumFilterChips(
                        options = orgOptions,
                        selected = orgFilter,
                        onSelect = { orgFilter = it },
                        label = { it.label() },
                        allLabel = "All orgs",
                    )
                }
            }
            groups.forEach { group ->
                val headerKey = when {
                    group.isGeneralAdminSection -> "general-admin"
                    else -> "header-${group.org?.name ?: "none"}"
                }
                stickyHeader(key = headerKey) {
                    ExpressiveGroupHeader(
                        title = when {
                            group.isGeneralAdminSection -> "General admin"
                            else -> group.org?.label() ?: "No org"
                        },
                        count = group.members.size,
                        tone = when {
                            group.isGeneralAdminSection -> StatusTone.Critical
                            else -> group.org.tone()
                        },
                    )
                }
                itemsIndexed(
                    items = group.members,
                    key = { _, member -> "$headerKey-${member.id}" },
                ) { index, member ->
                    StaffMemberCard(
                        member = member,
                        shape = expressiveGroupShape(index, group.members.size),
                        modifier = Modifier.clickable(enabled = state.canWrite) {
                            editing = member
                            showEditor = true
                        },
                    )
                }
            }
            if (visibleCount == 0 && !state.loading) {
                item { EmptyState("No staff members match this search.") }
            }
        }
    }
    if (showEditor && state.canWrite) {
        ConveneModalBottomSheet(
            onDismissRequest = { showEditor = false },
        ) {
            StaffEditorSheet(
                editing,
                { showEditor = false },
                {
                    viewModel.save(it)
                    showEditor = false
                },
                editing?.let {
                    {
                        viewModel.delete(it.id)
                        showEditor = false
                    }
                },
                canCreateGeneralAdmin = state.canCreateGeneralAdmin,
                canAssignOrgAdmin = state.canAssignOrgAdmin,
                writableVerticals = state.writableVerticals,
            )
        }
    }
    state.provisionalPassword?.let { password ->
        AlertDialog(
            onDismissRequest = viewModel::dismissProvisionalPassword,
            title = { Text("Account created") },
            text = {
                Text(
                    "Share this one-time password with the new staff member — it won’t be shown again.\n\n$password",
                )
            },
            confirmButton = {
                TextButton(onClick = viewModel::dismissProvisionalPassword) { Text("Got it") }
            },
        )
    }
}

@Composable
private fun StaffMemberCard(
    member: StaffMember,
    shape: Shape,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = shape,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
    ) {
        Column(
            Modifier.padding(ConveneSpacing.lg),
            verticalArrangement = Arrangement.spacedBy(ConveneSpacing.sm),
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(ConveneSpacing.md),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                InitialsAvatar(member.name)
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(member.name, style = MaterialTheme.typography.titleMedium)
                    Text(
                        member.email,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    member.phone?.takeIf { it.isNotBlank() }?.let { phone ->
                        Text(
                            phone,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                TonalStatusChip(member.category.label(), member.category.tone())
            }
            if (member.isGeneralAdmin) {
                TonalStatusChip("General admin", StatusTone.Critical)
            }
            if (member.memberships.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(ConveneSpacing.xs),
                    verticalArrangement = Arrangement.spacedBy(ConveneSpacing.xs),
                ) {
                    member.memberships
                        .sortedBy { it.vertical.name }
                        .forEach { membership ->
                            val roleLabel =
                                if (membership.role == StaffOrgRole.ADMIN) "Admin" else "Member"
                            TonalStatusChip(
                                "${membership.vertical.label()} · $roleLabel",
                                if (membership.role == StaffOrgRole.ADMIN) {
                                    StatusTone.Attention
                                } else {
                                    membership.vertical.tone()
                                },
                            )
                        }
                }
            } else if (!member.isGeneralAdmin) {
                TonalStatusChip("Unassigned", StatusTone.Neutral)
            }
        }
    }
}

private fun groupStaffByOrg(
    members: List<StaffMember>,
    filter: Vertical?,
): List<StaffOrgGroup> {
    val generalAdmins = members
        .filter { it.isGeneralAdmin }
        .sortedBy { it.name.lowercase() }
    val verticalMembers = members.filter { !it.isGeneralAdmin }

    if (filter != null) {
        val filtered = verticalMembers
            .filter { filter in it.verticals }
            .sortedBy { it.name.lowercase() }
        return buildList {
            if (generalAdmins.isNotEmpty()) {
                add(StaffOrgGroup(null, generalAdmins, isGeneralAdminSection = true))
            }
            if (filtered.isNotEmpty()) add(StaffOrgGroup(filter, filtered))
        }
    }
    val groups = Vertical.entries.mapNotNull { org ->
        val inOrg = verticalMembers
            .filter { org in it.verticals }
            .sortedBy { it.name.lowercase() }
        if (inOrg.isEmpty()) null else StaffOrgGroup(org, inOrg)
    }
    val unassigned = verticalMembers
        .filter { it.verticals.isEmpty() }
        .sortedBy { it.name.lowercase() }
    return buildList {
        if (generalAdmins.isNotEmpty()) {
            add(StaffOrgGroup(null, generalAdmins, isGeneralAdminSection = true))
        }
        addAll(groups)
        if (unassigned.isNotEmpty()) {
            add(StaffOrgGroup(null, unassigned))
        }
    }
}

private fun Vertical.label(): String =
    name.lowercase().replaceFirstChar(Char::uppercase)

private fun StaffCategory.label(): String = when (this) {
    StaffCategory.COLLEGE_STAFF -> "College staff"
    StaffCategory.STUDENT -> "Student"
    StaffCategory.OTHER -> "Other"
}

private fun Vertical?.tone(): StatusTone = when (this) {
    Vertical.HALL -> StatusTone.Info
    Vertical.PR -> StatusTone.Attention
    Vertical.FOOD -> StatusTone.Positive
    Vertical.SPONSOR -> StatusTone.Attention
    Vertical.TRANSPORT -> StatusTone.Info
    Vertical.ACCOMMODATION -> StatusTone.Positive
    Vertical.FINANCE -> StatusTone.Critical
    Vertical.DESIGN -> StatusTone.Attention
    null -> StatusTone.Neutral
}

private fun StaffCategory.tone(): StatusTone = when (this) {
    StaffCategory.COLLEGE_STAFF -> StatusTone.Info
    StaffCategory.STUDENT -> StatusTone.Positive
    StaffCategory.OTHER -> StatusTone.Neutral
}
