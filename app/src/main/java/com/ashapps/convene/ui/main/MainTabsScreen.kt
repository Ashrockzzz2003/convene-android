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
import com.ashapps.convene.ui.components.ConveneModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteScaffold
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
import com.ashapps.convene.access.AccessRules.OrgSlug
import com.ashapps.convene.data.remote.OrgCatalog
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
import com.ashapps.convene.ui.posters.PosterFormSheet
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
    val canEventWrite = remember(user) {
        user?.let { AccessRules.run { it.canEventWrite() } } == true
    }
    val canOpenStaff = remember(user) {
        user?.let { AccessRules.run { it.canStaffReadAnywhere() } } == true
    }

    var selectedTab by rememberSaveable { mutableStateOf(MainTab.Hub) }
    LaunchedEffect(visibleTabs) {
        if (visibleTabs.isNotEmpty() && selectedTab !in visibleTabs) {
            selectedTab = visibleTabs.first()
        }
    }
    var showAccount by remember { mutableStateOf(false) }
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
            ConveneModalBottomSheet(
                onDismissRequest = { showAccount = false },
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

    // Fresh ViewModels after sign-out (Activity ViewModelStore is cleared on logout).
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
    val posterState by postersViewModel.state.collectAsStateWithLifecycle()
    val posters = posterState.posters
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
                        canCreateEvent = canEventWrite,
                        viewModel = hubViewModel,
                    )
                }
                entry<StaffDirectory> {
                    StaffDirectoryScreen(
                        onBack = { currentStack.removeLastOrNull() },
                    )
                }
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
                    AllEventsScreen(
                        events = hubState.events,
                        venues = hubState.venues,
                        onBack = { hubStack.removeLastOrNull() },
                        onEvent = { hubStack.add(EventDetail(it.toString())) },
                        canCreateEvent = canEventWrite,
                        viewModel = hubViewModel,
                    )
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
                            onPosters = { hubStack.add(VenuePosters(venue.id.toString())) },
                            onProposePoster = { hubStack.add(ProposePoster(venueId = venue.id.toString())) },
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
                            venues = hubState.venues,
                            entryCount = eventEntries.size,
                            onBack = { hubStack.removeLastOrNull() },
                            onEntries = { hubStack.add(EventEntries(key.id)) },
                            onStatus = { hubStack.add(StatusTimeline(StatusTargetType.EVENT.name, key.id)) },
                            onStaff = { hubStack.add(StaffAssignments(StatusTargetType.EVENT.name, key.id)) },
                            onNotify = { hubStack.add(NotifyTarget(StatusTargetType.EVENT.name, key.id)) },
                            onPosters = { hubStack.add(EventPosters(key.id)) },
                            onProposePoster = {
                                hubStack.add(
                                    ProposePoster(
                                        venueId = item.event.venueId.toString(),
                                        eventId = key.id,
                                    ),
                                )
                            },
                            canEditEvent = canEventWrite,
                            viewModel = hubViewModel,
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
                entry<VenuePosters> { key ->
                    val venueId = UUID.fromString(key.venueId)
                    val venueName = hubState.venues.firstOrNull { it.id == venueId }?.name
                        ?: "Venue"
                    LaunchedEffect(venueId) { postersViewModel.load(venueId = venueId) }
                    PosterListScreen(
                        onPoster = { hubStack.add(PosterDetail(it.toString())) },
                        viewModel = postersViewModel,
                        title = "Hub › Posters",
                        subtitle = venueName,
                        onBack = { hubStack.removeLastOrNull() },
                    )
                }
                entry<EventPosters> { key ->
                    val eventId = UUID.fromString(key.eventId)
                    val eventItem = hubState.events.firstOrNull { it.event.id == eventId }
                    val eventName = eventItem?.event?.name ?: "Event"
                    LaunchedEffect(eventId) { postersViewModel.load(eventId = eventId) }
                    PosterListScreen(
                        onPoster = { hubStack.add(PosterDetail(it.toString())) },
                        viewModel = postersViewModel,
                        title = "Hub › Posters",
                        subtitle = eventName,
                        onBack = { hubStack.removeLastOrNull() },
                    )
                }
                entry<ProposePoster> { key ->
                    val venue = hubState.venues.firstOrNull { it.id.toString() == key.venueId }
                    val event = hubState.events.firstOrNull { it.event.id.toString() == key.eventId }
                    com.ashapps.convene.ui.components.ConveneModalBottomSheet(
                        onDismissRequest = { hubStack.removeLastOrNull() },
                    ) {
                        PosterFormSheet(
                            initial = com.ashapps.convene.data.model.PosterDraft(
                                title = "",
                                details = "",
                                posterType = com.ashapps.convene.data.model.PosterType.BANNER,
                                venueId = key.venueId?.let { UUID.fromString(it) },
                                eventId = key.eventId?.let { UUID.fromString(it) },
                                venueName = venue?.name.orEmpty(),
                                eventName = event?.event?.name,
                                lockVenueEvent = true,
                            ),
                            venues = posterState.venues,
                            events = posterState.events,
                            canPickVenue = false,
                            title = "Propose poster",
                            onSave = { draft ->
                                postersViewModel.create(draft)
                                hubStack.removeLastOrNull()
                            },
                        )
                    }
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
                    StaffAssignmentsScreen(
                        type = key.type,
                        id = key.id,
                        onBack = { currentStack.removeLastOrNull() },
                    )
                }
                entry<TransportHome> {
                    CabsAdminScreen(
                        onTask = { transportStack.add(TransportDetail(it.toString())) },
                        viewModel = transportViewModel,
                        onStaff = if (canOpenStaff) {
                            { transportStack.add(StaffDirectory) }
                        } else {
                            null
                        },
                        onAccount = { showAccount = true },
                    )
                }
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
                entry<StayHome> {
                    StayHomeScreen(
                        onPool = { stayStack.add(PoolDetail(it.toString())) },
                        viewModel = stayViewModel,
                        onStaff = if (canOpenStaff) {
                            { stayStack.add(StaffDirectory) }
                        } else {
                            null
                        },
                        onAccount = { showAccount = true },
                    )
                }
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
                entry<FinanceHome> {
                    FinanceHomeScreen(
                        onProcurement = { financeStack.add(ProcurementDetail(it.toString())) },
                        onBill = { financeStack.add(BillDetail(it.toString())) },
                        viewModel = financeViewModel,
                        onStaff = if (canOpenStaff) {
                            { financeStack.add(StaffDirectory) }
                        } else {
                            null
                        },
                        onAccount = { showAccount = true },
                    )
                }
                entry<ProcurementDetail> { key ->
                    val id = UUID.fromString(key.id)
                    LaunchedEffect(id) { financeViewModel.loadProcurement(id) }
                    val item = financeState.selectedProcurement?.takeIf { it.id == id }
                        ?: financeState.procurements.firstOrNull { it.id == id }
                    if (item != null) {
                        val linked = item.bills.ifEmpty {
                            financeState.bills.filter { bill -> bill.procurementId == item.id }
                        }
                        ProcurementDetailScreen(
                            item = item,
                            linkedBills = linked,
                            canWrite = financeState.canWrite,
                            canApprove = financeViewModel.canActOnProcurement(item),
                            canBillWrite = financeState.canBillWrite,
                            staff = financeState.staff,
                            financeStaff = financeViewModel.staffForOrg(OrgCatalog.bySlug[OrgSlug.Finance]),
                            verticalStaff = financeViewModel.staffForOrg(item.verticalOrgId),
                            uploading = financeState.uploading,
                            errorMessage = financeState.errorMessage,
                            onBack = { financeStack.removeLastOrNull() },
                            onStatus = {
                                financeStack.add(StatusTimeline(StatusTargetType.PROCUREMENT.name, item.id.toString()))
                            },
                            onNotify = {
                                financeStack.add(NotifyTarget(StatusTargetType.PROCUREMENT.name, item.id.toString()))
                            },
                            onSubmit = { financeViewModel.submitProcurement(item.id, it) },
                            onApprove = { financeViewModel.approveProcurement(item.id) },
                            onReject = { financeViewModel.rejectProcurement(item.id, it) },
                            onCancel = { financeViewModel.cancelProcurement(item.id) },
                            onComment = { financeViewModel.addComment(item.id, it) },
                            onRemoveComment = { financeViewModel.removeComment(item.id, it) },
                            onOpenBill = { financeStack.add(BillDetail(it.toString())) },
                            onUploadBill = { financeViewModel.uploadBill(it) },
                        )
                    }
                }
                entry<BillDetail> { key ->
                    val id = UUID.fromString(key.id)
                    LaunchedEffect(id) { financeViewModel.loadBill(id) }
                    val bill = financeState.selectedBill?.takeIf { it.id == id }
                        ?: financeState.bills.firstOrNull { it.id == id }
                    if (bill != null) {
                        val parent = bill.procurementId?.let { pid ->
                            financeState.procurements.firstOrNull { it.id == pid }
                        }
                        BillDetailScreen(
                            item = bill,
                            procurementTitle = parent?.title,
                            canApprove = financeViewModel.canActOnBill(bill),
                            canBillWrite = financeState.canBillWrite,
                            financeStaff = financeViewModel.staffForOrg(OrgCatalog.bySlug[OrgSlug.Finance]),
                            verticalStaff = financeViewModel.staffForOrg(parent?.verticalOrgId),
                            errorMessage = financeState.errorMessage,
                            onBack = { financeStack.removeLastOrNull() },
                            onStatus = {
                                financeStack.add(StatusTimeline(StatusTargetType.BILL.name, bill.id.toString()))
                            },
                            onNotify = {
                                financeStack.add(NotifyTarget(StatusTargetType.BILL.name, bill.id.toString()))
                            },
                            onSubmit = { financeViewModel.submitBill(bill.id, it) },
                            onApprove = { financeViewModel.approveBill(bill.id) },
                            onReject = { financeViewModel.rejectBill(bill.id, it) },
                            onDelete = { financeViewModel.deleteBill(bill.id) },
                            onOpenProcurement = { financeStack.add(ProcurementDetail(it.toString())) },
                        )
                    }
                }
                entry<PrHome> {
                    LaunchedEffect(Unit) { postersViewModel.load(venueId = null, eventId = null) }
                    PosterListScreen(
                        onPoster = { prStack.add(PosterDetail(it.toString())) },
                        viewModel = postersViewModel,
                        onStaff = if (canOpenStaff) {
                            { prStack.add(StaffDirectory) }
                        } else {
                            null
                        },
                        onAccount = { showAccount = true },
                    )
                }
                entry<PosterDetail> { key ->
                    val id = UUID.fromString(key.id)
                    LaunchedEffect(id) { postersViewModel.loadDetail(id) }
                    val poster = posterState.selected?.takeIf { it.id == id }
                        ?: posters.firstOrNull { it.id == id }
                    if (poster != null) {
                        PosterDetailScreen(
                            poster = poster,
                            versions = posterState.versions,
                            canWrite = posterState.canWrite,
                            canReview = posterState.canReview,
                            canActOnReview = posterState.canActOnReview(poster),
                            uploading = posterState.uploading,
                            errorMessage = posterState.errorMessage,
                            onBack = { currentStack.removeLastOrNull() },
                            onStatus = {
                                currentStack.add(StatusTimeline(StatusTargetType.POSTER.name, poster.id.toString()))
                            },
                            onNotify = {
                                currentStack.add(NotifyTarget(StatusTargetType.POSTER.name, poster.id.toString()))
                            },
                            onStaff = {
                                currentStack.add(StaffAssignments(StatusTargetType.POSTER.name, poster.id.toString()))
                            },
                            onSubmit = { postersViewModel.submit(poster.id) },
                            onApprove = { postersViewModel.approve(poster.id) },
                            onReject = { postersViewModel.reject(poster.id, it) },
                            onCancel = { postersViewModel.cancel(poster.id) },
                            onEdit = { postersViewModel.update(poster.id, it) },
                            onComment = { postersViewModel.addComment(poster.id, it) },
                            onUpload = { bytes, name, mime, kind, dims ->
                                postersViewModel.upload(poster.id, bytes, name, mime, kind, dims)
                            },
                            onAddReviewers = { postersViewModel.addReviewers(poster.id, it) },
                            onRemoveReviewer = { postersViewModel.removeReviewer(poster.id, it) },
                            onRefreshAttachment = { attachmentId, onUrl ->
                                postersViewModel.refreshAttachment(poster.id, attachmentId) { download ->
                                    onUrl(download.downloadUrl)
                                }
                            },
                        )
                    }
                }
            },
        )
    }

    if (showAccount) {
        ConveneModalBottomSheet(
            onDismissRequest = { showAccount = false },
        ) {
            AccountSheet(
                session = session,
                onDismiss = { showAccount = false },
            )
        }
    }
}
