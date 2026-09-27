@file:OptIn(ExperimentalMaterial3Api::class)

package com.ashapps.convene.ui.staff

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import com.ashapps.convene.ui.components.ConveneModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ashapps.convene.data.model.StaffAssignment
import com.ashapps.convene.data.model.StatusTarget
import com.ashapps.convene.data.model.StatusTargetType
import com.ashapps.convene.data.model.WorkStatus
import com.ashapps.convene.ui.components.ConveneCreateFab
import com.ashapps.convene.ui.components.ConveneDetailScaffold
import com.ashapps.convene.ui.components.DetailHeroCard
import com.ashapps.convene.ui.components.DetailHeroHeader
import com.ashapps.convene.ui.components.DetailMetricRow
import com.ashapps.convene.ui.components.DetailMetricTile
import com.ashapps.convene.ui.components.DetailSectionLabel
import com.ashapps.convene.ui.components.EmptyState
import com.ashapps.convene.ui.components.EnumFilterChips
import com.ashapps.convene.ui.components.InitialsAvatar
import com.ashapps.convene.ui.components.StatusTone
import com.ashapps.convene.ui.components.TonalStatusChip
import com.ashapps.convene.ui.theme.ConveneSpacing
import java.util.UUID

@Composable
fun StaffAssignmentsScreen(
    type: String,
    id: String,
    onBack: () -> Unit,
    viewModel: StaffAssignmentsViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var editing by remember { mutableStateOf<StaffAssignment?>(null) }
    var showEditor by remember { mutableStateOf(false) }
    var statusFilter by remember { mutableStateOf<WorkStatus?>(null) }
    val target = remember(type, id) {
        StatusTarget(StatusTargetType.valueOf(type), UUID.fromString(id))
    }
    LaunchedEffect(type, id) { viewModel.load(type, id) }

    val visible = state.assignments.filter { statusFilter == null || it.status == statusFilter }
    val ongoing = state.assignments.count { it.status == WorkStatus.ONGOING }
    val atRisk = state.assignments.count { it.status == WorkStatus.AT_RISK }

    ConveneDetailScaffold(
        title = "Ops › Staff",
        onBack = onBack,
        subtitle = type.replace('_', ' ').lowercase().replaceFirstChar(Char::uppercase),
        onRefresh = { viewModel.refresh() },
        refreshing = state.loading,
        floatingActionButton = {
            ConveneCreateFab(
                onClick = {
                    editing = null
                    showEditor = true
                },
                contentDescription = "Add assignment",
                icon = Icons.Default.Add,
                enabled = state.canWrite,
            )
        },
    ) { padding ->
        LazyColumn(
            Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(ConveneSpacing.lg),
            verticalArrangement = Arrangement.spacedBy(ConveneSpacing.md),
        ) {
            state.errorMessage?.let { message ->
                item {
                    Text(
                        message,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }
            item {
                DetailHeroCard {
                    DetailHeroHeader(
                        title = "Staff assignments",
                        overline = "Assignments",
                        status = if (atRisk > 0) "$atRisk at risk" else "${state.assignments.size} on roster",
                        statusTone = if (atRisk > 0) StatusTone.Critical else StatusTone.Info,
                    )
                    Text(
                        "Who is covering this target right now.",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            item {
                DetailMetricRow {
                    DetailMetricTile("Assigned", state.assignments.size.toString(), StatusTone.Info)
                    DetailMetricTile("Ongoing", ongoing.toString(), StatusTone.Positive)
                    DetailMetricTile("At risk", atRisk.toString(), StatusTone.Critical)
                }
            }
            item {
                EnumFilterChips(
                    options = WorkStatus.entries,
                    selected = statusFilter,
                    onSelect = { statusFilter = it },
                    label = { it.name.replace('_', ' ') },
                )
            }
            item { DetailSectionLabel("People · ${visible.size}") }
            items(visible, key = { it.id }) { assignment ->
                val member = state.members.firstOrNull { it.id == assignment.staffId }
                val name = member?.name ?: "Unknown staff"
                AssignmentCard(
                    name = name,
                    email = member?.email?.takeIf { it.isNotBlank() },
                    role = assignment.role,
                    notes = assignment.notes,
                    status = assignment.status,
                    modifier = Modifier.clickable(enabled = state.canWrite) {
                        editing = assignment
                        showEditor = true
                    },
                )
            }
            if (visible.isEmpty() && !state.loading) {
                item {
                    EmptyState(
                        if (state.canWrite) {
                            "No staff assigned yet. Tap + to add someone."
                        } else {
                            "No staff assigned yet."
                        },
                    )
                }
            }
        }
    }
    if (showEditor && state.canWrite) {
        ConveneModalBottomSheet(onDismissRequest = { showEditor = false }) {
            StaffAssignmentEditorSheet(
                target = target,
                members = state.members,
                existing = editing,
                onDismiss = { showEditor = false },
                onSave = {
                    viewModel.save(it)
                    showEditor = false
                },
                onDelete = editing?.let { a ->
                    {
                        viewModel.delete(a.id)
                        showEditor = false
                    }
                },
            )
        }
    }
}

@Composable
private fun AssignmentCard(
    name: String,
    email: String?,
    role: String,
    notes: String?,
    status: WorkStatus,
    modifier: Modifier = Modifier,
) {
    val tone = status.tone()
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.extraLarge,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
    ) {
        Row(
            Modifier.padding(ConveneSpacing.lg),
            horizontalArrangement = Arrangement.spacedBy(ConveneSpacing.md),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            InitialsAvatar(name)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(name, style = MaterialTheme.typography.titleMedium)
                Text(role, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
                notes?.takeIf { it.isNotBlank() }?.let {
                    Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                email?.let {
                    Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            TonalStatusChip(status.name.replace('_', ' '), tone)
        }
    }
}

private fun WorkStatus.tone(): StatusTone = when (this) {
    WorkStatus.COMPLETED -> StatusTone.Positive
    WorkStatus.ONGOING -> StatusTone.Info
    WorkStatus.AT_RISK -> StatusTone.Critical
    WorkStatus.UPCOMING -> StatusTone.Neutral
}
