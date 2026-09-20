@file:OptIn(ExperimentalMaterial3Api::class)

package com.ashapps.convene.ui.posters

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
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ashapps.convene.data.model.Poster
import com.ashapps.convene.data.model.PosterStatus
import com.ashapps.convene.data.model.PosterType
import com.ashapps.convene.ui.components.ConveneCreateFab
import com.ashapps.convene.ui.components.ConveneRootScaffold
import com.ashapps.convene.ui.components.EmptyState
import com.ashapps.convene.ui.components.EnumFilterChips
import com.ashapps.convene.ui.components.StatusTone
import com.ashapps.convene.ui.components.TonalStatusChip
import com.ashapps.convene.ui.theme.ConveneSpacing
import com.ashapps.convene.ui.util.formatDay
import java.util.UUID

@Composable
fun PosterListScreen(onPoster: (UUID) -> Unit, viewModel: PostersViewModel = hiltViewModel()) {
    val posters by viewModel.posters.collectAsStateWithLifecycle()
    var showForm by remember { mutableStateOf(false) }
    var statusFilter by remember { mutableStateOf<PosterStatus?>(null) }
    var typeFilter by remember { mutableStateOf<PosterType?>(null) }
    val visible = posters.filter {
        (statusFilter == null || it.status == statusFilter) &&
            (typeFilter == null || it.posterType == typeFilter)
    }
    ConveneRootScaffold(
        title = "PR",
        subtitle = "Posters",
        floatingActionButton = {
            ConveneCreateFab(
                onClick = { showForm = true },
                contentDescription = "New poster",
                icon = Icons.Default.Add,
            )
        },
    ) { padding ->
        LazyColumn(
            Modifier.padding(padding),
            contentPadding = PaddingValues(ConveneSpacing.lg),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item {
                EnumFilterChips(
                    options = PosterStatus.entries,
                    selected = statusFilter,
                    onSelect = { statusFilter = it },
                    label = { it.name.replace('_', ' ') },
                    includeAll = true,
                )
            }
            item {
                EnumFilterChips(
                    options = PosterType.entries,
                    selected = typeFilter,
                    onSelect = { typeFilter = it },
                    label = { it.name.replace('_', ' ') },
                    includeAll = true,
                    allLabel = "Any type",
                )
            }
            items(visible, key = { it.id }) { poster ->
                PosterCard(poster, Modifier.clickable { onPoster(poster.id) })
            }
            if (visible.isEmpty()) item { EmptyState("No poster requests yet.") }
        }
    }
    if (showForm) ModalBottomSheet(onDismissRequest = { showForm = false }) {
        PosterFormSheet { viewModel.create(it); showForm = false }
    }
}

@Composable
fun PosterCard(poster: Poster, modifier: Modifier = Modifier) {
    val tone = when (poster.status) {
        PosterStatus.APPROVED -> StatusTone.Positive
        PosterStatus.IN_REVIEW -> StatusTone.Attention
        PosterStatus.REJECTED, PosterStatus.CANCELLED -> StatusTone.Critical
        PosterStatus.DRAFT -> StatusTone.Neutral
    }
    Card(
        modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.extraLarge,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
    ) {
        Column(Modifier.padding(ConveneSpacing.lg), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(poster.title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                TonalStatusChip(poster.status.name.replace('_', ' '), tone)
            }
            Text(poster.venueName, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(
                    "${poster.posterType.name.replace('_', ' ')} · v${poster.version}",
                    color = MaterialTheme.colorScheme.primary,
                )
                poster.dueAt?.let {
                    Text(
                        if (poster.isOverdue) "Overdue" else "Due ${formatDay(it)}",
                        color = if (poster.isOverdue) MaterialTheme.colorScheme.error
                        else MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.labelMedium,
                    )
                }
            }
            poster.assignedDesigner?.let {
                Text("Designer · $it", style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}
