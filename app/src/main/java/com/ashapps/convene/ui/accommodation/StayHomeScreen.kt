@file:OptIn(ExperimentalMaterial3Api::class)

package com.ashapps.convene.ui.accommodation

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.outlined.FilterList
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ashapps.convene.data.model.AccommodationPool
import com.ashapps.convene.data.model.AccommodationPoolStatus
import com.ashapps.convene.data.model.AccommodationRoom
import com.ashapps.convene.data.model.AccommodationRoomDraft
import com.ashapps.convene.data.model.AccommodationRoomGender
import com.ashapps.convene.data.model.AccommodationRoomType
import com.ashapps.convene.data.model.RoomAllotment
import com.ashapps.convene.ui.components.ConveneCreateFab
import com.ashapps.convene.ui.components.ConveneModalBottomSheet
import com.ashapps.convene.ui.components.ConveneRootScaffold
import com.ashapps.convene.ui.components.DeskChromeActions
import com.ashapps.convene.ui.components.EmptyState
import com.ashapps.convene.ui.components.EnumFilterChips
import com.ashapps.convene.ui.components.FormSheetColumn
import com.ashapps.convene.ui.components.SearchField
import com.ashapps.convene.ui.components.StatusTone
import com.ashapps.convene.ui.components.TonalStatusChip
import com.ashapps.convene.ui.components.expressiveGroupShape
import com.ashapps.convene.ui.theme.ConveneSpacing
import com.ashapps.convene.ui.util.formatDay
import java.util.UUID

data class StayRoomFilters(
    val poolId: UUID? = null,
    val gender: AccommodationRoomGender? = null,
    val sharing: Boolean? = null,
    val ac: Boolean? = null,
    val openOnly: Boolean? = null,
) {
    val activeCount get() = listOf(poolId, gender, sharing, ac, openOnly).count { it != null }
    val isActive get() = activeCount > 0
}

data class StayPoolRoom(
    val pool: AccommodationPool,
    val room: AccommodationRoom,
)

