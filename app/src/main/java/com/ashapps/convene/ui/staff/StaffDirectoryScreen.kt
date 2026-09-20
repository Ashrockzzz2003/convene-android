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
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ashapps.convene.data.model.StaffCategory
import com.ashapps.convene.data.model.StaffMember
import com.ashapps.convene.ui.components.ConveneCreateFab
import com.ashapps.convene.ui.components.ConveneDetailScaffold
import com.ashapps.convene.ui.components.DetailHeroCard
import com.ashapps.convene.ui.components.DetailHeroHeader
import com.ashapps.convene.ui.components.EmptyState
import com.ashapps.convene.ui.components.EnumFilterChips
import com.ashapps.convene.ui.components.InitialsAvatar
import com.ashapps.convene.ui.components.SearchField
import com.ashapps.convene.ui.components.StatusTone
import com.ashapps.convene.ui.components.TonalStatusChip
import com.ashapps.convene.ui.theme.ConveneSpacing

@Composable
fun StaffDirectoryScreen(onBack: () -> Unit, viewModel: StaffViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var editing by remember { mutableStateOf<StaffMember?>(null) }
    var showEditor by remember { mutableStateOf(false) }
    var categoryFilter by remember { mutableStateOf<StaffCategory?>(null) }
    val visible = state.members.filter { categoryFilter == null || it.category == categoryFilter }

    ConveneDetailScaffold(
        title = "Hub › Staff",
        onBack = onBack,
        subtitle = "Directory",
        floatingActionButton = {
            ConveneCreateFab(
                onClick = {
                    editing = null
                    showEditor = true
                },
                contentDescription = "Add staff",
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
                        title = "Staff directory",
                        overline = "People",
                        status = "${state.members.size} people",
                        statusTone = StatusTone.Info,
                    )
                    Text(
                        "Everyone available for ops assignments.",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            item { SearchField(state.query, viewModel::search, "Search staff") }
            item {
                EnumFilterChips(
                    options = StaffCategory.entries,
                    selected = categoryFilter,
                    onSelect = { categoryFilter = it },
                    label = { it.name.replace('_', ' ').lowercase().replaceFirstChar(Char::uppercase) },
                )
            }
            items(visible, key = { it.id }) { member ->
                StaffMemberCard(
                    member = member,
                    modifier = Modifier.clickable {
                        editing = member
                        showEditor = true
                    },
                )
            }
            if (visible.isEmpty() && !state.loading) {
                item { EmptyState("No staff members match this search.") }
            }
        }
    }
    if (showEditor) {
        ModalBottomSheet(onDismissRequest = { showEditor = false }) {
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
            )
        }
    }
}

@Composable
private fun StaffMemberCard(member: StaffMember, modifier: Modifier = Modifier) {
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
            InitialsAvatar(member.name)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(member.name, style = MaterialTheme.typography.titleMedium)
                Text(member.email, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            TonalStatusChip(
                member.category.name.replace('_', ' ').lowercase().replaceFirstChar(Char::uppercase),
                StatusTone.Neutral,
            )
        }
    }
}
