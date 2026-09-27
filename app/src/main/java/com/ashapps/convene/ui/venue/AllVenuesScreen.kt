package com.ashapps.convene.ui.venue

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import com.ashapps.convene.ui.components.ConveneModalBottomSheet
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ashapps.convene.data.model.Venue
import com.ashapps.convene.ui.components.DetailContentScaffold
import com.ashapps.convene.ui.components.aclDimmed
import com.ashapps.convene.ui.hub.HubViewModel
import com.ashapps.convene.ui.hub.VenueCard
import com.ashapps.convene.ui.theme.ConveneSpacing
import java.util.UUID

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AllVenuesScreen(
    venues: List<Venue>,
    onBack: () -> Unit,
    onVenue: (UUID) -> Unit,
    canCreateVenue: Boolean = false,
    viewModel: HubViewModel,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var showCreate by remember { mutableStateOf(false) }
    DetailContentScaffold(
        title = "Hub › Venues",
        onBack = onBack,
        onRefresh = { viewModel.load() },
        refreshing = state.refreshing,
        actions = {
            IconButton(
                onClick = { if (canCreateVenue) showCreate = true },
                enabled = canCreateVenue,
            ) {
                Icon(
                    Icons.Default.Add,
                    contentDescription = "Create venue",
                    modifier = Modifier.aclDimmed(canCreateVenue),
                )
            }
        },
    ) {
        LazyColumn(
            contentPadding = PaddingValues(ConveneSpacing.lg),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            items(venues) { VenueCard(it, Modifier.fillMaxWidth().clickable { onVenue(it.id) }) }
        }
    }
    if (showCreate) {
        ConveneModalBottomSheet(onDismissRequest = { showCreate = false }) {
            VenueFormSheet(
                isSaving = state.saving,
                errorMessage = state.saveError,
                onSave = { draft ->
                    viewModel.createVenue(draft) { showCreate = false }
                },
            )
        }
    }
}
