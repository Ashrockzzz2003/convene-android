package com.ashapps.convene.ui.main

import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteScaffold
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.ui.NavDisplay
import com.ashapps.convene.access.AccessRules
import com.ashapps.convene.di.ConveneSession
import com.ashapps.convene.data.model.NotificationScope
import com.ashapps.convene.data.model.StatusTargetType
import com.ashapps.convene.navigation.*
import com.ashapps.convene.ui.accommodation.PoolDetailScreen
import com.ashapps.convene.ui.accommodation.RoomDetailScreen
import com.ashapps.convene.ui.accommodation.StayHomeScreen
import com.ashapps.convene.ui.accommodation.StayViewModel
import com.ashapps.convene.ui.components.ConveneRootScaffold
import com.ashapps.convene.ui.components.EmptyState
import com.ashapps.convene.ui.event.AllEventsScreen
import com.ashapps.convene.ui.event.EventDetailScreen
import com.ashapps.convene.ui.event.EventEntriesScreen
import com.ashapps.convene.ui.event.EventEntriesViewModel
import com.ashapps.convene.ui.finance.BillDetailScreen
import com.ashapps.convene.ui.finance.FinanceHomeScreen
import com.ashapps.convene.ui.finance.FinanceViewModel
import com.ashapps.convene.ui.finance.ProcurementDetailScreen
import com.ashapps.convene.ui.hub.HubScreen
import com.ashapps.convene.ui.hub.HubViewModel
import com.ashapps.convene.ui.notify.NotifyScreen
import com.ashapps.convene.ui.posters.PosterDetailScreen
import com.ashapps.convene.ui.posters.PosterListScreen
import com.ashapps.convene.ui.posters.PostersViewModel
import com.ashapps.convene.ui.staff.StaffAssignmentsScreen
import com.ashapps.convene.ui.staff.StaffDirectoryScreen
import com.ashapps.convene.ui.status.StatusTimelineEditorScreen
import com.ashapps.convene.ui.transport.CabsAdminScreen
import com.ashapps.convene.ui.transport.TransportDetailScreen
import com.ashapps.convene.ui.transport.TransportViewModel
import com.ashapps.convene.ui.venue.AllVenuesScreen
import com.ashapps.convene.ui.venue.VenueDetailScreen
import java.util.UUID

