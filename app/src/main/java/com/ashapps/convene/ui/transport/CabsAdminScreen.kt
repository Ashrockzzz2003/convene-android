@file:OptIn(ExperimentalMaterial3Api::class)

package com.ashapps.convene.ui.transport

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.FilterChip
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.rememberCoroutineScope
import com.ashapps.convene.ui.components.FilterChipRow
import kotlinx.coroutines.launch
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.EventBusy
import androidx.compose.material.icons.outlined.LocalTaxi
import androidx.compose.material.icons.outlined.Luggage
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ashapps.convene.data.model.CabRequest
import com.ashapps.convene.data.model.ChangeRequestIntent
import com.ashapps.convene.data.model.ConferenceRole
import com.ashapps.convene.data.model.LegStatus
import com.ashapps.convene.data.model.StaffCategory
import com.ashapps.convene.data.model.TransportLeg
import com.ashapps.convene.data.model.label
import com.ashapps.convene.ui.components.ConveneCreateFab
import com.ashapps.convene.ui.components.EnumFilterChips
import com.ashapps.convene.ui.components.ConveneModalBottomSheet
import com.ashapps.convene.ui.components.ConveneRootScaffold
import com.ashapps.convene.ui.components.DeskChromeActions
import com.ashapps.convene.ui.components.EmptyState
import com.ashapps.convene.ui.components.ExpressiveGroupHeader
import com.ashapps.convene.ui.components.SearchField
import com.ashapps.convene.ui.components.StatusTone
import com.ashapps.convene.ui.components.TonalStatusChip
import com.ashapps.convene.ui.components.expressiveGroupShape
import com.ashapps.convene.ui.theme.ConveneSpacing
import java.util.UUID

private enum class QueueView { Upcoming, History }

