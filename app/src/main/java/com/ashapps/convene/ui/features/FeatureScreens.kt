package com.ashapps.convene.ui.features

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ashapps.convene.data.model.*
import com.ashapps.convene.ui.components.ConvenePullRefresh
import com.ashapps.convene.ui.components.ReviewProgressRail
import com.ashapps.convene.ui.components.SectionHeader
import com.ashapps.convene.ui.components.StatusCapsule
import java.util.UUID

private val pagePadding = 16.dp

@Composable private fun EmptyState(message: String) {
    Box(Modifier.fillMaxWidth().padding(32.dp)) { Text(message, color = MaterialTheme.colorScheme.onSurfaceVariant) }
}

@Composable private fun SearchField(value: String, onValueChange: (String) -> Unit, placeholder: String = "Search") {
    OutlinedTextField(value, onValueChange, Modifier.fillMaxWidth(), placeholder = { Text(placeholder) }, singleLine = true)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StaffDirectoryScreen(onBack: () -> Unit, viewModel: StaffViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var editing by remember { mutableStateOf<StaffMember?>(null) }
    var showEditor by remember { mutableStateOf(false) }
    Scaffold(topBar = { TopAppBar(title = { Text("Staff") }, navigationIcon = { IconButton(onBack) { Icon(Icons.Default.ArrowBack, "Back") } }, actions = {
        IconButton({ editing = null; showEditor = true }) { Icon(Icons.Default.Add, "Add staff") }
    }) }) { padding ->
        LazyColumn(Modifier.fillMaxSize().padding(padding), contentPadding = PaddingValues(pagePadding), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            item { SearchField(state.query, viewModel::search, "Search staff") }
            if (state.members.isEmpty() && !state.loading) item { EmptyState("No staff members match this search.") }
            items(state.members, key = { it.id }) { member ->
                Card(Modifier.fillMaxWidth().clickable { editing = member; showEditor = true }) {
                    Column(Modifier.padding(pagePadding)) {
                        Text(member.name, style = MaterialTheme.typography.titleMedium)
                        Text(member.email, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(member.category.name.replace('_', ' ').lowercase().replaceFirstChar(Char::uppercase))
                    }
                }
            }
        }
    }
    if (showEditor) ModalBottomSheet(onDismissRequest = { showEditor = false }) {
        StaffEditorSheet(editing, { showEditor = false }, { viewModel.save(it); showEditor = false }, editing?.let { { viewModel.delete(it.id); showEditor = false } })
    }
}

@Composable
fun StaffEditorSheet(member: StaffMember?, onDismiss: () -> Unit, onSave: (StaffMember) -> Unit, onDelete: (() -> Unit)? = null) {
    var name by remember(member) { mutableStateOf(member?.name.orEmpty()) }
    var email by remember(member) { mutableStateOf(member?.email.orEmpty()) }
    Column(Modifier.fillMaxWidth().padding(pagePadding), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(if (member == null) "Add Staff Member" else "Edit Staff Member", style = MaterialTheme.typography.headlineSmall)
        OutlinedTextField(name, { name = it }, Modifier.fillMaxWidth(), label = { Text("Name") })
        OutlinedTextField(email, { email = it }, Modifier.fillMaxWidth(), label = { Text("Email") })
        Button({ onSave(member?.copy(name = name, email = email) ?: StaffMember(name = name, email = email, category = StaffCategory.OTHER)) }, enabled = name.isNotBlank() && email.contains('@'), modifier = Modifier.fillMaxWidth()) { Text("Save") }
        if (onDelete != null) TextButton(onDelete, Modifier.fillMaxWidth()) { Text("Delete", color = MaterialTheme.colorScheme.error) }
        TextButton(onDismiss, Modifier.fillMaxWidth()) { Text("Cancel") }
        Spacer(Modifier.height(20.dp))
    }
}

@Composable
fun StaffAssignmentsScreen(assignments: List<StaffAssignment>, staff: List<StaffMember>) {
    LazyColumn(contentPadding = PaddingValues(pagePadding), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        item { Text("Staff Assignments", style = MaterialTheme.typography.headlineSmall) }
        items(assignments) { assignment ->
            val name = staff.firstOrNull { it.id == assignment.staffId }?.name ?: "Unassigned"
            ListItem(headlineContent = { Text(assignment.role) }, supportingContent = { Text(name) }, trailingContent = { Text(assignment.status.name) })
        }
        if (assignments.isEmpty()) item { EmptyState("No staff assignments yet.") }
    }
}

@Composable
fun StatusTimelineEditorScreen(entries: List<StatusUpdateEntry>, onAdd: (String) -> Unit, onDelete: (StatusUpdateEntry) -> Unit) {
    var message by remember { mutableStateOf("") }
    LazyColumn(contentPadding = PaddingValues(pagePadding), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        item { Text("Status Timeline", style = MaterialTheme.typography.headlineSmall) }
        item { OutlinedTextField(message, { message = it }, Modifier.fillMaxWidth(), label = { Text("New update") }) }
        item { Button({ onAdd(message); message = "" }, enabled = message.isNotBlank()) { Text("Post update") } }
        items(entries, key = { it.id }) { entry ->
            ListItem(headlineContent = { Text(entry.message) }, supportingContent = { Text(entry.authorName ?: "Convene") }, trailingContent = {
                if (entry.source == StatusSource.MANUAL) TextButton({ onDelete(entry) }) { Text("Delete") }
            })
        }
    }
}

@Composable
fun NotifyScreen(scope: NotificationScope, viewModel: NotifyViewModel = hiltViewModel()) {
    val history by viewModel.records.collectAsStateWithLifecycle()
    var subject by remember { mutableStateOf("") }; var message by remember { mutableStateOf("") }
    LaunchedEffect(scope) { viewModel.load(scope) }
    LazyColumn(contentPadding = PaddingValues(pagePadding), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item { Text("Notify", style = MaterialTheme.typography.headlineSmall) }
        item { OutlinedTextField(subject, { subject = it }, Modifier.fillMaxWidth(), label = { Text("Subject") }) }
        item { OutlinedTextField(message, { message = it }, Modifier.fillMaxWidth(), label = { Text("Message") }, minLines = 3) }
        item { Button({ viewModel.send(NotificationDraft(subject, message), scope); subject = ""; message = "" }, enabled = subject.isNotBlank() && message.isNotBlank(), modifier = Modifier.fillMaxWidth()) { Text("Send notification") } }
        item { SectionHeader("History", history.size) }
        items(history) { ListItem(headlineContent = { Text(it.subject) }, supportingContent = { Text(it.message) }) }
        if (history.isEmpty()) item { EmptyState("No notifications sent yet.") }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HubScreen(
    onStaff: () -> Unit,
    onAccount: () -> Unit,
    onAllVenues: () -> Unit,
    onAllEvents: () -> Unit,
    onVenue: (UUID) -> Unit,
    onEvent: (UUID) -> Unit,
    viewModel: HubViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val q = state.query
    val venues = state.venues.filter { q.isBlank() || it.name.contains(q, true) }
    val events = state.events.filter { q.isBlank() || it.event.name.contains(q, true) || it.venueName.contains(q, true) }
    Scaffold(topBar = { TopAppBar(title = { Text("Hub") }, actions = {
        IconButton(onStaff) { Icon(Icons.Default.People, "Staff directory") }
        IconButton(onAccount) { Icon(Icons.Default.Person, "Account") }
    }) }) { padding ->
        ConvenePullRefresh(state.refreshing, viewModel::load, Modifier.fillMaxSize().padding(padding)) {
            LazyColumn(contentPadding = PaddingValues(pagePadding), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                item { SearchField(q, viewModel::search, "Search venues and events") }
                item { SectionHeader("Venues", venues.size, onAllVenues) }
                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        items(venues, key = { it.id }) { venue -> VenueCard(venue, Modifier.width(180.dp).clickable { onVenue(venue.id) }) }
                    }
                }
                item { SectionHeader("Upcoming Events", events.size, onAllEvents) }
                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        items(events, key = { it.event.id }) { event -> EventCard(event, Modifier.width(220.dp).clickable { onEvent(event.event.id) }) }
                    }
                }
                if (venues.isEmpty() && events.isEmpty()) item { EmptyState("No venues or events match your search.") }
            }
        }
    }
}