@Composable
private fun GuestHomeScreen(
    onAccount: () -> Unit,
    modifier: Modifier = Modifier,
) {
    ConveneRootScaffold(
        title = "Convene",
        subtitle = "Guest",
        actions = {
            IconButton(onClick = onAccount) {
                Icon(Icons.Default.Person, contentDescription = "Account")
            }
        },
        modifier = modifier,
    ) { padding ->
        Box(
            Modifier
                .fillMaxSize()
                .padding(padding),
            contentAlignment = Alignment.Center,
        ) {
            EmptyState("No desk memberships yet. Self-serve tools will appear here.")
        }
    }
}
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainTabsScreen(
    session: ConveneSession,
    modifier: Modifier = Modifier,
) {
    val user by session.currentUser.collectAsStateWithLifecycle()
    val visibleTabs = remember(user) {
        user?.let { AccessRules.run { it.visibleMainTabs() } }.orEmpty()
    }
    val canVenueWrite = remember(user) {
        user?.let { AccessRules.run { it.canVenueWrite() } } == true
    }

    var selectedTab by rememberSaveable { mutableStateOf(MainTab.Hub) }
    LaunchedEffect(visibleTabs) {
        if (visibleTabs.isNotEmpty() && selectedTab !in visibleTabs) {
            selectedTab = visibleTabs.first()
        }
    }
    var showAccount by remember { mutableStateOf(false) }
    val accountSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val motionScheme = MaterialTheme.motionScheme

    val hubStack = rememberNavBackStack(HubHome)
    val transportStack = rememberNavBackStack(TransportHome)
    val stayStack = rememberNavBackStack(StayHome)
    val financeStack = rememberNavBackStack(FinanceHome)
    val prStack = rememberNavBackStack(PrHome)

    if (visibleTabs.isEmpty()) {
        GuestHomeScreen(
            onAccount = { showAccount = true },
            modifier = modifier,
        )
        if (showAccount) {
            ModalBottomSheet(
                onDismissRequest = { showAccount = false },
                sheetState = accountSheetState,
            ) {
                AccountSheet(session = session, onDismiss = { showAccount = false })
            }
        }
        return
    }

    val currentStack = when (selectedTab) {
        MainTab.Hub -> hubStack
        MainTab.Transport -> transportStack
        MainTab.Stay -> stayStack
        MainTab.Finance -> financeStack
        MainTab.PR -> prStack
    }

    val hubViewModel: HubViewModel = hiltViewModel()
    val transportViewModel: TransportViewModel = hiltViewModel()
    val stayViewModel: StayViewModel = hiltViewModel()
    val financeViewModel: FinanceViewModel = hiltViewModel()
    val postersViewModel: PostersViewModel = hiltViewModel()
    val entriesViewModel: EventEntriesViewModel = hiltViewModel()
    val hubState by hubViewModel.state.collectAsStateWithLifecycle()
    val transportState by transportViewModel.state.collectAsStateWithLifecycle()
    val tasks = transportState.tasks
    val stayState by stayViewModel.state.collectAsStateWithLifecycle()
    val financeState by financeViewModel.state.collectAsStateWithLifecycle()
    val posters by postersViewModel.posters.collectAsStateWithLifecycle()
    val eventEntries by entriesViewModel.entries.collectAsStateWithLifecycle()
    val eventRoster by entriesViewModel.roster.collectAsStateWithLifecycle()

    NavigationSuiteScaffold(
        modifier = modifier,
        navigationSuiteItems = {
            visibleTabs.forEach { tab ->
                item(
                    selected = selectedTab == tab,
                    onClick = { selectedTab = tab },
                    icon = { Icon(tab.icon, contentDescription = tab.title) },
                    label = { Text(tab.title) },
                )
            }
        },
    ) {
        NavDisplay(
            backStack = currentStack,
            onBack = { currentStack.removeLastOrNull() },
            transitionSpec = {
                (slideInHorizontally(
                    initialOffsetX = { it / 5 },
                    animationSpec = motionScheme.defaultSpatialSpec(),
                ) + fadeIn(animationSpec = motionScheme.fastEffectsSpec()) +
                    scaleIn(
                        initialScale = 0.92f,
                        animationSpec = motionScheme.defaultSpatialSpec(),
                    )) togetherWith
                    (slideOutHorizontally(
                        targetOffsetX = { -it / 8 },
                        animationSpec = motionScheme.fastSpatialSpec(),
                    ) + fadeOut(animationSpec = motionScheme.fastEffectsSpec()) +
                        scaleOut(
                            targetScale = 0.96f,
                            animationSpec = motionScheme.fastSpatialSpec(),
                        ))
            },
            popTransitionSpec = {
                (slideInHorizontally(
                    initialOffsetX = { -it / 8 },
                    animationSpec = motionScheme.defaultSpatialSpec(),
                ) + fadeIn(animationSpec = motionScheme.fastEffectsSpec()) +
                    scaleIn(
                        initialScale = 0.96f,
                        animationSpec = motionScheme.defaultSpatialSpec(),
                    )) togetherWith
                    (slideOutHorizontally(
                        targetOffsetX = { it / 5 },
                        animationSpec = motionScheme.fastSpatialSpec(),
                    ) + fadeOut(animationSpec = motionScheme.fastEffectsSpec()) +
                        scaleOut(
                            targetScale = 0.92f,
                            animationSpec = motionScheme.fastSpatialSpec(),
                        ))
            },
            predictivePopTransitionSpec = {
                (slideInHorizontally(
                    initialOffsetX = { -it / 8 },
                    animationSpec = motionScheme.defaultSpatialSpec(),
                ) + fadeIn(animationSpec = motionScheme.fastEffectsSpec())) togetherWith
                    (slideOutHorizontally(
                        targetOffsetX = { it / 5 },
                        animationSpec = motionScheme.fastSpatialSpec(),
                    ) + fadeOut(animationSpec = motionScheme.fastEffectsSpec()))
            },
            entryProvider = entryProvider {
                entry<HubHome> {
                    HubScreen(
                        onStaff = { hubStack.add(StaffDirectory) },
                        onAccount = { showAccount = true },
                        onAllVenues = { hubStack.add(AllVenues) },
                        onAllEvents = { hubStack.add(AllEvents) },
                        onVenue = { hubStack.add(VenueDetail(it.toString())) },
                        onEvent = { hubStack.add(EventDetail(it.toString())) },
                        canCreateVenue = canVenueWrite,
                        viewModel = hubViewModel,
                    )
                }
                entry<StaffDirectory> { StaffDirectoryScreen(onBack = { hubStack.removeLastOrNull() }) }
                entry<AllVenues> {
                    AllVenuesScreen(
                        venues = hubState.venues,
                        onBack = { hubStack.removeLastOrNull() },
                        onVenue = { hubStack.add(VenueDetail(it.toString())) },
                        canCreateVenue = canVenueWrite,
                        viewModel = hubViewModel,
                    )
                }
                entry<AllEvents> {
                    AllEventsScreen(hubState.events, { hubStack.removeLastOrNull() }) {
                        hubStack.add(EventDetail(it.toString()))
                    }
                }
                entry<VenueDetail> { key ->
                    val venue = hubState.venues.firstOrNull { it.id.toString() == key.id }
                    if (venue != null) {
                        VenueDetailScreen(
                            venue = venue,
                            events = hubState.events.map { it.event }.filter { it.venueId == venue.id },
                            onBack = { hubStack.removeLastOrNull() },
                            onEvent = { hubStack.add(EventDetail(it.toString())) },
                            onStatus = { hubStack.add(StatusTimeline(StatusTargetType.VENUE.name, venue.id.toString())) },
                            onStaff = { hubStack.add(StaffAssignments(StatusTargetType.VENUE.name, venue.id.toString())) },
                            onNotify = { hubStack.add(NotifyTarget(StatusTargetType.VENUE.name, venue.id.toString())) },
                            canEditVenue = canVenueWrite,
                            viewModel = hubViewModel,
                        )
                    }
                }
                entry<EventDetail> { key ->
                    val item = hubState.events.firstOrNull { it.event.id.toString() == key.id }
                    if (item != null) {
                        LaunchedEffect(key.id) {
                            entriesViewModel.load(UUID.fromString(key.id))
                            hubViewModel.refreshEvent(UUID.fromString(key.id))
                        }
                        EventDetailScreen(
                            item = item,
                            entryCount = eventEntries.size,
                            onBack = { hubStack.removeLastOrNull() },
                            onEntries = { hubStack.add(EventEntries(key.id)) },
                            onStatus = { hubStack.add(StatusTimeline(StatusTargetType.EVENT.name, key.id)) },
                            onStaff = { hubStack.add(StaffAssignments(StatusTargetType.EVENT.name, key.id)) },
                            onNotify = { hubStack.add(NotifyTarget(StatusTargetType.EVENT.name, key.id)) },
                        )
                    }
                }
                entry<EventEntries> { key ->
                    val id = UUID.fromString(key.id)
                    LaunchedEffect(id) { entriesViewModel.load(id) }
                    EventEntriesScreen(
                        entries = eventEntries,
                        roster = eventRoster,
                        onBack = { hubStack.removeLastOrNull() },
                        onAddWalkIn = entriesViewModel::add,
                        onAddRegistered = entriesViewModel::addRegistered,
                        onUpdate = entriesViewModel::update,
                        onRemove = entriesViewModel::remove,
                    )
                }
                entry<StatusTimeline> { key ->
                    StatusTimelineEditorScreen(type = key.type, id = key.id, onBack = { currentStack.removeLastOrNull() })
                }
                entry<NotifyTarget> { key ->
                    NotifyScreen(
                        scope = NotificationScope(StatusTargetType.valueOf(key.type), UUID.fromString(key.id)),
                        onBack = { currentStack.removeLastOrNull() },
                    )
                }
                entry<StaffAssignments> { key ->
                    StaffAssignmentsScreen(type = key.type, id = key.id, onBack = { currentStack.removeLastOrNull() })
                }
                entry<TransportHome> { CabsAdminScreen({ transportStack.add(TransportDetail(it.toString())) }, transportViewModel) }
                entry<TransportDetail> { key ->
                    tasks.firstOrNull { it.id.toString() == key.id }?.let { task ->
                        TransportDetailScreen(
                            task = task,
                            onBack = { transportStack.removeLastOrNull() },
                            onAssign = { transportViewModel.assign(task.id, it) },
                            onClearAllotment = { transportViewModel.clearAllotment(task.id) },
                            onComplete = { transportViewModel.complete(task.id) },
                            onCancel = { transportViewModel.cancel(task.id) },
                            onReopenAsNew = { transportViewModel.reopenAsNew(task.id) },
                            onReopenAsAllotted = { transportViewModel.reopenAsAllotted(task.id) },
                            canAllot = transportState.canAllot,
                            onStatus = { transportStack.add(StatusTimeline(StatusTargetType.TRANSPORT.name, task.id.toString())) },
                            onNotify = { transportStack.add(NotifyTarget(StatusTargetType.TRANSPORT.name, task.id.toString())) },
                        )
                    }
                }
                entry<StayHome> { StayHomeScreen({ stayStack.add(PoolDetail(it.toString())) }, stayViewModel) }
                entry<PoolDetail> { key ->
                    stayState.pools.firstOrNull { it.id.toString() == key.id }?.let { pool ->
                        PoolDetailScreen(
                            pool = pool,
                            onBack = { stayStack.removeLastOrNull() },
                            onRoom = { stayStack.add(RoomDetail(pool.id.toString(), it.toString())) },
                            onStatus = { stayStack.add(StatusTimeline(StatusTargetType.ACCOMMODATION_POOL.name, pool.id.toString())) },
                            onNotify = { stayStack.add(NotifyTarget(StatusTargetType.ACCOMMODATION_POOL.name, pool.id.toString())) },
                            viewModel = stayViewModel,
                        )
                    }
                }
                entry<RoomDetail> { key ->
                    val poolId = UUID.fromString(key.poolId)
                    stayState.pools.firstOrNull { it.id.toString() == key.poolId }?.rooms?.firstOrNull { it.id.toString() == key.roomId }?.let { room ->
                        RoomDetailScreen(
                            poolId = poolId,
                            room = room,
                            onBack = { stayStack.removeLastOrNull() },
                            onStatus = { stayStack.add(StatusTimeline(StatusTargetType.ACCOMMODATION_ROOM.name, room.id.toString())) },
                            onNotify = { stayStack.add(NotifyTarget(StatusTargetType.ACCOMMODATION_ROOM.name, room.id.toString())) },
                            viewModel = stayViewModel,
                        )
                    }
                }
                entry<FinanceHome> { FinanceHomeScreen({ financeStack.add(ProcurementDetail(it.toString())) }, { financeStack.add(BillDetail(it.toString())) }, financeViewModel) }
                entry<ProcurementDetail> { key ->
                    financeState.procurements.firstOrNull { it.id.toString() == key.id }?.let { item ->
                        val linked = financeState.bills.filter { bill -> bill.id in item.linkedBillIds }
                        ProcurementDetailScreen(
                            item = item,
                            linkedBills = linked,
                            onBack = { financeStack.removeLastOrNull() },
                            onStatus = { financeStack.add(StatusTimeline(StatusTargetType.PROCUREMENT.name, item.id.toString())) },
                            onNotify = { financeStack.add(NotifyTarget(StatusTargetType.PROCUREMENT.name, item.id.toString())) },
                            onUpdateStatus = { financeViewModel.updateProcurementStatus(item.id, it) },
                            onComment = { financeViewModel.addComment(item.id, it) },
                            onEditComment = { commentId, body -> financeViewModel.editComment(item.id, commentId, body) },
                            onRemoveComment = { financeViewModel.removeComment(item.id, it) },
                            onOpenBill = { financeStack.add(BillDetail(it.toString())) },
                        )
                    }
                }
                entry<BillDetail> { key ->
                    financeState.bills.firstOrNull { it.id.toString() == key.id }?.let { bill ->
                        val linkedTitle = bill.procurementId?.let { pid ->
                            financeState.procurements.firstOrNull { it.id == pid }?.title
                        }
                        BillDetailScreen(
                            item = bill,
                            procurementTitle = linkedTitle,
                            procurements = financeState.procurements,
                            onBack = { financeStack.removeLastOrNull() },
                            onStatus = { financeStack.add(StatusTimeline(StatusTargetType.BILL.name, bill.id.toString())) },
                            onNotify = { financeStack.add(NotifyTarget(StatusTargetType.BILL.name, bill.id.toString())) },
                            onCancel = { financeViewModel.cancelBill(bill.id) },
                            onEdit = { financeViewModel.updateBill(bill.id, it) },
                            onOpenProcurement = { financeStack.add(ProcurementDetail(it.toString())) },
                        )
                    }
                }
                entry<PrHome> { PosterListScreen({ prStack.add(PosterDetail(it.toString())) }, postersViewModel) }
                entry<PosterDetail> { key ->
                    posters.firstOrNull { it.id.toString() == key.id }?.let { poster ->
                        PosterDetailScreen(
                            poster = poster,
                            onBack = { prStack.removeLastOrNull() },
                            onStatus = { prStack.add(StatusTimeline(StatusTargetType.POSTER.name, poster.id.toString())) },
                            onNotify = { prStack.add(NotifyTarget(StatusTargetType.POSTER.name, poster.id.toString())) },
                            onSubmit = { postersViewModel.submit(poster.id) },
                            onApprove = { postersViewModel.approve(poster.id) },
                            onReject = { postersViewModel.reject(poster.id, it) },
                            onCancel = { postersViewModel.cancel(poster.id) },
                            onEdit = { postersViewModel.update(poster.id, it) },
                            onComment = { postersViewModel.addComment(poster.id, it) },
                        )
                    }
                }
            },
        )
    }

    if (showAccount) {
        ModalBottomSheet(
            onDismissRequest = { showAccount = false },
            sheetState = accountSheetState,
        ) {
            AccountSheet(
                session = session,
                onDismiss = { showAccount = false },
            )
        }
    }
}
