@file:OptIn(ExperimentalMaterial3Api::class)

package com.ashapps.convene.ui.status

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ashapps.convene.data.model.StatusCategory
import com.ashapps.convene.data.model.StatusSource
import com.ashapps.convene.data.model.StatusUpdateEntry
import com.ashapps.convene.ui.components.ChoiceChips
import com.ashapps.convene.ui.components.ConveneCreateFab
import com.ashapps.convene.ui.components.ConveneDetailScaffold
import com.ashapps.convene.ui.components.DetailHeroCard
import com.ashapps.convene.ui.components.DetailHeroHeader
import com.ashapps.convene.ui.components.DetailMetricRow
import com.ashapps.convene.ui.components.DetailMetricTile
import com.ashapps.convene.ui.components.DetailSectionLabel
import com.ashapps.convene.ui.components.EmptyState
import com.ashapps.convene.ui.components.EnumFilterChips
import com.ashapps.convene.ui.components.FormSheetColumn
import com.ashapps.convene.ui.components.StatusTone
import com.ashapps.convene.ui.components.TonalStatusChip
import com.ashapps.convene.ui.theme.ConveneSpacing
import com.ashapps.convene.ui.util.formatDayTime

@Composable
fun StatusTimelineEditorScreen(
    type: String,
    id: String,
    onBack: () -> Unit,
    viewModel: StatusTimelineViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var showAdd by remember { mutableStateOf(false) }
    var categoryFilter by remember { mutableStateOf<StatusCategory?>(null) }
    LaunchedEffect(type, id) { viewModel.load(type, id) }

    val visible = state.entries.filter { categoryFilter == null || it.category == categoryFilter }
    val blocked = state.entries.count { it.category == StatusCategory.BLOCKED }
    val warnings = state.entries.count { it.category == StatusCategory.WARNING }
    val latestTone = when {
        blocked > 0 -> StatusTone.Critical
        warnings > 0 -> StatusTone.Attention
        state.entries.any { it.category == StatusCategory.COMPLETED } -> StatusTone.Positive
        else -> StatusTone.Info
    }

    ConveneDetailScaffold(
        title = "Ops › Status",
        onBack = onBack,
        subtitle = type.replace('_', ' ').lowercase().replaceFirstChar(Char::uppercase),
        floatingActionButton = {
            ConveneCreateFab(
                onClick = { showAdd = true },
                contentDescription = "Add status",
                icon = Icons.Default.Add,
            )
        },
    ) { padding ->
        LazyColumn(
            Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(ConveneSpacing.lg),
            verticalArrangement = Arrangement.spacedBy(ConveneSpacing.md),
        ) {
            item {
                DetailHeroCard {
                    DetailHeroHeader(
                        title = "Status updates",
                        overline = "Timeline",
                        status = if (blocked > 0) "Blocked" else "${state.entries.size} updates",
                        statusTone = latestTone,
                    )
                    Text(
                        "Notes and progress for this target.",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            item {
                DetailMetricRow {
                    DetailMetricTile("Updates", state.entries.size.toString(), StatusTone.Info)
                    DetailMetricTile("Warnings", warnings.toString(), StatusTone.Attention)
                    DetailMetricTile("Blocked", blocked.toString(), StatusTone.Critical)
                }
            }
            item {
                EnumFilterChips(
                    options = StatusCategory.entries,
                    selected = categoryFilter,
                    onSelect = { categoryFilter = it },
                    label = { it.name.lowercase().replaceFirstChar(Char::uppercase) },
                )
            }
            item { DetailSectionLabel("Activity · ${visible.size}") }
            itemsIndexed(visible, key = { _, entry -> entry.id }) { index, entry ->
                StatusTimelineCard(
                    entry = entry,
                    isLatest = index == 0,
                    showConnector = index != visible.lastIndex,
                    onDelete = if (entry.source == StatusSource.MANUAL) {
                        { viewModel.delete(entry) }
                    } else {
                        null
                    },
                )
            }
            if (visible.isEmpty() && !state.loading) {
                item { EmptyState("No status updates yet. Tap + to post one.") }
            }
        }
    }

    if (showAdd) {
        ModalBottomSheet(onDismissRequest = { showAdd = false }) {
            var message by remember { mutableStateOf("") }
            var category by remember { mutableStateOf(StatusCategory.INFO) }
            FormSheetColumn {
                Text("New status update", style = MaterialTheme.typography.headlineSmall)
                OutlinedTextField(
                    message,
                    { message = it },
                    Modifier.fillMaxWidth(),
                    label = { Text("Message") },
                    minLines = 3,
                )
                Text("Category", style = MaterialTheme.typography.labelLarge)
                ChoiceChips(
                    options = StatusCategory.entries,
                    selected = category,
                    onSelect = { category = it },
                    label = { it.name.lowercase().replaceFirstChar(Char::uppercase) },
                )
                Button(
                    {
                        viewModel.create(message, category)
                        showAdd = false
                    },
                    enabled = message.isNotBlank(),
                    modifier = Modifier.fillMaxWidth(),
                ) { Text("Post update") }
                TextButton({ showAdd = false }, Modifier.fillMaxWidth()) { Text("Cancel") }
                Spacer(Modifier.height(20.dp))
            }
        }
    }
}

@Composable
private fun StatusTimelineCard(
    entry: StatusUpdateEntry,
    isLatest: Boolean,
    showConnector: Boolean,
    onDelete: (() -> Unit)?,
) {
    val tone = entry.category.tone()
    Row(Modifier.fillMaxWidth()) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                Modifier
                    .size(14.dp)
                    .clip(CircleShape)
                    .background(
                        if (isLatest) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.secondaryContainer,
                    ),
            )
            if (showConnector) {
                Box(
                    Modifier
                        .width(2.dp)
                        .height(72.dp)
                        .background(MaterialTheme.colorScheme.outlineVariant),
                )
            }
        }
        Spacer(Modifier.width(ConveneSpacing.md))
        Surface(
            modifier = Modifier
                .weight(1f)
                .padding(bottom = ConveneSpacing.sm),
            shape = MaterialTheme.shapes.extraLarge,
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
        ) {
            Column(
                Modifier.padding(ConveneSpacing.lg),
                verticalArrangement = Arrangement.spacedBy(ConveneSpacing.sm),
            ) {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TonalStatusChip(entry.category.name.lowercase().replaceFirstChar(Char::uppercase), tone)
                    Text(
                        formatDayTime(entry.createdAt),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Text(entry.message, style = MaterialTheme.typography.bodyLarge)
                Text(
                    buildString {
                        append(entry.authorName ?: "Convene")
                        if (entry.source == StatusSource.AI_GENERATED) append(" · AI")
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                onDelete?.let {
                    TextButton(onClick = it) {
                        Text("Delete", color = MaterialTheme.colorScheme.error)
                    }
                }
            }
        }
    }
}

private fun StatusCategory.tone(): StatusTone = when (this) {
    StatusCategory.INFO -> StatusTone.Info
    StatusCategory.WARNING -> StatusTone.Attention
    StatusCategory.BLOCKED -> StatusTone.Critical
    StatusCategory.COMPLETED -> StatusTone.Positive
}
