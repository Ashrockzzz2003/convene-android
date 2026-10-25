@file:OptIn(ExperimentalMaterial3Api::class)

package com.ashapps.convene.ui.status

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import com.ashapps.convene.ui.components.ConveneModalBottomSheet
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
    var editing by remember { mutableStateOf<StatusUpdateEntry?>(null) }
    var categoryFilter by remember { mutableStateOf<StatusCategory?>(null) }
    LaunchedEffect(type, id) { viewModel.load(type, id) }

    val visible = state.entries.filter { categoryFilter == null || it.category == categoryFilter }

    ConveneDetailScaffold(
        title = "Ops › Status",
        onBack = onBack,
        subtitle = type.replace('_', ' ').lowercase().replaceFirstChar(Char::uppercase),
        onRefresh = { viewModel.refresh() },
        refreshing = state.loading,
        floatingActionButton = {
            ConveneCreateFab(
                onClick = { showAdd = true },
                contentDescription = "Add status",
                icon = Icons.Default.Add,
                enabled = state.canWrite,
            )
        },
    ) { padding ->
        LazyColumn(
            Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(
                start = ConveneSpacing.lg,
                end = ConveneSpacing.lg,
                top = ConveneSpacing.md,
                bottom = 88.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(ConveneSpacing.sm),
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
                    onEdit = if (viewModel.canEdit(entry)) {
                        { editing = entry }
                    } else {
                        null
                    },
                    onDelete = if (state.canWrite && entry.source == StatusSource.MANUAL) {
                        { viewModel.delete(entry) }
                    } else {
                        null
                    },
                )
            }
            if (visible.isEmpty() && !state.loading) {
                item {
                    EmptyState(
                        if (state.canWrite) {
                            "No status updates yet. Tap + to post one."
                        } else {
                            "No status updates yet."
                        },
                    )
                }
            }
        }
    }

    if (showAdd && state.canWrite) {
        ConveneModalBottomSheet(onDismissRequest = { showAdd = false }) {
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

    editing?.let { entry ->
        ConveneModalBottomSheet(onDismissRequest = { editing = null }) {
            var message by remember(entry.id) { mutableStateOf(entry.message) }
            var category by remember(entry.id) { mutableStateOf(entry.category) }
            FormSheetColumn {
                Text("Edit status update", style = MaterialTheme.typography.headlineSmall)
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
                        viewModel.update(entry, message, category)
                        editing = null
                    },
                    enabled = message.isNotBlank(),
                    modifier = Modifier.fillMaxWidth(),
                ) { Text("Save") }
                TextButton({ editing = null }, Modifier.fillMaxWidth()) { Text("Cancel") }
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
    onEdit: (() -> Unit)?,
    onDelete: (() -> Unit)?,
) {
    val tone = entry.category.tone()
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min),
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.fillMaxHeight(),
        ) {
            Box(
                Modifier
                    .padding(top = 12.dp)
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(
                        if (isLatest) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.outlineVariant,
                    ),
            )
            if (showConnector) {
                Box(
                    Modifier
                        .padding(top = 4.dp)
                        .width(2.dp)
                        .weight(1f)
                        .background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
                )
            }
        }
        Spacer(Modifier.width(ConveneSpacing.md))
        Surface(
            modifier = Modifier.weight(1f),
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
        ) {
            Column(
                Modifier.padding(horizontal = ConveneSpacing.md, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TonalStatusChip(
                        entry.category.name.lowercase().replaceFirstChar(Char::uppercase),
                        tone,
                    )
                    Text(
                        formatDayTime(entry.createdAt),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Text(entry.message, style = MaterialTheme.typography.bodyMedium)
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        buildString {
                            append(entry.authorName ?: "Convene")
                            entry.authorEmail?.takeIf { it.isNotBlank() }?.let { append(" · $it") }
                            if (entry.source == StatusSource.AI_GENERATED) append(" · AI")
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(ConveneSpacing.md)) {
                        onEdit?.let { edit ->
                            Text(
                                "Edit",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier
                                    .clickable(onClick = edit)
                                    .padding(vertical = 2.dp),
                            )
                        }
                        onDelete?.let { delete ->
                            Text(
                                "Delete",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.error,
                                modifier = Modifier
                                    .clickable(onClick = delete)
                                    .padding(vertical = 2.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun StatusCategory.tone(): StatusTone = when (this) {
    StatusCategory.INFO -> StatusTone.Info
    StatusCategory.WARNING -> StatusTone.Attention
    StatusCategory.BLOCKER -> StatusTone.Critical
    StatusCategory.FINANCE -> StatusTone.Attention
    StatusCategory.ACCOMMODATION -> StatusTone.Info
    StatusCategory.TRANSPORT -> StatusTone.Info
}