@Composable
fun StayHomeScreen(
    onPool: (UUID) -> Unit,
    onRoom: (poolId: UUID, roomId: UUID) -> Unit,
    viewModel: StayViewModel = hiltViewModel(),
    onStaff: (() -> Unit)? = null,
    onAccount: (() -> Unit)? = null,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var query by remember { mutableStateOf("") }
    var filters by remember { mutableStateOf(StayRoomFilters()) }
    var createPool by remember { mutableStateOf(false) }
    var addRoomForPoolId by remember { mutableStateOf<UUID?>(null) }
    var showAddRoom by remember { mutableStateOf(false) }
    var showFilters by remember { mutableStateOf(false) }
    var collapsedPools by remember { mutableStateOf(emptySet<UUID>()) }

    val allRooms = remember(state.pools) { flattenPoolRooms(state.pools) }
    val visibleRooms = remember(allRooms, filters, query) {
        sortPoolRooms(filterPoolRooms(allRooms, filters, query))
    }
    val roomGroups = remember(visibleRooms) { groupPoolRooms(visibleRooms) }
    val emptyPools = remember(state.pools) { state.pools.filter { it.rooms.isEmpty() } }
    val openBeds = state.pools.sumOf { (it.capacity - it.allottedCount).coerceAtLeast(0) }
    val filtering = filters.isActive || query.isNotBlank()
    val filterChips = remember(filters, state.pools) { stayFilterChips(filters, state.pools) }

    ConveneRootScaffold(
        title = "Stay",
        subtitle = stayDeskSubtitle(openBeds, allRooms.size, state.pools.size),
        onRefresh = { viewModel.refresh() },
        refreshing = state.loading,
        actions = { DeskChromeActions(onStaff = onStaff, onAccount = onAccount) },
        floatingActionButton = {
            if (state.pools.isNotEmpty()) {
                ConveneCreateFab(
                    onClick = {
                        addRoomForPoolId = filters.poolId
                        showAddRoom = true
                    },
                    contentDescription = "Add room",
                    icon = Icons.Default.Add,
                )
            }
        },
    ) { padding ->
        LazyColumn(
            Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(ConveneSpacing.lg),
            verticalArrangement = Arrangement.spacedBy(ConveneSpacing.sm),
        ) {
            state.errorMessage?.let { message ->
                item {
                    Text(message, color = MaterialTheme.colorScheme.error)
                }
            }
            if (state.pools.isNotEmpty()) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(ConveneSpacing.sm)) {
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(ConveneSpacing.sm),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            SearchField(
                                query,
                                { query = it },
                                "Search by room, guest, or pool…",
                                modifier = Modifier.weight(1f),
                            )
                            FilterChip(
                                selected = filters.isActive,
                                onClick = { showFilters = true },
                                label = {
                                    Text(
                                        if (filters.isActive) "Filters · ${filters.activeCount}" else "Filters",
                                    )
                                },
                                leadingIcon = {
                                    Icon(Icons.Outlined.FilterList, contentDescription = null)
                                },
                            )
                        }
                        if (filterChips.isNotEmpty()) {
                            Row(
                                Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(ConveneSpacing.sm),
                            ) {
                                filterChips.forEach { chip ->
                                    InputChip(
                                        selected = true,
                                        onClick = { filters = chip.clear(filters) },
                                        label = { Text(chip.label) },
                                        trailingIcon = {
                                            Icon(
                                                Icons.Default.Close,
                                                contentDescription = "Remove ${chip.label}",
                                            )
                                        },
                                    )
                                }
                            }
                        }
                        TextButton(onClick = { createPool = true }) { Text("New pool") }
                    }
                }
            }
            if (state.pools.isEmpty() && !state.loading) {
                item {
                    EmptyState("No pools yet. Add a hostel or guest house, then its rooms.")
                    TextButton(onClick = { createPool = true }) { Text("New pool") }
                }
            } else if (allRooms.isEmpty() && !state.loading) {
                item {
                    EmptyState("No rooms yet. Add a room to one of your pools.")
                    TextButton(
                        onClick = {
                            addRoomForPoolId = filters.poolId
                            showAddRoom = true
                        },
                    ) { Text("Add room") }
                }
            } else if (visibleRooms.isEmpty()) {
                item {
                    EmptyState("No matches. Try another search or clear filters.")
                    TextButton(
                        onClick = {
                            query = ""
                            filters = StayRoomFilters()
                        },
                    ) { Text("Clear") }
                }
            } else {
                item {
                    Text(
                        if (filtering) "Rooms · ${visibleRooms.size}" else "Rooms · ${allRooms.size}",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                roomGroups.forEach { group ->
                    val expanded = group.pool.id !in collapsedPools
                    item(key = "pool-${group.pool.id}") {
                        StayPoolHeader(
                            pool = group.pool,
                            roomCount = group.rooms.size,
                            openSpots = group.rooms.sumOf { it.availableBeds },
                            expanded = expanded,
                            onToggle = {
                                collapsedPools = if (expanded) {
                                    collapsedPools + group.pool.id
                                } else {
                                    collapsedPools - group.pool.id
                                }
                            },
                            onViewPool = { onPool(group.pool.id) },
                            onAddRoom = {
                                addRoomForPoolId = group.pool.id
                                showAddRoom = true
                            },
                        )
                    }
                    if (expanded) {
                        itemsIndexed(group.rooms, key = { _, room -> room.id }) { index, room ->
                            StayRoomCard(
                                room = room,
                                shape = expressiveGroupShape(index, group.rooms.size),
                                modifier = Modifier.clickable { onRoom(group.pool.id, room.id) },
                            )
                        }
                    }
                }
            }
            if (allRooms.isNotEmpty() && emptyPools.isNotEmpty()) {
                item {
                    EmptyPoolsFootnote(pools = emptyPools, onPool = onPool)
                }
            }
        }
    }
    if (showFilters) {
        ConveneModalBottomSheet(onDismissRequest = { showFilters = false }) {
            StayRoomFiltersSheet(
                pools = state.pools,
                filters = filters,
                onChange = { filters = it },
                onDone = { showFilters = false },
            )
        }
    }
    if (createPool) {
        ConveneModalBottomSheet(onDismissRequest = { createPool = false }) {
            CreatePoolSheet { draft ->
                viewModel.createPool(draft)
                createPool = false
            }
        }
    }
    if (showAddRoom) {
        ConveneModalBottomSheet(
            onDismissRequest = {
                showAddRoom = false
                addRoomForPoolId = null
            },
        ) {
            AddRoomFromHomeSheet(
                pools = state.pools,
                initialPoolId = addRoomForPoolId ?: filters.poolId,
                onSave = { poolId, draft ->
                    viewModel.saveRoomDraft(poolId, draft)
                    showAddRoom = false
                    addRoomForPoolId = null
                },
            )
        }
    }
}