@Composable private fun VenueCard(venue: Venue, modifier: Modifier = Modifier) {
    Card(modifier) { Column(Modifier.padding(pagePadding), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(venue.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        Text(venue.description, style = MaterialTheme.typography.bodySmall, maxLines = 3)
        StatusCapsule(venue.venueType.name, MaterialTheme.colorScheme.primary)
    } }
}
@Composable private fun EventCard(item: HubEventItem, modifier: Modifier = Modifier) {
    Card(modifier) { Column(Modifier.padding(pagePadding), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(item.event.name, style = MaterialTheme.typography.titleMedium)
        Text(item.venueName, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text("${item.event.speakerCount} speakers")
        Text(item.event.statusSummary, style = MaterialTheme.typography.bodySmall)
    } }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable fun AllVenuesScreen(venues: List<Venue>, onBack: () -> Unit, onVenue: (UUID) -> Unit) =
    SimpleListScaffold("All Venues", onBack) { LazyColumn(contentPadding = PaddingValues(pagePadding), verticalArrangement = Arrangement.spacedBy(10.dp)) { items(venues) { VenueCard(it, Modifier.fillMaxWidth().clickable { onVenue(it.id) }) } } }

@OptIn(ExperimentalMaterial3Api::class)
@Composable fun AllEventsScreen(events: List<HubEventItem>, onBack: () -> Unit, onEvent: (UUID) -> Unit) =
    SimpleListScaffold("All Events", onBack) { LazyColumn(contentPadding = PaddingValues(pagePadding), verticalArrangement = Arrangement.spacedBy(10.dp)) { items(events) { EventCard(it, Modifier.fillMaxWidth().clickable { onEvent(it.event.id) }) } } }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VenueDetailScreen(venue: Venue, events: List<VenueEvent>, onBack: () -> Unit, onEvent: (UUID) -> Unit) {
    SimpleListScaffold(venue.name, onBack) {
        LazyColumn(contentPadding = PaddingValues(pagePadding), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item { Text(venue.description); Text(venue.latestStatusUpdate.message, color = MaterialTheme.colorScheme.onSurfaceVariant) }
            item { SectionHeader("Events", events.size) }
            items(events) { event -> EventCard(HubEventItem(event, venue.name), Modifier.fillMaxWidth().clickable { onEvent(event.id) }) }
            if (events.isEmpty()) item { EmptyState("No events scheduled at this venue.") }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EventDetailScreen(item: HubEventItem, entryCount: Int, onBack: () -> Unit, onEntries: () -> Unit) {
    SimpleListScaffold(item.event.name, onBack) {
        Column(Modifier.padding(pagePadding), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(item.venueName, style = MaterialTheme.typography.titleMedium)
            Text(item.event.description)
            StatusCapsule(item.event.statusSummary, MaterialTheme.colorScheme.primary)
            Button(onEntries, Modifier.fillMaxWidth()) { Text("Event Entries ($entryCount)") }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EventEntriesScreen(entries: List<EventEntry>, onBack: () -> Unit, onAdd: (EventEntryDraft) -> Unit, onRemove: (UUID) -> Unit) {
    var showAdd by remember { mutableStateOf(false) }
    Scaffold(topBar = { TopAppBar(title = { Text("Event Entries") }, navigationIcon = { IconButton(onBack) { Icon(Icons.Default.ArrowBack, "Back") } }, actions = { IconButton({ showAdd = true }) { Icon(Icons.Default.Add, "Add entry") } }) }) { padding ->
        LazyColumn(Modifier.padding(padding), contentPadding = PaddingValues(pagePadding)) {
            items(entries, key = { it.id }) { entry -> ListItem(headlineContent = { Text(entry.attendeeName) }, supportingContent = { Text(entry.organization ?: entry.kind.name) }, trailingContent = { TextButton({ onRemove(entry.id) }) { Text("Remove") } }) }
            if (entries.isEmpty()) item { EmptyState("No guests checked in yet.") }
        }
    }
    if (showAdd) ModalBottomSheet(onDismissRequest = { showAdd = false }) {
        EventEntrySheet { onAdd(it); showAdd = false }
    }
}

@Composable private fun EventEntrySheet(onAdd: (EventEntryDraft) -> Unit) {
    var name by remember { mutableStateOf("") }; var org by remember { mutableStateOf("") }
    Column(Modifier.padding(pagePadding), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("Add walk-in", style = MaterialTheme.typography.headlineSmall)
        OutlinedTextField(name, { name = it }, Modifier.fillMaxWidth(), label = { Text("Attendee name") })
        OutlinedTextField(org, { org = it }, Modifier.fillMaxWidth(), label = { Text("Organization") })
        Button({ onAdd(EventEntryDraft(name, organization = org)) }, enabled = name.isNotBlank(), modifier = Modifier.fillMaxWidth()) { Text("Check in") }
        Spacer(Modifier.height(20.dp))
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CabsAdminScreen(onTask: (UUID) -> Unit, viewModel: TransportViewModel = hiltViewModel()) {
    val tasks by viewModel.tasks.collectAsStateWithLifecycle(); var filter by remember { mutableStateOf("") }; var showCreate by remember { mutableStateOf(false) }
    val visible = tasks.filter { filter.isBlank() || it.title.contains(filter, true) || it.status.name.contains(filter, true) }
    Scaffold(topBar = { TopAppBar(title = { Text("Transport") }, actions = { IconButton({ showCreate = true }) { Icon(Icons.Default.Add, "New cab task") } }) }) { padding ->
        LazyColumn(Modifier.padding(padding), contentPadding = PaddingValues(pagePadding), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            item { SearchField(filter, { filter = it }, "Filter cabs") }
            items(visible, key = { it.id }) { task -> CabCard(task, Modifier.clickable { onTask(task.id) }) }
            if (visible.isEmpty()) item { EmptyState("No cab requests match this filter.") }
        }
    }
    if (showCreate) ModalBottomSheet(onDismissRequest = { showCreate = false }) { CreateCabTaskSheet { viewModel.create(it); showCreate = false } }
}

@Composable private fun CabCard(task: CabTask, modifier: Modifier = Modifier) {
    Card(modifier.fillMaxWidth()) { Column(Modifier.padding(pagePadding), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) { Text(task.title, style = MaterialTheme.typography.titleMedium); StatusCapsule(task.status.name, when (task.status) { TransportRequestStatus.NEW -> Color(0xFFF57C00); TransportRequestStatus.ALLOTTED -> Color(0xFF1976D2); TransportRequestStatus.DONE -> Color(0xFF388E3C); TransportRequestStatus.CANCELLED -> Color.Gray }) }
        Text(task.pickupLocation.name.replace('_', ' '))
        task.fleet?.let { Text("${it.carModel} · ${it.registrationNumber}") }
    } }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TransportDetailScreen(task: CabTask, onBack: () -> Unit, onAssign: (TransportFleetAssignment) -> Unit, onComplete: () -> Unit, onCancel: () -> Unit) {
    var showAssign by remember { mutableStateOf(false) }
    SimpleListScaffold("Cab Detail", onBack) { Column(Modifier.padding(pagePadding), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        CabCard(task); task.notes?.let { Text(it) }
        if (task.status == TransportRequestStatus.NEW) Button({ showAssign = true }, Modifier.fillMaxWidth()) { Text("Assign cab") }
        if (task.status == TransportRequestStatus.ALLOTTED) Button(onComplete, Modifier.fillMaxWidth()) { Text("Complete trip") }
        if (task.status == TransportRequestStatus.NEW || task.status == TransportRequestStatus.ALLOTTED) OutlinedButton(onCancel, Modifier.fillMaxWidth()) { Text("Cancel request") }
    } }
    if (showAssign) ModalBottomSheet(onDismissRequest = { showAssign = false }) { AssignCabSheet { onAssign(it); showAssign = false } }
}

@Composable fun RequestCabSheet(onSubmit: (CabRequestDraft) -> Unit) = CreateCabTaskSheet(onSubmit)
@Composable fun CreateCabTaskSheet(onSubmit: (CabRequestDraft) -> Unit) {
    var name by remember { mutableStateOf("") }; var notes by remember { mutableStateOf("") }
    Column(Modifier.padding(pagePadding), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("Create Cab Task", style = MaterialTheme.typography.headlineSmall)
        OutlinedTextField(name, { name = it }, Modifier.fillMaxWidth(), label = { Text("Guest name") })
        OutlinedTextField(notes, { notes = it }, Modifier.fillMaxWidth(), label = { Text("Notes") })
        Button({ onSubmit(CabRequestDraft(name, PickupLocation.AIRPORT, System.currentTimeMillis() + 3_600_000, notes)) }, enabled = name.isNotBlank(), modifier = Modifier.fillMaxWidth()) { Text("Create") }
        Spacer(Modifier.height(20.dp))
    }
}
@Composable fun AssignCabSheet(onAssign: (TransportFleetAssignment) -> Unit) {
    var reg by remember { mutableStateOf("") }; var driver by remember { mutableStateOf("") }
    Column(Modifier.padding(pagePadding), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("Assign Cab", style = MaterialTheme.typography.headlineSmall)
        OutlinedTextField(reg, { reg = it }, Modifier.fillMaxWidth(), label = { Text("Registration") })
        OutlinedTextField(driver, { driver = it }, Modifier.fillMaxWidth(), label = { Text("Driver") })
        Button({ onAssign(TransportFleetAssignment(reg, driver, "+91 90000 00000", "Innova")) }, enabled = reg.isNotBlank() && driver.isNotBlank(), modifier = Modifier.fillMaxWidth()) { Text("Assign") }
        Spacer(Modifier.height(20.dp))
    }
}
@Composable fun NotifyTransportSheet() { Text("Notify transport team", Modifier.padding(pagePadding), style = MaterialTheme.typography.headlineSmall) }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StayHomeScreen(onPool: (UUID) -> Unit, viewModel: StayViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle(); var filter by remember { mutableStateOf("") }; var request by remember { mutableStateOf(false) }
    val pools = state.pools.filter { filter.isBlank() || it.name.contains(filter, true) }
    Scaffold(topBar = { TopAppBar(title = { Text("Stay") }) }) { padding ->
        LazyColumn(Modifier.padding(padding), contentPadding = PaddingValues(pagePadding), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            item { Card { Column(Modifier.padding(pagePadding)) { Text("My stay", style = MaterialTheme.typography.titleMedium); Text("${state.myStay.poolName ?: "Not allotted"} · ${state.myStay.roomNumber ?: ""}"); TextButton({ request = true }) { Text("Request stay") } } } }
            item { SearchField(filter, { filter = it }, "Filter pools") }
            item { SectionHeader("Accommodation Pools", pools.size) }
            items(pools, key = { it.id }) { pool -> PoolCard(pool, Modifier.clickable { onPool(pool.id) }) }
            if (pools.isEmpty()) item { EmptyState("No accommodation pools match this filter.") }
        }
    }
    if (request) ModalBottomSheet(onDismissRequest = { request = false }) { AccommodationRequestSheet { request = false } }
}
@Composable private fun PoolCard(pool: AccommodationPool, modifier: Modifier = Modifier) {
    Card(modifier.fillMaxWidth()) { Column(Modifier.padding(pagePadding), verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Text(pool.name, style = MaterialTheme.typography.titleMedium); Text(pool.location); Text("${pool.allottedCount}/${pool.capacity} allotted"); Text(pool.latestStatus, style = MaterialTheme.typography.bodySmall)
    } }
}
@OptIn(ExperimentalMaterial3Api::class)
@Composable fun PoolDetailScreen(pool: AccommodationPool, onBack: () -> Unit, onRoom: (UUID) -> Unit) = SimpleListScaffold(pool.name, onBack) {
    LazyColumn(contentPadding = PaddingValues(pagePadding), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item { Text(pool.location); Text(pool.latestStatus) }
        items(pool.rooms) { room -> Card(Modifier.fillMaxWidth().clickable { onRoom(room.id) }) { ListItem(headlineContent = { Text("Room ${room.number}") }, supportingContent = { Text("${room.allotments.size}/${room.capacity} allotted · ${room.type.name}") }) } }
    }
}
@OptIn(ExperimentalMaterial3Api::class)
@Composable fun RoomDetailScreen(room: AccommodationRoom, onBack: () -> Unit) = SimpleListScaffold("Room ${room.number}", onBack) {
    LazyColumn(contentPadding = PaddingValues(pagePadding)) {
        item { Text("${room.floor} · ${room.type.name}"); Text("${room.availableBeds} beds available") }
        items(room.allotments) { ListItem(headlineContent = { Text(it.guest.name) }, supportingContent = { Text(it.guest.email) }) }
        if (room.allotments.isEmpty()) item { EmptyState("No guests assigned to this room.") }
    }
}
@Composable fun AccommodationRequestSheet(onDone: () -> Unit) { Column(Modifier.padding(pagePadding)) { Text("Request Stay", style = MaterialTheme.typography.headlineSmall); Text("Your stay request will be sent to the accommodation desk."); Button(onDone, Modifier.fillMaxWidth()) { Text("Submit request") }; Spacer(Modifier.height(20.dp)) } }
@Composable fun AccommodationRoomFormSheet() { Text("Room editor", Modifier.padding(pagePadding), style = MaterialTheme.typography.headlineSmall) }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FinanceHomeScreen(onProcurement: (UUID) -> Unit, onBill: (UUID) -> Unit, viewModel: FinanceViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle(); var tab by remember { mutableIntStateOf(0) }; var addBill by remember { mutableStateOf(false) }
    Scaffold(topBar = { TopAppBar(title = { Text("Finance") }, actions = { if (tab == 1) IconButton({ addBill = true }) { Icon(Icons.Default.Add, "Add bill") } }) }) { padding ->
        Column(Modifier.padding(padding)) {
            SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth().padding(horizontal = pagePadding)) {
                listOf("Procurements", "Bills").forEachIndexed { index, label -> SegmentedButton(index == tab, { tab = index }, SegmentedButtonDefaults.itemShape(index, 2)) { Text(label) } }
            }
            LazyColumn(contentPadding = PaddingValues(pagePadding)) {
                if (tab == 0) items(state.procurements) { item -> ListItem(headlineContent = { Text(item.title) }, modifier = Modifier.clickable { onProcurement(item.id) }, supportingContent = { Text("${item.vendorName} · ${item.amount.formatted()}") }, trailingContent = { Text(item.status.name) }) }
                else items(state.bills) { bill -> ListItem(headlineContent = { Text(bill.billNumber) }, modifier = Modifier.clickable { onBill(bill.id) }, supportingContent = { Text("${bill.vendorName} · ${bill.amount.formatted()}") }, trailingContent = { Text(bill.status.name) }) }
            }
        }
    }
    if (addBill) ModalBottomSheet(onDismissRequest = { addBill = false }) { BillEditor { viewModel.createBill(it); addBill = false } }
}
@OptIn(ExperimentalMaterial3Api::class)
@Composable fun ProcurementDetailScreen(item: FinanceProcurement, onBack: () -> Unit) = SimpleListScaffold(item.title, onBack) {
    Column(Modifier.padding(pagePadding), verticalArrangement = Arrangement.spacedBy(12.dp)) { Text(item.purpose); Text(item.vendorName); Text(item.amount.formatted(), style = MaterialTheme.typography.headlineMedium); ReviewProgressRail(listOf("Draft", "Review", "Approved"), if (item.status == FinanceWorkflowStatus.APPROVED) 2 else 1) }
}
@OptIn(ExperimentalMaterial3Api::class)
@Composable fun BillDetailScreen(item: FinanceBill, onBack: () -> Unit) = SimpleListScaffold(item.billNumber, onBack) {
    Column(Modifier.padding(pagePadding), verticalArrangement = Arrangement.spacedBy(10.dp)) { Text(item.vendorName, style = MaterialTheme.typography.titleLarge); Text(item.amount.formatted(), style = MaterialTheme.typography.headlineMedium); StatusCapsule(item.status.name, MaterialTheme.colorScheme.primary); Text(item.notes) }
}
@Composable fun BillEditor(onSave: (BillDraft) -> Unit) {
    var number by remember { mutableStateOf("") }; var vendor by remember { mutableStateOf("") }; var amount by remember { mutableStateOf("") }
    Column(Modifier.padding(pagePadding), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("New Bill", style = MaterialTheme.typography.headlineSmall)
        OutlinedTextField(number, { number = it }, Modifier.fillMaxWidth(), label = { Text("Bill number") })
        OutlinedTextField(vendor, { vendor = it }, Modifier.fillMaxWidth(), label = { Text("Vendor") })
        OutlinedTextField(amount, { amount = it.filter(Char::isDigit) }, Modifier.fillMaxWidth(), label = { Text("Amount in rupees") })
        Button({ onSave(BillDraft(billNumber = number, vendorName = vendor, amount = Money((amount.toLongOrNull() ?: 0) * 100))) }, enabled = number.isNotBlank() && vendor.isNotBlank(), modifier = Modifier.fillMaxWidth()) { Text("Save bill") }
        Spacer(Modifier.height(20.dp))
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PosterListScreen(onPoster: (UUID) -> Unit, viewModel: PostersViewModel = hiltViewModel()) {
    val posters by viewModel.posters.collectAsStateWithLifecycle(); var showForm by remember { mutableStateOf(false) }
    Scaffold(topBar = { TopAppBar(title = { Text("PR") }, actions = { IconButton({ showForm = true }) { Icon(Icons.Default.Add, "New poster") } }) }) { padding ->
        LazyColumn(Modifier.padding(padding), contentPadding = PaddingValues(pagePadding), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            items(posters, key = { it.id }) { poster -> PosterCard(poster, Modifier.clickable { onPoster(poster.id) }) }
            if (posters.isEmpty()) item { EmptyState("No poster requests yet.") }
        }
    }
    if (showForm) ModalBottomSheet(onDismissRequest = { showForm = false }) { PosterFormSheet { viewModel.create(it); showForm = false } }
}
@Composable private fun PosterCard(poster: Poster, modifier: Modifier = Modifier) {
    Card(modifier.fillMaxWidth()) { Column(Modifier.padding(pagePadding), verticalArrangement = Arrangement.spacedBy(6.dp)) { Text(poster.title, style = MaterialTheme.typography.titleMedium); Text(poster.venueName); Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) { Text(poster.posterType.name); StatusCapsule(poster.status.name, MaterialTheme.colorScheme.primary) } } }
}
@OptIn(ExperimentalMaterial3Api::class)
@Composable fun PosterDetailScreen(poster: Poster, onBack: () -> Unit) = SimpleListScaffold(poster.title, onBack) {
    Column(Modifier.padding(pagePadding), verticalArrangement = Arrangement.spacedBy(12.dp)) { PosterCard(poster); Text(poster.details); ReviewProgressRail(listOf("Draft", "Review", "Approved"), when (poster.status) { PosterStatus.DRAFT -> 0; PosterStatus.IN_REVIEW -> 1; PosterStatus.APPROVED -> 2; else -> 1 }); Text("Requested by ${poster.requestedBy}") }
}
@Composable fun PosterFormSheet(onSave: (PosterDraft) -> Unit) {
    var title by remember { mutableStateOf("") }; var details by remember { mutableStateOf("") }
    Column(Modifier.padding(pagePadding), verticalArrangement = Arrangement.spacedBy(10.dp)) { Text("New Poster", style = MaterialTheme.typography.headlineSmall); OutlinedTextField(title, { title = it }, Modifier.fillMaxWidth(), label = { Text("Title") }); OutlinedTextField(details, { details = it }, Modifier.fillMaxWidth(), label = { Text("Details") }); Button({ onSave(PosterDraft(title, details, PosterType.BANNER, "Main Auditorium")) }, enabled = title.isNotBlank(), modifier = Modifier.fillMaxWidth()) { Text("Save poster") }; Spacer(Modifier.height(20.dp)) }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable private fun SimpleListScaffold(title: String, onBack: () -> Unit, content: @Composable () -> Unit) {
    Scaffold(topBar = { TopAppBar(title = { Text(title) }, navigationIcon = { IconButton(onBack) { Icon(Icons.Default.ArrowBack, "Back") } }) }) { padding -> Box(Modifier.fillMaxSize().padding(padding)) { content() } }
}
