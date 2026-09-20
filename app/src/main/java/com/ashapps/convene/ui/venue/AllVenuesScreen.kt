@file:OptIn(ExperimentalMaterial3Api::class)

package com.ashapps.convene.ui.venue

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.ashapps.convene.data.model.Venue
import com.ashapps.convene.ui.components.DetailContentScaffold
import com.ashapps.convene.ui.hub.VenueCard
import com.ashapps.convene.ui.theme.ConveneSpacing
import java.util.UUID

@Composable
fun AllVenuesScreen(venues: List<Venue>, onBack: () -> Unit, onVenue: (UUID) -> Unit) {
    DetailContentScaffold("Hub › Venues", onBack) {
        LazyColumn(
            contentPadding = PaddingValues(ConveneSpacing.lg),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            items(venues) { VenueCard(it, Modifier.fillMaxWidth().clickable { onVenue(it.id) }) }
        }
    }
}