@Composable
private fun AddRoomFromHomeSheet(
    pools: List<AccommodationPool>,
    initialPoolId: UUID?,
    onSave: (UUID, AccommodationRoomDraft) -> Unit,
) {
    var poolId by remember { mutableStateOf(initialPoolId ?: pools.singleOrNull()?.id) }
    AccommodationRoomFormSheet(
        title = "Add room",
        submitLabel = "Create room",
        canSubmit = poolId != null,
        header = {
            if (pools.size > 1) {
                Text("Pool", style = MaterialTheme.typography.labelLarge)
                EnumFilterChips(
                    options = pools,
                    selected = pools.firstOrNull { it.id == poolId },
                    onSelect = { poolId = it?.id },
                    label = { poolDisplayName(it.name) },
                    includeAll = false,
                )
            }
        },
    ) { draft ->
        poolId?.let { onSave(it, draft) }
    }
}

@Composable
private fun StayRoomFiltersSheet(
    pools: List<AccommodationPool>,
    filters: StayRoomFilters,
    onChange: (StayRoomFilters) -> Unit,
    onDone: () -> Unit,
) {
    FormSheetColumn {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("Filters", style = MaterialTheme.typography.headlineSmall)
            TextButton(onClick = { onChange(StayRoomFilters()) }) { Text("Clear") }
        }
        if (pools.size > 1) {
            FilterCategory("Pool") {
                EnumFilterChips(
                    options = pools,
                    selected = pools.firstOrNull { it.id == filters.poolId },
                    onSelect = { pool ->
                        onChange(filters.copy(poolId = if (pool?.id == filters.poolId) null else pool?.id))
                    },
                    label = { poolDisplayName(it.name) },
                    includeAll = false,
                )
            }
        }
        FilterCategory("Gender") {
            EnumFilterChips(
                options = AccommodationRoomGender.entries,
                selected = filters.gender,
                onSelect = { gender ->
                    onChange(filters.copy(gender = if (gender == filters.gender) null else gender))
                },
                label = { roomGenderLabel(it) },
                includeAll = false,
            )
        }
        FilterCategory("Sharing") {
            EnumFilterChips(
                options = listOf(true, false),
                selected = filters.sharing,
                onSelect = { sharing ->
                    onChange(filters.copy(sharing = if (sharing == filters.sharing) null else sharing))
                },
                label = { if (it) "Shared" else "Private" },
                includeAll = false,
            )
        }
        FilterCategory("AC") {
            EnumFilterChips(
                options = listOf(true, false),
                selected = filters.ac,
                onSelect = { ac ->
                    onChange(filters.copy(ac = if (ac == filters.ac) null else ac))
                },
                label = { if (it) "AC" else "Non-AC" },
                includeAll = false,
            )
        }
        FilterCategory("Availability") {
            EnumFilterChips(
                options = listOf(true, false),
                selected = filters.openOnly,
                onSelect = { openOnly ->
                    onChange(filters.copy(openOnly = if (openOnly == filters.openOnly) null else openOnly))
                },
                label = { if (it) "Available" else "Full" },
                includeAll = false,
            )
        }
        TextButton(onClick = onDone, modifier = Modifier.fillMaxWidth()) { Text("Done") }
    }
}

