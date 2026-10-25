@file:OptIn(ExperimentalFoundationApi::class, ExperimentalLayoutApi::class)

package com.ashapps.convene.ui.users

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CurrencyRupee
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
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
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.ashapps.convene.access.AccessRules.canStaffWriteAnywhere
import com.ashapps.convene.access.AccessRules.needsStay
import com.ashapps.convene.api.ApiException
import com.ashapps.convene.data.model.AccommodationPool
import com.ashapps.convene.data.model.ConferenceRevenue
import com.ashapps.convene.data.model.ConferenceRole
import com.ashapps.convene.data.model.Registration
import com.ashapps.convene.data.model.RegistrationStatus
import com.ashapps.convene.data.model.RegistrationSyncReport
import com.ashapps.convene.data.model.RevenueReceipt
import com.ashapps.convene.data.model.formatRupees
import com.ashapps.convene.data.service.AccommodationService
import com.ashapps.convene.data.service.UsersService
import com.ashapps.convene.di.ConveneSession
import com.ashapps.convene.ui.components.ConveneModalBottomSheet
import com.ashapps.convene.ui.components.ConveneRootScaffold
import com.ashapps.convene.ui.components.DeskChromeActions
import com.ashapps.convene.ui.components.DetailHeroCard
import com.ashapps.convene.ui.components.DetailHeroHeader
import com.ashapps.convene.ui.components.DetailMetricRow
import com.ashapps.convene.ui.components.DetailMetricTile
import com.ashapps.convene.ui.components.EmptyState
import com.ashapps.convene.ui.components.ExpressiveGroupHeader
import com.ashapps.convene.ui.components.InitialsAvatar
import com.ashapps.convene.ui.components.SearchField
import com.ashapps.convene.ui.components.SearchFilterButton
import com.ashapps.convene.ui.components.StatusTone
import com.ashapps.convene.ui.components.TonalStatusChip
import com.ashapps.convene.ui.components.expressiveGroupShape
import com.ashapps.convene.ui.components.groupToneForLabel
import com.ashapps.convene.ui.theme.ConveneSpacing
import dagger.hilt.android.lifecycle.HiltViewModel
import java.util.UUID
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class StayFilter { WITH, WITHOUT }

data class RegistrationsUiState(
    val people: List<Registration> = emptyList(),
    val revenue: ConferenceRevenue? = null,
    val query: String = "",
    val status: RegistrationStatus? = null,
    val stay: StayFilter? = null,
    val role: ConferenceRole? = null,
    val unassignedOnly: Boolean = false,
    val canSync: Boolean = false,
    val showStayLinks: Boolean = false,
    val roomsById: Map<String, Pair<UUID, String>> = emptyMap(),
    val loading: Boolean = true,
    val syncing: Boolean = false,
    val lastSync: RegistrationSyncReport? = null,
    val errorMessage: String? = null,
)

@HiltViewModel
class RegistrationsViewModel @Inject constructor(
    private val users: UsersService,
    private val stay: AccommodationService,
    private val session: ConveneSession,
) : ViewModel() {
    private val _state = MutableStateFlow(RegistrationsUiState())
    val state = _state.asStateFlow()

    init {
        refresh()
    }

    fun search(query: String) {
        _state.update { it.copy(query = query) }
        refresh()
    }

    fun setStatus(status: RegistrationStatus?) {
        _state.update { it.copy(status = status) }
        refresh()
    }

    fun setStay(stay: StayFilter?) {
        _state.update { it.copy(stay = stay) }
    }

    fun setRole(role: ConferenceRole?) {
        _state.update { it.copy(role = role, unassignedOnly = false) }
    }

    fun setUnassignedOnly() {
        _state.update { it.copy(role = null, unassignedOnly = true) }
    }

    fun clearFilters() {
        val needsRefresh = _state.value.status != null
        _state.update { it.copy(status = null, stay = null, role = null, unassignedOnly = false) }
        if (needsRefresh) refresh()
    }

    fun refresh() = viewModelScope.launch {
        val user = session.currentUser.value
        _state.update {
            it.copy(
                loading = true,
                errorMessage = null,
                canSync = user?.canStaffWriteAnywhere() == true,
                showStayLinks = user?.needsStay() == true,
            )
        }
        try {
            val people = users.listRegistrations(_state.value.query.ifBlank { null }, _state.value.status)
            val revenue = runCatching { users.revenue() }.getOrNull()
            val rooms = if (_state.value.showStayLinks) {
                stay.fetchPools().roomIndex()
            } else {
                emptyMap()
            }
            _state.update {
                it.copy(people = people, revenue = revenue, roomsById = rooms, loading = false)
            }
        } catch (error: ApiException) {
            _state.update { it.copy(loading = false, errorMessage = error.failure.userMessage) }
        } catch (_: Exception) {
            _state.update { it.copy(loading = false, errorMessage = "Couldn’t load registrations.") }
        }
    }

    fun sync() = viewModelScope.launch {
        _state.update { it.copy(syncing = true, errorMessage = null) }
        try {
            val report = users.sync()
            _state.update {
                it.copy(
                    people = report.registrations,
                    revenue = report.revenue ?: it.revenue,
                    lastSync = report,
                    syncing = false,
                )
            }
        } catch (error: ApiException) {
            _state.update { it.copy(syncing = false, errorMessage = error.failure.userMessage) }
        } catch (_: Exception) {
            _state.update { it.copy(syncing = false, errorMessage = "Couldn’t sync registrations.") }
        }
    }
}

