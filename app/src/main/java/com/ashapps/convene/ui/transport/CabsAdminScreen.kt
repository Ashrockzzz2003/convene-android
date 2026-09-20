@file:OptIn(ExperimentalMaterial3Api::class)

package com.ashapps.convene.ui.transport

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ashapps.convene.data.model.CabTask
import com.ashapps.convene.data.model.TransportRequestStatus
import com.ashapps.convene.ui.components.ConveneCreateFab
import com.ashapps.convene.ui.components.ConveneRootScaffold
import com.ashapps.convene.ui.components.EmptyState
import com.ashapps.convene.ui.components.EnumFilterChips
import com.ashapps.convene.ui.components.SearchField
import com.ashapps.convene.ui.components.TonalStatusChip
import com.ashapps.convene.ui.theme.ConveneSpacing
import java.util.UUID

@Composable
fun CabsAdminScreen(onTask: (UUID) -> Unit, viewModel: TransportViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var filter by remember { mutableStateOf("") }
    var statusFilter by remember { mutableStateOf<TransportRequestStatus?>(null) }
    var showCreate by remember { mutableStateOf(false) }
    val visible = state.tasks.filter {
        (statusFilter == null || it.status == statusFilter) &&
            (
                filter.isBlank() ||
                    it.title.contains(filter, true) ||
                    it.guestEmail.orEmpty().contains(filter, true) ||
                    it.status.name.contains(filter, true)
                )
    }
    ConveneRootScaffold(
        title = "Transport",
        subtitle = "Cab tasks",
        floatingActionButton = {
            if (state.canRequest) {
                ConveneCreateFab(
                    onClick = { showCreate = true },
                    contentDescription = "New cab task",
                    icon = Icons.Default.Add,
                )
            }
        },
    ) { padding ->
        LazyColumn(
            Modifier.padding(padding),
            contentPadding = PaddingValues(ConveneSpacing.lg),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            state.errorMessage?.let { message ->
                item {
                    Text(message, color = MaterialTheme.colorScheme.error)
                }
            }
            item { SearchField(filter, { filter = it }, "Filter cabs") }
            item {
                EnumFilterChips(
                    options = TransportRequestStatus.entries,
                    selected = statusFilter,
                    onSelect = { statusFilter = it },
                    label = { it.name },
                    includeAll = true,
                )
            }
            items(visible, key = { it.id }) { task -> CabCard(task, Modifier.clickable { onTask(task.id) }) }
            if (visible.isEmpty() && !state.loading) {
                item { EmptyState("No cab requests match this filter.") }
            }
        }
    }
    if (showCreate && state.canRequest) ModalBottomSheet(onDismissRequest = { showCreate = false }) {
        CreateCabTaskSheet(
            onSubmit = { viewModel.create(it); showCreate = false },
            onCreateAndAllot = { draft, fleet ->
                if (state.canAllot) {
                    viewModel.createAndAllot(draft, fleet)
                } else {
                    viewModel.create(draft)
                }
                showCreate = false
            },
        )
    }
    state.provisionalPassword?.let { password ->
        AlertDialog(
            onDismissRequest = viewModel::dismissProvisionalPassword,
            title = { Text("Guest account created") },
            text = {
                Text(
                    "Share this one-time password with the guest — it won’t be shown again.\n\n$password",
                )
            },
            confirmButton = {
                TextButton(onClick = viewModel::dismissProvisionalPassword) { Text("Got it") }
            },
        )
    }
}

@Composable
fun CabCard(task: CabTask, modifier: Modifier = Modifier) {
    Card(
        modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.extraLarge,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        ),
    ) {
        Column(Modifier.padding(ConveneSpacing.lg), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(task.title, style = MaterialTheme.typography.titleMedium)
                TonalStatusChip(task.status.name, task.status.tone())
            }
            task.guestEmail?.takeIf { it.isNotBlank() }?.let {
                Text(it, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Text(
                task.pickupLocation.name.replace('_', ' '),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary,
            )
            task.fleet?.let {
                Text(
                    "${it.carModel} · ${it.registrationNumber}",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