@Composable
private fun FilterCategory(
    title: String,
    content: @Composable () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(ConveneSpacing.xs)) {
        Text(
            title,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        content()
    }
}

@Composable
private fun StayPoolHeader(
    pool: AccommodationPool,
    roomCount: Int,
    openSpots: Int,
    expanded: Boolean,
    onToggle: () -> Unit,
    onViewPool: () -> Unit,
    onAddRoom: () -> Unit,
) {
    var menu by remember { mutableStateOf(false) }
    val rotation by animateFloatAsState(if (expanded) 0f else -90f, label = "pool-chevron")
    Row(
        Modifier
            .fillMaxWidth()
            .padding(top = ConveneSpacing.md, bottom = ConveneSpacing.xs),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            Modifier
                .weight(1f)
                .clickable(onClick = onToggle),
            horizontalArrangement = Arrangement.spacedBy(ConveneSpacing.sm),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                Icons.Default.ExpandMore,
                contentDescription = if (expanded) "Collapse pool" else "Expand pool",
                modifier = Modifier.rotate(rotation),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Column(Modifier.weight(1f)) {
                Text(
                    poolDisplayName(pool.name),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    "$roomCount ${if (roomCount == 1) "room" else "rooms"} · $openSpots open ${if (openSpots == 1) "spot" else "spots"}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        IconButton(onClick = { menu = true }) {
            Icon(Icons.Default.MoreVert, contentDescription = "Pool actions")
        }
        DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
            DropdownMenuItem(
                text = { Text("View pool") },
                onClick = {
                    menu = false
                    onViewPool()
                },
            )
            DropdownMenuItem(
                text = { Text("Add room") },
                onClick = {
                    menu = false
                    onAddRoom()
                },
            )
        }
    }
}

