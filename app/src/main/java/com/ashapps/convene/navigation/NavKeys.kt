package com.ashapps.convene.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.CurrencyRupee
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Hotel
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

enum class MainTab(
    val title: String,
    val icon: ImageVector,
) {
    Hub("Hub", Icons.Filled.GridView),
    Transport("Transport", Icons.Filled.DirectionsCar),
    Stay("Stay", Icons.Filled.Hotel),
    Finance("Finance", Icons.Filled.CurrencyRupee),
    PR("PR", Icons.Filled.Campaign),
}

@Serializable
data object HubHome : NavKey

@Serializable
data object TransportHome : NavKey

@Serializable
data object StayHome : NavKey

@Serializable
data object FinanceHome : NavKey

@Serializable
data object PrHome : NavKey

@Serializable data object StaffDirectory : NavKey
@Serializable data object AllVenues : NavKey
@Serializable data object AllEvents : NavKey
@Serializable data class VenueDetail(val id: String) : NavKey
@Serializable data class EventDetail(val id: String) : NavKey
@Serializable data class EventEntries(val id: String) : NavKey
@Serializable data class TransportDetail(val id: String) : NavKey
@Serializable data class PoolDetail(val id: String) : NavKey
@Serializable data class RoomDetail(val poolId: String, val roomId: String) : NavKey
@Serializable data class ProcurementDetail(val id: String) : NavKey
@Serializable data class BillDetail(val id: String) : NavKey
@Serializable data class PosterDetail(val id: String) : NavKey
@Serializable data class VenuePosters(val venueId: String) : NavKey
@Serializable data class EventPosters(val eventId: String) : NavKey
@Serializable data class ProposePoster(val venueId: String? = null, val eventId: String? = null) : NavKey
@Serializable data class StatusTimeline(val type: String, val id: String) : NavKey
@Serializable data class NotifyTarget(val type: String, val id: String) : NavKey
@Serializable data class StaffAssignments(val type: String, val id: String) : NavKey