@Composable
fun CabsAdminScreen(
    onTask: (UUID) -> Unit,
    viewModel: TransportViewModel = hiltViewModel(),
    onStaff: (() -> Unit)? = null,
    onAccount: (() -> Unit)? = null,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val now = rememberNow()
    val snackbar = remember { SnackbarHostState() }
    var query by rememberSaveable { mutableStateOf("") }
    var typeFilter by rememberSaveable { mutableStateOf<StaffCategory?>(null) }
    var roleFilter by rememberSaveable { mutableStateOf<ConferenceRole?>(null) }
    var view by rememberSaveable { mutableStateOf(QueueView.Upcoming) }
    var showCreate by rememberSaveable { mutableStateOf(false) }
    var createdGuest by rememberSaveable { mutableStateOf<String?>(null) }
    var pendingDetailId by remember { mutableStateOf<UUID?>(null) }
    var prompt by remember { mutableStateOf<TransportPrompt?>(null) }

    val allTrips = remember(state.requests) { state.requests.flatMap { it.trips() } }
    val trips = remember(allTrips, query, typeFilter, roleFilter) {
        allTrips.filter { item ->
            item.matches(query) &&
                (typeFilter == null || item.request.guestType == typeFilter) &&
                (roleFilter == null || item.request.conferenceRole == roleFilter)
        }
    }
    val needsCab = trips.filter { it.trip.status == LegStatus.SCHEDULED }.sortedBy { it.trip.expectedAt }
    val assigned = trips.filter { it.trip.status == LegStatus.ALLOTTED }.sortedBy { it.trip.expectedAt }
    val history = trips.filterNot { it.trip.status.isOpen }.sortedByDescending { it.trip.expectedAt }
    val awaitingDrop = state.requests
        .filter { it.awaitingDrop && (query.isBlank() || it.guestName.contains(query, true)) }
        .sortedByDescending { it.pickup?.expectedAt }
    val openCount = allTrips.count { it.trip.status.isOpen }
    val waiting = allTrips.count { it.trip.status == LegStatus.SCHEDULED }
    val overdue = allTrips.count { it.trip.isOverdue(now) }

    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val showSearch = allTrips.size > 4 || query.isNotBlank()
    val listReady = !(state.loading && state.requests.isEmpty()) &&
        !(state.requests.isEmpty() && state.errorMessage != null)
    val sections = remember(needsCab.size, assigned.size, awaitingDrop.size, showSearch) {
        upcomingSections(
            firstIndex = 1 + if (showSearch) 1 else 0,
            needs = needsCab.size,
            assigned = assigned.size,
            awaitingDrop = awaitingDrop.size,
        )
    }
    val currentSection by remember(sections) {
        derivedStateOf {
            val anchor = if (listState.canScrollBackward && !listState.canScrollForward) {
                sections.lastOrNull()
            } else {
                sections.lastOrNull { it.index <= listState.firstVisibleItemIndex } ?: sections.firstOrNull()
            }
            anchor?.section
        }
    }

    fun open(kind: PromptKind, request: CabRequest, leg: TransportLeg) {
        viewModel.clearError()
        prompt = TransportPrompt(kind, request.id, leg)
    }

    TransportSnackbarEffects(state, viewModel, snackbar, showErrors = !showCreate && prompt == null)

    ConveneRootScaffold(
        title = "Transport",
        subtitle = when {
            state.loading && state.requests.isEmpty() -> "Loading trips…"
            overdue > 0 -> "$overdue overdue · $waiting waiting for a cab"
            waiting > 0 -> "$waiting waiting for a cab"
            openCount > 0 -> "Every upcoming trip has a cab"
            else -> "No upcoming trips"
        },
        onRefresh = viewModel::load,
        refreshing = state.loading,
        actions = { DeskChromeActions(onStaff = onStaff, onAccount = onAccount) },
        snackbarHost = { SnackbarHost(snackbar) },
        floatingActionButton = {
            if (state.canRequest) {
                ExtendedFloatingActionButton(
                    onClick = { viewModel.clearError(); showCreate = true },
                    icon = { Icon(Icons.Default.Add, contentDescription = null) },
                    text = { Text("New request") },
                )
            } else {
                ConveneCreateFab(
                    onClick = {},
                    contentDescription = "New request",
                    icon = Icons.Default.Add,
                    enabled = false,
                )
            }
        },
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            if (view == QueueView.Upcoming && listReady && sections.size > 1) {
                SectionJumpBar(
                    sections = sections,
                    current = currentSection,
                    onJump = { target -> scope.launch { listState.animateScrollToItem(target.index) } },
                )
            }
            Box(Modifier.fillMaxWidth().weight(1f)) {
                LazyColumn(
                    Modifier.fillMaxSize(),
                    state = listState,
                    contentPadding = PaddingValues(
                        start = ConveneSpacing.lg,
                        end = ConveneSpacing.lg,
                        top = ConveneSpacing.sm,
                        bottom = 96.dp,
                    ),
                    verticalArrangement = Arrangement.spacedBy(ConveneSpacing.sm),
                ) {
                    item(key = "view") {
                        SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                            QueueView.entries.forEachIndexed { index, option ->
                                SegmentedButton(
                                    selected = view == option,
                                    onClick = { view = option },
                                    shape = SegmentedButtonDefaults.itemShape(index, QueueView.entries.size),
                                ) {
                                    Text(
                                        when (option) {
                                            QueueView.Upcoming -> "Upcoming · $openCount"
                                            QueueView.History -> "History"
                                        },
                                    )
                                }
                            }
                        }
                    }
                    if (showSearch) {
                        item(key = "search") { SearchField(query, { query = it }, "Search guest, driver or vehicle") }
                    }
                    item(key = "people-filters") {
                        Column(verticalArrangement = Arrangement.spacedBy(ConveneSpacing.xs)) {
                            EnumFilterChips(
                                options = StaffCategory.entries,
                                selected = typeFilter,
                                onSelect = { typeFilter = it },
                                label = { it.label() },
                            )
                            EnumFilterChips(
                                options = ConferenceRole.entries,
                                selected = roleFilter,
                                onSelect = { roleFilter = it },
                                label = { it.label() },
                            )
                        }
                    }

                    when {
                        state.loading && state.requests.isEmpty() -> item(key = "loading") {
                            Box(Modifier.fillMaxWidth().padding(ConveneSpacing.xl), Alignment.Center) {
                                CircularProgressIndicator()
                            }
                        }
                        state.requests.isEmpty() && state.errorMessage != null -> item(key = "error") {
                            Column(
                                Modifier.fillMaxWidth().padding(ConveneSpacing.lg),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(ConveneSpacing.sm),
                            ) {
                                Text(state.errorMessage.orEmpty(), color = MaterialTheme.colorScheme.error)
                                TextButton(onClick = { viewModel.load() }) { Text("Try again") }
                            }
                        }
                        view == QueueView.Upcoming -> {
                            tripGroup("needs", "Needs a cab", StatusTone.Attention, needsCab) { item, shape ->
                                TripCard(item, now, shape, state, { onTask(item.request.id) }, ::open)
                            }
                            tripGroup("assigned", "Cab assigned", StatusTone.Info, assigned) { item, shape ->
                                TripCard(item, now, shape, state, { onTask(item.request.id) }, ::open)
                            }
                            if (awaitingDrop.isNotEmpty()) {
                                stickyHeader(key = "header-drop") {
                                    ExpressiveGroupHeader("No drop booked", awaitingDrop.size, StatusTone.Neutral)
                                }
                                itemsIndexed(awaitingDrop, key = { _, r -> "await-${r.id}" }) { index, request ->
                                    AwaitingDropCard(
                                        request = request,
                                        now = now,
                                        shape = expressiveGroupShape(index, awaitingDrop.size),
                                        canSchedule = state.canAllot,
                                        busy = request.id in state.busyIds,
                                        onOpen = { onTask(request.id) },
                                        onSchedule = { open(PromptKind.Schedule, request, TransportLeg.DROP) },
                                    )
                                }
                            }
                            if (needsCab.isEmpty() && assigned.isEmpty() && awaitingDrop.isEmpty()) {
                                item(key = "empty-upcoming") {
                                    EmptyState(
                                        when {
                                            query.isNotBlank() -> "No upcoming trips match “$query”."
                                            state.canRequest -> "All caught up. Tap New request to book a pickup or drop."
                                            else -> "All caught up — no upcoming trips."
                                        },
                                    )
                                }
                            }
                        }
                        else -> {
                            tripGroup("history", "Past trips", StatusTone.Neutral, history) { item, shape ->
                                TripCard(item, now, shape, state, { onTask(item.request.id) }, ::open)
                            }
                            if (history.isEmpty()) {
                                item(key = "empty-history") {
                                    EmptyState(
                                        if (query.isBlank()) {
                                            "Completed and cancelled trips show up here."
                                        } else {
                                            "Nothing in history matches “$query”."
                                        },
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreate && state.canRequest) {
        ConveneModalBottomSheet(onDismissRequest = { showCreate = false }) {
            NewRequestSheet(
                submitting = state.creating,
                error = state.errorMessage,
                guests = state.directoryGuests,
                onCreate = { draft ->
                    viewModel.create(draft) { id ->
                        createdGuest = draft.guestName
                        showCreate = false
                        pendingDetailId = id
                    }
                },
            )
        }
    }
    TransportPromptHost(prompt, state, viewModel, onDismiss = { prompt = null })
    state.provisionalPassword?.let { password ->
        ProvisionalPasswordDialog(
            createdGuest,
            password,
            onDismiss = {
                viewModel.dismissProvisionalPassword()
                pendingDetailId?.let { onTask(it) }
                pendingDetailId = null
            },
        )
    }
    // No temp password → open detail as soon as create finishes.
    LaunchedEffect(pendingDetailId, state.provisionalPassword) {
        val id = pendingDetailId ?: return@LaunchedEffect
        if (state.provisionalPassword != null) return@LaunchedEffect
        pendingDetailId = null
        onTask(id)
    }
}

private enum class UpcomingSection(val title: String) {
    Needs("Needs a cab"),
    Assigned("Cab assigned"),
    AwaitingDrop("No drop booked"),
}

private data class SectionAnchor(val section: UpcomingSection, val count: Int, val index: Int)

/** Lazy-list index of each non-empty section header; mirrors the item order emitted below. */
private fun upcomingSections(firstIndex: Int, needs: Int, assigned: Int, awaitingDrop: Int): List<SectionAnchor> {
    var index = firstIndex
    return listOf(
        UpcomingSection.Needs to needs,
        UpcomingSection.Assigned to assigned,
        UpcomingSection.AwaitingDrop to awaitingDrop,
    ).mapNotNull { (section, count) ->
        if (count == 0) return@mapNotNull null
        SectionAnchor(section, count, index).also { index += 1 + count }
    }
}

@Composable
private fun SectionJumpBar(
    sections: List<SectionAnchor>,
    current: UpcomingSection?,
    onJump: (SectionAnchor) -> Unit,
) {
    FilterChipRow(Modifier.padding(horizontal = ConveneSpacing.lg, vertical = ConveneSpacing.xs)) {
        sections.forEach { anchor ->
            FilterChip(
                selected = current == anchor.section,
                onClick = { onJump(anchor) },
                label = { Text("${anchor.section.title} · ${anchor.count}") },
            )
        }
    }
}

private fun LazyListScope.tripGroup(
    key: String,
    title: String,
    tone: StatusTone,
    trips: List<TripItem>,
    card: @Composable (TripItem, Shape) -> Unit,
) {
    if (trips.isEmpty()) return
    stickyHeader(key = "header-$key") { ExpressiveGroupHeader(title, trips.size, tone) }
    val clusters = trips.groupBy { it.request.guestEmail?.lowercase() ?: it.request.guestName.lowercase() }
    clusters.forEach { (guestKey, items) ->
        item(key = "$key-guest-$guestKey") {
            GuestQueueHeader(items.first().request)
        }
        itemsIndexed(items, key = { _, item -> item.key }) { index, item ->
            card(item, expressiveGroupShape(index, items.size))
        }
    }
}

@Composable
private fun GuestQueueHeader(request: CabRequest) {
    Row(
        Modifier.fillMaxWidth().padding(top = ConveneSpacing.sm, bottom = ConveneSpacing.xs),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(ConveneSpacing.sm),
    ) {
        Text(
            request.guestName,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.weight(1f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        request.guestType?.let { TonalStatusChip(it.label(), StatusTone.Info) }
        request.conferenceRole?.let {
            Text(
                it.label(),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun TripCard(
    item: TripItem,
    now: Long,
    shape: Shape,
    state: TransportUiState,
    onOpen: () -> Unit,
    onPrompt: (PromptKind, CabRequest, TransportLeg) -> Unit,
) {
    val context = LocalContext.current
    val trip = item.trip
    val overdue = trip.isOverdue(now)
    val busy = item.request.id in state.busyIds
    val scheme = MaterialTheme.colorScheme
    Card(
        onClick = onOpen,
        modifier = Modifier.fillMaxWidth(),
        shape = shape,
        colors = CardDefaults.cardColors(containerColor = scheme.surfaceContainerHigh),
    ) {
        Column(
            Modifier.padding(ConveneSpacing.lg),
            verticalArrangement = Arrangement.spacedBy(ConveneSpacing.md),
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(ConveneSpacing.md)) {
                Column(Modifier.width(76.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        tripClock(trip.expectedAt),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = if (overdue) scheme.error else scheme.onSurface,
                        maxLines = 1,
                    )
                    Text(
                        tripDay(trip.expectedAt, now),
                        style = MaterialTheme.typography.labelMedium,
                        color = scheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (trip.status.isOpen) {
                        Text(
                            if (overdue) "Overdue" else tripRelative(trip.expectedAt, now),
                            style = MaterialTheme.typography.labelSmall,
                            color = if (overdue) scheme.error else scheme.primary,
                            fontWeight = if (overdue) FontWeight.SemiBold else null,
                        )
                    }
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(verticalAlignment = Alignment.Top) {
                        Text(
                            item.request.guestName,
                            style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier.weight(1f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (!trip.status.isOpen) TonalStatusChip(trip.status.label(), trip.status.tone())
                    }
                    MetaLine(item.leg.icon(), "${item.leg.title()} · ${trip.routeLabel(item.leg)}", emphasized = true)
                    trip.changeRequest?.let { change ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(ConveneSpacing.sm),
                        ) {
                            TonalStatusChip(change.chipLabel(), change.intent.tone())
                            change.proposedSchedule?.let { proposed ->
                                Text(
                                    tripWhen(proposed.expectedAt, now),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = scheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                    trip.fleet?.takeIf { trip.status != LegStatus.SCHEDULED }?.let { fleet ->
                        MetaLine(
                            Icons.Outlined.LocalTaxi,
                            listOfNotNull(trip.cabType?.label(), fleet.driverName, fleet.registrationNumber)
                                .joinToString(" · "),
                        )
                    }
                    trip.distanceKm?.takeIf { trip.status == LegStatus.DONE }?.let {
                        Text(formatKm(it), style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant)
                    }
                    trip.cancellationReason?.takeIf { trip.status == LegStatus.CANCELLED }?.let {
                        Text(
                            it,
                            style = MaterialTheme.typography.bodySmall,
                            color = scheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            if (state.canAllot && trip.status.isOpen) {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(ConveneSpacing.sm, Alignment.End),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (busy) {
                        CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
                        Spacer(Modifier.weight(1f))
                    }
                    when (trip.status) {
                        LegStatus.SCHEDULED -> CardAction(
                            label = "Assign cab",
                            icon = Icons.Outlined.LocalTaxi,
                            enabled = !busy,
                            onClick = { onPrompt(PromptKind.Assign, item.request, item.leg) },
                        )
                        LegStatus.ALLOTTED -> {
                            when (trip.changeRequest?.intent) {
                                ChangeRequestIntent.CANCEL -> CardAction(
                                    label = "Cancel",
                                    icon = Icons.Outlined.EventBusy,
                                    enabled = !busy,
                                    onClick = { onPrompt(PromptKind.Cancel, item.request, item.leg) },
                                )
                                ChangeRequestIntent.RESCHEDULE -> CardAction(
                                    label = "Update time",
                                    icon = Icons.Outlined.Schedule,
                                    enabled = !busy,
                                    onClick = { onPrompt(PromptKind.Schedule, item.request, item.leg) },
                                )
                                null -> {
                                    trip.fleet?.driverContact?.takeIf { it.isNotBlank() }?.let { phone ->
                                        OutlinedButton(onClick = { context.dial(phone) }) {
                                            Icon(Icons.Outlined.Call, null, Modifier.size(ButtonDefaults.IconSize))
                                            Spacer(Modifier.width(ButtonDefaults.IconSpacing))
                                            Text("Driver")
                                        }
                                    }
                                    CardAction(
                                        label = "Complete",
                                        icon = Icons.Outlined.CheckCircle,
                                        enabled = !busy,
                                        onClick = { onPrompt(PromptKind.Complete, item.request, item.leg) },
                                    )
                                }
                            }
                        }
                        else -> Unit
                    }
                }
            }
        }
    }
}

@Composable
private fun AwaitingDropCard(
    request: CabRequest,
    now: Long,
    shape: Shape,
    canSchedule: Boolean,
    busy: Boolean,
    onOpen: () -> Unit,
    onSchedule: () -> Unit,
) {
    val pickup = request.pickup ?: return
    Card(
        onClick = onOpen,
        modifier = Modifier.fillMaxWidth(),
        shape = shape,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
    ) {
        Row(
            Modifier.padding(ConveneSpacing.lg),
            horizontalArrangement = Arrangement.spacedBy(ConveneSpacing.md),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(request.guestName, style = MaterialTheme.typography.titleMedium, maxLines = 1)
                Text(
                    "Arrived ${tripWhen(pickup.expectedAt, now)} · ${pickup.routeLabel(TransportLeg.PICKUP)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (canSchedule) {
                CardAction("Book drop", Icons.Outlined.Luggage, enabled = !busy, onClick = onSchedule)
            }
        }
    }
}

@Composable
private fun MetaLine(icon: ImageVector, text: String, emphasized: Boolean = false) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Icon(
            icon,
            contentDescription = null,
            modifier = Modifier.size(16.dp),
            tint = if (emphasized) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text,
            style = if (emphasized) MaterialTheme.typography.bodyMedium else MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun CardAction(label: String, icon: ImageVector, enabled: Boolean, onClick: () -> Unit) {
    FilledTonalButton(onClick = onClick, enabled = enabled) {
        Icon(icon, null, Modifier.size(ButtonDefaults.IconSize))
        Spacer(Modifier.width(ButtonDefaults.IconSpacing))
        Text(label)
    }
}