@Composable
private fun StayRoomCard(
    room: AccommodationRoom,
    modifier: Modifier = Modifier,
    shape: Shape = MaterialTheme.shapes.extraLarge,
) {
    val open = room.availableBeds
    val tone = when {
        open <= 0 -> StatusTone.Critical
        open < room.capacity -> StatusTone.Attention
        else -> StatusTone.Positive
    }
    val guests = room.allotments
    val fill = if (room.capacity > 0) {
        ((room.capacity - open).toFloat() / room.capacity).coerceIn(0f, 1f)
    } else {
        0f
    }
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = shape,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        ),
    ) {
        Column(
            Modifier.padding(ConveneSpacing.lg),
            verticalArrangement = Arrangement.spacedBy(ConveneSpacing.sm),
        ) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top,
            ) {
                Column(Modifier.weight(1f).padding(end = ConveneSpacing.sm)) {
                    Text(room.number, style = MaterialTheme.typography.titleMedium)
                    Text(
                        roomCategoryLabel(room),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                TonalStatusChip(
                    if (open <= 0) "Full" else if (open == 1) "1 spot open" else "$open spots open",
                    tone,
                )
            }
            Text(
                roomOccupancyLabel(room),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (room.capacity > 1) {
                LinearProgressIndicator(
                    progress = { fill },
                    modifier = Modifier.fillMaxWidth().height(4.dp),
                )
            }
            Text(
                guestNamesLabel(guests) ?: "No guests yet",
                style = MaterialTheme.typography.bodyMedium,
                color = if (guests.isEmpty()) {
                    MaterialTheme.colorScheme.onSurfaceVariant
                } else {
                    MaterialTheme.colorScheme.onSurface
                },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            nextStayWindowLabel(guests)?.let { window ->
                Text(
                    if (guests.size > 1) "Next · $window" else window,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Text(
                buildString {
                    append(roomTypeLabel(room.type))
                    if (room.floor.isNotBlank()) append(" · ${room.floor}")
                },
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun EmptyPoolsFootnote(
    pools: List<AccommodationPool>,
    onPool: (UUID) -> Unit,
) {
    Column(
        Modifier.padding(top = ConveneSpacing.md),
        verticalArrangement = Arrangement.spacedBy(ConveneSpacing.xs),
    ) {
        Text(
            "Empty pools",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Row(
            Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(ConveneSpacing.xs),
        ) {
            pools.forEach { pool ->
                TextButton(onClick = { onPool(pool.id) }) {
                    Text(poolDisplayName(pool.name))
                }
            }
        }
    }
}

private data class StayFilterChip(
    val label: String,
    val clear: (StayRoomFilters) -> StayRoomFilters,
)

private fun stayFilterChips(
    filters: StayRoomFilters,
    pools: List<AccommodationPool>,
): List<StayFilterChip> = buildList {
    filters.poolId?.let { id ->
        val name = pools.firstOrNull { it.id == id }?.name?.let(::poolDisplayName) ?: "Pool"
        add(StayFilterChip(name) { it.copy(poolId = null) })
    }
    filters.gender?.let { gender ->
        add(StayFilterChip(roomGenderLabel(gender)) { it.copy(gender = null) })
    }
    filters.sharing?.let { sharing ->
        add(StayFilterChip(if (sharing) "Shared" else "Private") { it.copy(sharing = null) })
    }
    filters.ac?.let { ac ->
        add(StayFilterChip(if (ac) "AC" else "Non-AC") { it.copy(ac = null) })
    }
    filters.openOnly?.let { openOnly ->
        add(StayFilterChip(if (openOnly) "Available" else "Full") { it.copy(openOnly = null) })
    }
}

private fun stayDeskSubtitle(openBeds: Int, rooms: Int, pools: Int): String {
    if (pools == 0) return "Accommodation"
    val spots = if (openBeds == 1) "1 open spot" else "$openBeds open spots"
    val roomPart = if (rooms == 1) "1 room" else "$rooms rooms"
    val poolPart = if (pools == 1) "1 pool" else "$pools pools"
    return "$spots · $roomPart · $poolPart"
}

internal fun flattenPoolRooms(pools: List<AccommodationPool>): List<StayPoolRoom> =
    pools.flatMap { pool -> pool.rooms.map { StayPoolRoom(pool, it) } }

internal fun filterPoolRooms(
    items: List<StayPoolRoom>,
    filters: StayRoomFilters,
    query: String,
): List<StayPoolRoom> = items.filter { item ->
    matchesRoomSearch(item, query) && matchesRoomFilters(item, filters)
}

internal fun matchesRoomSearch(item: StayPoolRoom, query: String): Boolean {
    val needle = query.trim()
    if (needle.isEmpty()) return true
    val room = item.room
    val pool = item.pool
    if (
        room.number.contains(needle, ignoreCase = true) ||
        room.floor.contains(needle, ignoreCase = true) ||
        pool.name.contains(needle, ignoreCase = true) ||
        pool.location.contains(needle, ignoreCase = true)
    ) {
        return true
    }
    return room.allotments.any { allotment ->
        allotment.guest.name.contains(needle, ignoreCase = true) ||
            allotment.guest.email.contains(needle, ignoreCase = true)
    }
}

internal fun matchesRoomFilters(item: StayPoolRoom, filters: StayRoomFilters): Boolean {
    val room = item.room
    if (filters.poolId != null && item.pool.id != filters.poolId) return false
    if (filters.gender != null && room.gender != filters.gender) return false
    if (filters.sharing != null && roomSharing(room) != filters.sharing) return false
    if (filters.ac != null && room.ac != filters.ac) return false
    if (filters.openOnly == true && room.availableBeds <= 0) return false
    if (filters.openOnly == false && room.availableBeds > 0) return false
    return true
}

internal fun sortPoolRooms(items: List<StayPoolRoom>): List<StayPoolRoom> =
    items.sortedWith(
        compareBy<StayPoolRoom> { if (it.room.availableBeds > 0) 0 else 1 }
            .thenBy { it.pool.name }
            .thenBy { roomNumberSortKey(it.room.number) }
            .thenBy { it.room.number },
    )

internal fun groupPoolRooms(items: List<StayPoolRoom>): List<StayRoomGroup> {
    val groups = mutableListOf<StayRoomGroup>()
    val indexByPool = mutableMapOf<UUID, Int>()
    for (item in items) {
        val existing = indexByPool[item.pool.id]
        if (existing == null) {
            indexByPool[item.pool.id] = groups.size
            groups += StayRoomGroup(item.pool, mutableListOf(item.room))
        } else {
            groups[existing].rooms += item.room
        }
    }
    return groups
}

data class StayRoomGroup(
    val pool: AccommodationPool,
    val rooms: MutableList<AccommodationRoom>,
)

internal fun poolDisplayName(name: String): String {
    val trimmed = name.replace(Regex("""\s+\d{8,}\s*$"""), "").trim()
    return trimmed.ifEmpty { name }
}

internal fun roomSharing(room: AccommodationRoom): Boolean = room.capacity > 1

internal fun roomGenderLabel(gender: AccommodationRoomGender): String = when (gender) {
    AccommodationRoomGender.FEMALE -> "Girls"
    AccommodationRoomGender.MALE -> "Boys"
}

internal fun roomTypeLabel(type: AccommodationRoomType): String = when (type) {
    AccommodationRoomType.SINGLE -> "Single"
    AccommodationRoomType.TWIN -> "Twin"
    AccommodationRoomType.TRIPLE -> "Triple"
    AccommodationRoomType.DORMITORY -> "Dorm"
    AccommodationRoomType.SUITE -> "Suite"
}

internal fun roomCategoryLabel(room: AccommodationRoom): String = listOfNotNull(
    room.gender?.let(::roomGenderLabel),
    if (roomSharing(room)) "Shared" else "Private",
    when (room.ac) {
        true -> "AC"
        false -> "Non-AC"
        null -> null
    },
).joinToString(" · ")

internal fun roomOccupancyLabel(room: AccommodationRoom): String {
    val stays = room.allotments.size
    val open = room.availableBeds
    val openPart = when {
        open <= 0 -> "full"
        open == 1 -> "1 open"
        else -> "$open open"
    }
    if (stays == 0) return "Capacity ${room.capacity} · $openPart"
    val stayPart = if (stays == 1) "1 stay" else "$stays stays"
    return "$stayPart · capacity ${room.capacity} · $openPart"
}

private fun guestNamesLabel(guests: List<RoomAllotment>): String? = when {
    guests.isEmpty() -> null
    guests.size == 1 -> guests[0].guest.name
    guests.size == 2 -> "${guests[0].guest.name} · ${guests[1].guest.name}"
    else -> "${guests[0].guest.name} +${guests.size - 1}"
}

private fun nextStayWindowLabel(guests: List<RoomAllotment>): String? {
    val next = guests
        .filter { it.checkInAt != null && it.checkOutAt != null }
        .minByOrNull { it.checkInAt!! }
        ?: return null
    return "${formatDay(next.checkInAt!!)} → ${formatDay(next.checkOutAt!!)}"
}

private fun roomNumberSortKey(number: String): Int =
    number.filter { it.isDigit() }.toIntOrNull() ?: Int.MAX_VALUE

internal fun AccommodationPoolStatus.tone(): StatusTone = when (this) {
    AccommodationPoolStatus.READY -> StatusTone.Positive
    AccommodationPoolStatus.FILLING_FAST -> StatusTone.Attention
    AccommodationPoolStatus.FULL -> StatusTone.Critical
    AccommodationPoolStatus.ATTENTION -> StatusTone.Critical
}
