package com.ashapps.convene.ui.staff

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ashapps.convene.data.model.WorkStatus
import com.ashapps.convene.ui.components.ConveneDetailScaffold
import com.ashapps.convene.ui.components.ConveneRootScaffold
import com.ashapps.convene.ui.components.DeskChromeActions
import com.ashapps.convene.ui.components.EmptyState
import com.ashapps.convene.ui.components.EnumFilterChips
import com.ashapps.convene.ui.components.SearchField
import com.ashapps.convene.ui.components.StatusTone
import com.ashapps.convene.ui.components.TonalStatusChip
import com.ashapps.convene.ui.theme.ConveneSpacing
import java.util.UUID

@Composable
fun MyWorkScreen(
    onBack: (() -> Unit)? = null,
    onAccount: (() -> Unit)? = null,
    onWorkItem: (UUID) -> Unit = {},
    onPeople: (() -> Unit)? = null,
    viewModel: MyWorkViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var statusFilter by remember { mutableStateOf<WorkStatus?>(null) }
    var query by remember { mutableStateOf("") }
    val visible = state.items.filter { statusFilter == null || it.status == statusFilter }
        .filter {
            val needle = query.trim()
            needle.isBlank() ||
                it.title.contains(needle, true) ||
                it.description.orEmpty().contains(needle, true) ||
                it.targetType.contains(needle, true)
        }

    val body: @Composable (PaddingValues) -> Unit = { padding ->
        LazyColumn(
            Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(ConveneSpacing.lg),
            verticalArrangement = Arrangement.spacedBy(ConveneSpacing.md),
        ) {
            state.errorMessage?.let { item { Text(it, color = MaterialTheme.colorScheme.error) } }
            item { SearchField(query, { query = it }, "Search your work") }
            item {
                EnumFilterChips(
                    options = WorkStatus.entries,
                    selected = statusFilter,
                    onSelect = { statusFilter = it },
                    label = { it.name.replace('_', ' ') },
                )
            }
            items(visible, key = { it.id }) { item ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onWorkItem(item.id) },
                    shape = MaterialTheme.shapes.extraLarge,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
                ) {
                    Column(
                        Modifier.padding(ConveneSpacing.lg),
                        verticalArrangement = Arrangement.spacedBy(ConveneSpacing.xs),
                    ) {
                        Text(item.title, style = MaterialTheme.typography.titleMedium)
                        Text(
                            item.targetType.replace('_', ' '),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        item.description?.takeIf { it.isNotBlank() }?.let {
                            Text(it, style = MaterialTheme.typography.bodyMedium)
                        }
                        TonalStatusChip(
                            item.status.name.replace('_', ' '),
                            item.status.tone(),
                        )
                    }
                }
            }
            if (visible.isEmpty() && !state.loading) {
                item { EmptyState("No assignments on you right now.") }
            }
        }
    }
    if (onBack != null) {
        ConveneDetailScaffold(
            title = "Your work",
            onBack = onBack,
            subtitle = "Assignments on your desks",
            onRefresh = viewModel::refresh,
            refreshing = state.loading,
            content = body,
        )
    } else {
        ConveneRootScaffold(
            title = "Work",
            subtitle = "Your work",
            onRefresh = viewModel::refresh,
            refreshing = state.loading,
            actions = { DeskChromeActions(onStaff = onPeople, onAccount = onAccount) },
            content = body,
        )
    }
}
