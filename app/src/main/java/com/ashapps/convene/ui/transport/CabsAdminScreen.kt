@file:OptIn(ExperimentalMaterial3Api::class)

package com.ashapps.convene.ui.transport

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.outlined.LocalTaxi
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import com.ashapps.convene.ui.components.ConveneModalBottomSheet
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
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ashapps.convene.data.model.CabTask
import com.ashapps.convene.data.model.TransportRequestStatus
import com.ashapps.convene.ui.components.ConveneCreateFab
import com.ashapps.convene.ui.components.ConveneRootScaffold
import com.ashapps.convene.ui.components.DeskChromeActions
import com.ashapps.convene.ui.components.DetailHeroCard
import com.ashapps.convene.ui.components.DetailHeroHeader
import com.ashapps.convene.ui.components.DetailMetricRow
import com.ashapps.convene.ui.components.DetailMetricTile
import com.ashapps.convene.ui.components.EmptyState
import com.ashapps.convene.ui.components.EnumFilterChips
import com.ashapps.convene.ui.components.ExpressiveGroupHeader
import com.ashapps.convene.ui.components.SearchField
import com.ashapps.convene.ui.components.StatusTone
import com.ashapps.convene.ui.components.TonalStatusChip
import com.ashapps.convene.ui.components.expressiveGroupShape
import com.ashapps.convene.ui.theme.ConveneSpacing
import java.util.UUID

private val transportStatusOrder = listOf(
    TransportRequestStatus.NEW,
    TransportRequestStatus.ALLOTTED,
    TransportRequestStatus.DONE,
    TransportRequestStatus.CANCELLED,
)

@Composable
fun CabsAdminScreen(
    onTask: (UUID) -> Unit,
    viewModel: TransportViewModel = hiltViewModel(),
    onStaff: (() -> Unit)? = null,
    onAccount: (() -> Unit)? = null,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var filter by remember { mutableStateOf("") }
    var statusFilter by remember { mutableStateOf<TransportRequestStatus?>(null) }
    var showCreate by remember { mutableStateOf(false) }

    val visible = remember(state.tasks, statusFilter, filter) {
        state.tasks.filter {
            (statusFilter == null || it.status == statusFilter) &&
                (
                    filter.isBlank() ||
                        it.title.contains(filter, true) ||
                        it.guestEmail.orEmpty().contains(filter, true) ||
                        it.pickupLocation.name.contains(filter, true) ||
                        it.status.name.contains(filter, true)
                    )
        }
    }
    val groups = remember(visible) {
        transportStatusOrder.mapNotNull { status ->
            val items = visible.filter { it.status == status }
            if (items.isEmpty()) null else status to items
        }
    }
    val newCount = state.tasks.count { it.status == TransportRequestStatus.NEW }
    val allottedCount = state.tasks.count { it.status == TransportRequestStatus.ALLOTTED }
    val doneCount = state.tasks.count { it.status == TransportRequestStatus.DONE }

    ConveneRootScaffold(
        title = "Transport",
        subtitle = "Cab desk",
        actions = { DeskChromeActions(onStaff = onStaff, onAccount = onAccount) },
        floatingActionButton = {
            ConveneCreateFab(
                onClick = { showCreate = true },
                contentDescription = "New cab task",
                icon = Icons.Default.Add,
                enabled = state.canRequest,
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
                        title = "Cab desk",
                        overline = "Transport",
                        status = "${state.tasks.size} requests",
                        statusTone = if (newCount > 0) StatusTone.Attention else StatusTone.Info,
                    )
                    Text(
                        "Queue pickup requests, allot fleet, and close the loop.",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    DetailMetricRow {
                        DetailMetricTile("New", newCount.toString(), StatusTone.Attention)
                        DetailMetricTile("Allotted", allottedCount.toString(), StatusTone.Info)
                        DetailMetricTile("Done", doneCount.toString(), StatusTone.Positive)
                    }
                    state.errorMessage?.let { message ->
                        Text(message, color = MaterialTheme.colorScheme.error)
                    }
                }
            }
            item { SearchField(filter, { filter = it }, "Search guest, title, or pickup") }
            item {
                EnumFilterChips(
                    options = TransportRequestStatus.entries,
                    selected = statusFilter,
                    onSelect = { statusFilter = it },
                    label = { it.name.replace('_', ' ') },
                    includeAll = true,
                )
            }
            groups.forEach { (status, items) ->
                stickyHeader(key = "cab-$status") {
                    ExpressiveGroupHeader(
                        title = status.name.replace('_', ' '),
                        count = items.size,
                        tone = status.tone(),
                    )
                }
                itemsIndexed(items, key = { _, task -> task.id }) { index, task ->
                    CabCard(
                        task = task,
                        shape = expressiveGroupShape(index, items.size),
                        modifier = Modifier.clickable { onTask(task.id) },
                    )
                }
            }
            if (visible.isEmpty() && !state.loading) {
                item {
                    EmptyState(
                        if (filter.isBlank() && statusFilter == null) {
                            "No cab requests yet."
                        } else {
                            "No cab requests match this filter."
                        },
                    )
                }
            }
        }
    }
    if (showCreate && state.canRequest) {
        ConveneModalBottomSheet(onDismissRequest = { showCreate = false }) {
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
fun CabCard(
    task: CabTask,
    modifier: Modifier = Modifier,
    shape: Shape = MaterialTheme.shapes.extraLarge,
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = shape,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        ),
    ) {
        Row(
            Modifier.padding(ConveneSpacing.lg),
            horizontalArrangement = Arrangement.spacedBy(ConveneSpacing.md),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.tertiaryContainer,
                contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
            ) {
                Icon(
                    imageVector = Icons.Outlined.LocalTaxi,
                    contentDescription = null,
                    modifier = Modifier.padding(ConveneSpacing.md),
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top,
                ) {
                    Text(
                        task.title,
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.weight(1f).padding(end = ConveneSpacing.sm),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    TonalStatusChip(task.status.name.replace('_', ' '), task.status.tone())
                }
                Text(
                    task.pickupLocation.name.replace('_', ' '),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary,
                )
                task.guestEmail?.takeIf { it.isNotBlank() }?.let { email ->
                    Text(
                        email,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                task.fleet?.let { fleet ->
                    Text(
                        "${fleet.carModel} · ${fleet.registrationNumber}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