private fun List<AccommodationPool>.roomIndex(): Map<String, Pair<UUID, String>> = buildMap {
    for (pool in this@roomIndex) {
        for (room in pool.rooms) {
            put(room.id.toString(), pool.id to room.number)
        }
    }
}

internal data class RegistrationRoleGroup(
    val title: String,
    val role: ConferenceRole?,
    val people: List<Registration>,
)

internal fun filterRegistrations(
    people: List<Registration>,
    stay: StayFilter?,
    role: ConferenceRole?,
    unassignedOnly: Boolean,
): List<Registration> = people.filter { person ->
    val stayOk = when (stay) {
        StayFilter.WITH -> person.stay != null
        StayFilter.WITHOUT -> person.stay == null
        null -> true
    }
    val roleOk = when {
        unassignedOnly -> person.resolvedRole == null
        role != null -> person.resolvedRole == role
        else -> true
    }
    stayOk && roleOk
}

internal fun groupRegistrationsByRole(people: List<Registration>): List<RegistrationRoleGroup> {
    val grouped = people.groupBy { it.resolvedRole }
    val order = ConferenceRole.entries.sortedWith(compareBy({ !it.isProgram }, { it.ordinal }))
    return buildList {
        for (role in order) {
            val bucket = grouped[role] ?: continue
            add(
                RegistrationRoleGroup(
                    title = role.label(),
                    role = role,
                    people = bucket.sortedBy { it.name.lowercase() },
                ),
            )
        }
        grouped[null]?.let { bucket ->
            add(
                RegistrationRoleGroup(
                    title = "Unassigned",
                    role = null,
                    people = bucket.sortedBy { it.name.lowercase() },
                ),
            )
        }
    }
}

internal fun paidFor(
    email: String,
    receipts: List<RevenueReceipt>,
    withGst: Boolean,
): Long = receipts.filter { it.email.equals(email, ignoreCase = true) }.sumOf { it.taken(withGst) }

