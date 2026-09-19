package com.ashapps.convene.ui.main

import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteScaffold
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.ui.NavDisplay
import com.ashapps.convene.di.ConveneSession
import com.ashapps.convene.navigation.*
import com.ashapps.convene.ui.features.*
import java.util.UUID

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainTabsScreen(
    session: ConveneSession,
    modifier: Modifier = Modifier,
) {
    var selectedTab by rememberSaveable { mutableStateOf(MainTab.Hub) }
    var showAccount by remember { mutableStateOf(false) }
    val accountSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    val hubStack = rememberNavBackStack(HubHome)
    val transportStack = rememberNavBackStack(TransportHome)
    val stayStack = rememberNavBackStack(StayHome)
    val financeStack = rememberNavBackStack(FinanceHome)
    val prStack = rememberNavBackStack(PrHome)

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
    val tasks by transportViewModel.tasks.collectAsStateWithLifecycle()
    val stayState by stayViewModel.state.collectAsStateWithLifecycle()
    val financeState by financeViewModel.state.collectAsStateWithLifecycle()
    val posters by postersViewModel.posters.collectAsStateWithLifecycle()
    val eventEntries by entriesViewModel.entries.collectAsStateWithLifecycle()

    NavigationSuiteScaffold(
        modifier = modifier,
        navigationSuiteItems = {
            MainTab.entries.forEach { tab ->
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
            entryProvider = entryProvider {
                entry<HubHome> {
                    HubScreen(
                        onStaff = { hubStack.add(StaffDirectory) },
                        onAccount = { showAccount = true },
                        onAllVenues = { hubStack.add(AllVenues) },
                        onAllEvents = { hubStack.add(AllEvents) },
                        onVenue = { hubStack.add(VenueDetail(it.toString())) },
                        onEvent = { hubStack.add(EventDetail(it.toString())) },
                        viewModel = hubViewModel,
                    )
                }
                entry<StaffDirectory> { StaffDirectoryScreen(onBack = { hubStack.removeLastOrNull() }) }
                entry<AllVenues> { AllVenuesScreen(hubState.venues, { hubStack.removeLastOrNull() }) { hubStack.add(VenueDetail(it.toString())) } }
                entry<AllEvents> { AllEventsScreen(hubState.events, { hubStack.removeLastOrNull() }) { hubStack.add(EventDetail(it.toString())) } }
                entry<VenueDetail> { key ->
                    val venue = hubState.venues.firstOrNull { it.id.toString() == key.id }
                    if (venue != null) VenueDetailScreen(venue, hubState.events.map { it.event }.filter { it.venueId == venue.id }, { hubStack.removeLastOrNull() }) { hubStack.add(EventDetail(it.toString())) }
                }
                entry<EventDetail> { key ->
                    val item = hubState.events.firstOrNull { it.event.id.toString() == key.id }
                    if (item != null) EventDetailScreen(item, eventEntries.size, { hubStack.removeLastOrNull() }) { hubStack.add(EventEntries(key.id)) }
                }
                entry<EventEntries> { key ->
                    val id = UUID.fromString(key.id)
                    LaunchedEffect(id) { entriesViewModel.load(id) }
                    EventEntriesScreen(eventEntries, { hubStack.removeLastOrNull() }, entriesViewModel::add, entriesViewModel::remove)
                }
                entry<TransportHome> { CabsAdminScreen({ transportStack.add(TransportDetail(it.toString())) }, transportViewModel) }
                entry<TransportDetail> { key ->
                    tasks.firstOrNull { it.id.toString() == key.id }?.let { task ->
                        TransportDetailScreen(task, { transportStack.removeLastOrNull() }, { transportViewModel.assign(task.id, it) }, { transportViewModel.complete(task.id) }, { transportViewModel.cancel(task.id) })
                    }
                }
                entry<StayHome> { StayHomeScreen({ stayStack.add(PoolDetail(it.toString())) }, stayViewModel) }
                entry<PoolDetail> { key ->
                    stayState.pools.firstOrNull { it.id.toString() == key.id }?.let { pool ->
                        PoolDetailScreen(pool, { stayStack.removeLastOrNull() }) { stayStack.add(RoomDetail(pool.id.toString(), it.toString())) }
                    }
                }
                entry<RoomDetail> { key ->
                    stayState.pools.firstOrNull { it.id.toString() == key.poolId }?.rooms?.firstOrNull { it.id.toString() == key.roomId }?.let {
                        RoomDetailScreen(it) { stayStack.removeLastOrNull() }
                    }
                }
                entry<FinanceHome> { FinanceHomeScreen({ financeStack.add(ProcurementDetail(it.toString())) }, { financeStack.add(BillDetail(it.toString())) }, financeViewModel) }
                entry<ProcurementDetail> { key -> financeState.procurements.firstOrNull { it.id.toString() == key.id }?.let { ProcurementDetailScreen(it) { financeStack.removeLastOrNull() } } }
                entry<BillDetail> { key -> financeState.bills.firstOrNull { it.id.toString() == key.id }?.let { BillDetailScreen(it) { financeStack.removeLastOrNull() } } }
                entry<PrHome> { PosterListScreen({ prStack.add(PosterDetail(it.toString())) }, postersViewModel) }
                entry<PosterDetail> { key -> posters.firstOrNull { it.id.toString() == key.id }?.let { PosterDetailScreen(it) { prStack.removeLastOrNull() } } }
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