@Composable
fun RegistrationsScreen(
    onAccount: (() -> Unit)? = null,
    onStayRoom: (poolId: UUID, roomId: UUID) -> Unit = { _, _ -> },
    viewModel: RegistrationsViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var showEarnings by remember { mutableStateOf(false) }
    var showFilters by remember { mutableStateOf(false) }
    var confirmSync by remember { mutableStateOf(false) }
    var withGst by remember { mutableStateOf(true) }
    val activeFilters = state.activeFilterCount()
    val visible = remember(state.people, state.stay, state.role, state.unassignedOnly) {
        filterRegistrations(state.people, state.stay, state.role, state.unassignedOnly)
    }
    val groups = remember(visible) { groupRegistrationsByRole(visible) }
    val presentRoles = remember(state.people) {
        state.people.mapNotNull { it.resolvedRole }
            .distinct()
            .sortedWith(compareBy({ !it.isProgram }, { it.ordinal }))
    }
    val unassignedCount = remember(state.people) { state.people.count { it.resolvedRole == null } }
    val done = visible.count { it.status == RegistrationStatus.DONE }
    val pending = visible.count { it.status == RegistrationStatus.PENDING }
    val paidByEmail = remember(state.revenue, withGst) {
        state.revenue?.receipts.orEmpty()
            .groupBy { it.email.lowercase() }
            .mapValues { (_, receipts) -> receipts.sumOf { it.taken(withGst) } }
    }

    ConveneRootScaffold(
        title = "Registrations",
        subtitle = "${visible.size} of ${state.people.size} people",
        onRefresh = viewModel::refresh,
        refreshing = state.loading || state.syncing,
        actions = {
            IconButton(onClick = { showEarnings = true }) {
                Icon(Icons.Filled.CurrencyRupee, contentDescription = "Earnings")
            }
            if (state.canSync) {
                IconButton(
                    onClick = { confirmSync = true },
                    enabled = !state.syncing,
                ) {
                    Icon(Icons.Filled.Sync, contentDescription = "Sync")
                }
            }
            DeskChromeActions(onAccount = onAccount)
        },
    ) { padding ->
        LazyColumn(
            Modifier.padding(padding),
            contentPadding = PaddingValues(ConveneSpacing.lg),
            verticalArrangement = Arrangement.spacedBy(ConveneSpacing.sm),
        ) {
            state.errorMessage?.let {
                item(key = "error") {
                    Text(it, color = MaterialTheme.colorScheme.error)
                }
            }
            item(key = "hero") {
                DetailHeroCard {
                    DetailHeroHeader(
                        title = "${visible.size} people",
                        overline = "Roster",
                        status = "$done done · $pending pending",
                        statusTone = if (pending > 0) StatusTone.Attention else StatusTone.Positive,
                    )
                    state.revenue?.let { revenue ->
                        DetailMetricRow {
                            DetailMetricTile(
                                "Earned",
                                formatRupees(revenue.earned.taken(withGst)),
                                StatusTone.Positive,
                            )
                        }
                    }
                    state.lastSync?.let { report ->
                        Text(
                            "Last sync · ${report.done} done · ${report.pending} pending",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
            item(key = "search") {
                Column(verticalArrangement = Arrangement.spacedBy(ConveneSpacing.sm)) {
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(ConveneSpacing.sm),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        SearchField(
                            state.query,
                            viewModel::search,
                            "Name, email, or role",
                            modifier = Modifier.weight(1f),
                        )
                        SearchFilterButton(
                            activeCount = activeFilters,
                            onClick = { showFilters = true },
                        )
                    }
                    if (activeFilters > 0) {
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(ConveneSpacing.sm),
                        ) {
                            state.status?.let { status ->
                                ActiveFilterChip(status.chipLabel()) { viewModel.setStatus(null) }
                            }
                            state.stay?.let { stay ->
                                ActiveFilterChip(
                                    if (stay == StayFilter.WITH) "With stay" else "No stay",
                                ) { viewModel.setStay(null) }
                            }
                            if (state.unassignedOnly) {
                                ActiveFilterChip("Unassigned") { viewModel.setRole(null) }
                            } else {
                                state.role?.let { role ->
                                    ActiveFilterChip(role.label()) { viewModel.setRole(null) }
                                }
                            }
                        }
                    }
                }
            }
            groups.forEach { group ->
                stickyHeader(key = "role-${group.role?.name ?: "unassigned"}") {
                    ExpressiveGroupHeader(
                        title = group.title,
                        count = group.people.size,
                        tone = groupToneForLabel(group.title),
                    )
                }
                itemsIndexed(
                    group.people,
                    key = { _, person -> person.email },
                ) { index, person ->
                    RegistrationPersonCard(
                        person = person,
                        shape = expressiveGroupShape(index, group.people.size),
                        paid = paidByEmail[person.email.lowercase()] ?: 0L,
                        roomLabel = person.stay?.let { stay ->
                            state.roomsById[stay.roomId]?.second?.let { "Room $it" }
                                ?: stay.status.lowercase().replaceFirstChar(Char::uppercase)
                        },
                        stayClick = person.stay?.let { stay ->
                            val room = state.roomsById[stay.roomId]
                            if (state.showStayLinks && room != null) {
                                { onStayRoom(room.first, UUID.fromString(stay.roomId)) }
                            } else {
                                null
                            }
                        },
                    )
                }
            }
            if (visible.isEmpty() && !state.loading) {
                item(key = "empty") { EmptyState("No registrations match these filters.") }
            }
        }
    }
    if (showFilters) {
        ConveneModalBottomSheet(onDismissRequest = { showFilters = false }) {
            RegistrationsFilterSheet(
                status = state.status,
                stay = state.stay,
                role = state.role,
                unassignedOnly = state.unassignedOnly,
                roleChoices = buildList {
                    presentRoles.forEach { role ->
                        add(
                            FilterChoice(
                                id = role.name,
                                label = role.label(),
                                count = state.people.count { it.resolvedRole == role },
                            ),
                        )
                    }
                    if (unassignedCount > 0) {
                        add(FilterChoice(UNASSIGNED_ROLE_ID, "Unassigned", unassignedCount))
                    }
                },
                resultCount = visible.size,
                onStatus = viewModel::setStatus,
                onStay = viewModel::setStay,
                onRole = { id ->
                    when (id) {
                        "" -> viewModel.setRole(null)
                        UNASSIGNED_ROLE_ID -> viewModel.setUnassignedOnly()
                        else -> viewModel.setRole(id.toConferenceRoleOrNull())
                    }
                },
                onClear = viewModel::clearFilters,
                onDone = { showFilters = false },
            )
        }
    }
    if (showEarnings) {
        ConveneModalBottomSheet(onDismissRequest = { showEarnings = false }) {
            EarningsSheet(
                revenue = state.revenue,
                withGst = withGst,
                onWithGst = { withGst = it },
                loading = state.loading,
            )
        }
    }
    if (confirmSync) {
        AlertDialog(
            onDismissRequest = { confirmSync = false },
            title = { Text("Sync registrations?") },
            text = { Text("Pull the latest paid registrations and earnings from the partner feed.") },
            confirmButton = {
                TextButton({
                    confirmSync = false
                    viewModel.sync()
                }) { Text("Sync") }
            },
            dismissButton = { TextButton({ confirmSync = false }) { Text("Cancel") } },
        )
    }
}

@Composable
private fun RegistrationPersonCard(
    person: Registration,
    shape: Shape,
    paid: Long,
    roomLabel: String?,
    stayClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = shape,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
    ) {
        Column(
            Modifier.padding(ConveneSpacing.lg),
            verticalArrangement = Arrangement.spacedBy(ConveneSpacing.sm),
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(ConveneSpacing.md),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                InitialsAvatar(person.name)
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(person.name, style = MaterialTheme.typography.titleMedium)
                    Text(
                        person.email,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    person.phone?.takeIf { it.isNotBlank() }?.let { phone ->
                        Text(
                            phone,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                if (paid > 0) {
                    Text(
                        formatRupees(paid),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(ConveneSpacing.xs),
                verticalArrangement = Arrangement.spacedBy(ConveneSpacing.xs),
            ) {
                TonalStatusChip(
                    person.status.chipLabel(),
                    if (person.status == RegistrationStatus.DONE) StatusTone.Positive else StatusTone.Attention,
                )
                TonalStatusChip(person.roleLabel, groupToneForLabel(person.roleLabel))
                if (roomLabel != null) {
                    Text(
                        "Stay · $roomLabel",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = if (stayClick != null) {
                            Modifier
                                .clickable(onClick = stayClick)
                                .padding(horizontal = ConveneSpacing.xs, vertical = 2.dp)
                        } else {
                            Modifier.padding(horizontal = ConveneSpacing.xs, vertical = 2.dp)
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun ActiveFilterChip(label: String, onClear: () -> Unit) {
    InputChip(
        selected = true,
        onClick = onClear,
        label = { Text(label) },
        trailingIcon = {
            Icon(Icons.Filled.Close, contentDescription = "Clear $label", modifier = Modifier.size(16.dp))
        },
    )
}

private fun String.toConferenceRoleOrNull(): ConferenceRole? =
    ConferenceRole.entries.firstOrNull { it.name == this }
