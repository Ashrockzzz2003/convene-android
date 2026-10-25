package com.ashapps.convene.ui.transport

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Hotel
import androidx.compose.material.icons.outlined.LocalTaxi
import androidx.compose.material.icons.outlined.Replay
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import com.ashapps.convene.data.model.LegStatus
import com.ashapps.convene.data.model.SelfAccommodationState
import com.ashapps.convene.data.model.SelfAccommodationStatus
import com.ashapps.convene.data.model.TransportLeg
import com.ashapps.convene.data.model.TransportLocation
import com.ashapps.convene.ui.accommodation.AccommodationRequestSheet
import com.ashapps.convene.ui.components.ConveneModalBottomSheet
import com.ashapps.convene.ui.components.ConveneRootScaffold
import com.ashapps.convene.ui.components.DetailCallout
import com.ashapps.convene.ui.components.DetailHeroCard
import com.ashapps.convene.ui.components.DetailHeroHeader
import com.ashapps.convene.ui.components.StatusTone
import com.ashapps.convene.ui.theme.ConveneSpacing
import com.ashapps.convene.ui.util.formatDay
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private const val TRIP_POLL_MS = 45_000L

/** Home for accounts without a desk: book a cab and follow it until the ride is done. */
@Composable
fun GuestHomeScreen(
    onAccount: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: GuestTripViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    var showBooking by rememberSaveable { mutableStateOf(false) }
    var showStayRequest by rememberSaveable { mutableStateOf(false) }
    var editing by rememberSaveable { mutableStateOf<TransportLeg?>(null) }
    var cancelling by rememberSaveable { mutableStateOf<TransportLeg?>(null) }
    var changing by rememberSaveable { mutableStateOf<TransportLeg?>(null) }
    val now = rememberNow()
    val request = state.request
    val openEditor = { leg: TransportLeg -> viewModel.clearUpdateError(); editing = leg }

    LaunchedEffect(request == null) {
        if (request == null) {
            editing = null
            cancelling = null
            changing = null
        }
    }
    val scope = rememberCoroutineScope()
    // SCHEDULED editors close once a driver is assigned; change-of-plans uses [changing] instead.
    val lockedLeg = listOfNotNull(editing, cancelling).firstOrNull { leg ->
        request?.leg(leg)?.status.let { it == LegStatus.ALLOTTED || it == LegStatus.DONE }
    }
    LaunchedEffect(lockedLeg) {
        val leg = lockedLeg ?: return@LaunchedEffect
        editing = null
        cancelling = null
        scope.launch {
            snackbar.showSnackbar("Driver assigned to your ${leg.noun()}.")
        }
    }

    LaunchedEffect(state.notice) {
        val message = state.notice ?: return@LaunchedEffect
        snackbar.showSnackbar(message)
        viewModel.consumeNotice()
    }

    val lifecycle = LocalLifecycleOwner.current.lifecycle
    LaunchedEffect(lifecycle) {
        var firstResume = true
        lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            if (!firstResume) viewModel.load(quiet = true)
            firstResume = false
            while (true) {
                delay(TRIP_POLL_MS)
                if (viewModel.state.value.request != null) viewModel.load(quiet = true)
            }
        }
    }

    ConveneRootScaffold(
        title = state.firstName.takeIf { it.isNotBlank() }?.let { "Hi, $it" } ?: "Welcome",
        subtitle = if (request != null) "Your trip" else "Cab and stay",
        onRefresh = {
            viewModel.load()
            viewModel.loadStay()
        },
        refreshing = state.refreshing,
        actions = {
            IconButton(onClick = onAccount) { Icon(Icons.Default.Person, contentDescription = "Account") }
        },
        snackbarHost = { SnackbarHost(snackbar) },
        modifier = modifier,
    ) { padding ->
        AnimatedContent(
            targetState = when {
                state.initialLoading -> GuestView.Loading
                request != null -> GuestView.Trip
                state.loadError != null -> GuestView.Error
                else -> GuestView.Empty
            },
            transitionSpec = { fadeIn() togetherWith fadeOut() },
            modifier = Modifier.fillMaxSize().padding(padding),
            label = "guest-home",
        ) { view ->
            LazyColumn(
                Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = ConveneSpacing.lg,
                    end = ConveneSpacing.lg,
                    top = ConveneSpacing.sm,
                    bottom = ConveneSpacing.xxl,
                ),
                verticalArrangement = Arrangement.spacedBy(ConveneSpacing.md),
            ) {
                when (view) {
                    GuestView.Loading -> item(key = "loading") { LoadingCard() }
                    GuestView.Error -> {
                        item(key = "error") {
                            ErrorCard(state.loadError.orEmpty(), onRetry = { viewModel.load() })
                        }
                        item(key = "stay") {
                            GuestStayCard(
                                stay = state.stay,
                                loading = state.stayLoading,
                                requesting = state.stayRequesting,
                                error = state.stayError,
                                onRequest = {
                                    viewModel.clearStayError()
                                    showStayRequest = true
                                },
                            )
                        }
                    }
                    GuestView.Empty -> {
                        item(key = "book") {
                            BookHero(onBook = { viewModel.clearBookingError(); showBooking = true })
                        }
                        item(key = "how") { HowItWorks() }
                        item(key = "stay") {
                            GuestStayCard(
                                stay = state.stay,
                                loading = state.stayLoading,
                                requesting = state.stayRequesting,
                                error = state.stayError,
                                onRequest = {
                                    viewModel.clearStayError()
                                    showStayRequest = true
                                },
                            )
                        }
                    }
                    GuestView.Trip -> if (request != null) {
                        if (state.loadError != null) {
                            item(key = "stale") {
                                DetailCallout("Couldn’t refresh just now — showing your last update.")
                            }
                        }
                        val open = request.trips().filter { it.trip.status.isOpen }
                            .sortedBy { it.trip.expectedAt }
                        val settled = request.trips().filterNot { it.trip.status.isOpen }
                            .sortedByDescending { it.trip.expectedAt }

                        open.forEach { tripItem ->
                            item(key = tripItem.key) {
                                GuestActiveLegCard(
                                    item = tripItem,
                                    now = now,
                                    updating = state.updating,
                                    onChange = { openEditor(tripItem.leg) },
                                    onCancel = { viewModel.clearUpdateError(); cancelling = tripItem.leg },
                                    onChangePlans = {
                                        viewModel.clearUpdateError()
                                        changing = tripItem.leg
                                    },
                                    onWithdrawChange = {
                                        viewModel.withdrawChange(tripItem.leg)
                                    },
                                )
                            }
                        }

                        val missing = TransportLeg.entries.firstOrNull { request.leg(it) == null }
                        if (missing != null) {
                            item(key = "add-${missing.apiName}") {
                                AddLegCard(
                                    leg = missing,
                                    title = if (missing == TransportLeg.DROP) "Need a ride back?" else "Need a ride in?",
                                    body = if (missing == TransportLeg.DROP) {
                                        "Add a drop for when you leave campus."
                                    } else {
                                        "Add a pickup to get to campus."
                                    },
                                    onAdd = { openEditor(missing) },
                                )
                            }
                        }

                        settled.forEachIndexed { index, tripItem ->
                            if (index == 0 || earlierSectionLabel(tripItem.trip.expectedAt, now) !=
                                earlierSectionLabel(settled[index - 1].trip.expectedAt, now)
                            ) {
                                item(key = "earlier-${tripItem.key}") {
                                    TripSectionLabel(earlierSectionLabel(tripItem.trip.expectedAt, now))
                                }
                            }
                            item(key = tripItem.key) {
                                GuestQuietLegCard(
                                    item = tripItem,
                                    now = now,
                                    onRebook = { openEditor(tripItem.leg) },
                                )
                            }
                        }
                        item(key = "stay") {
                            GuestStayCard(
                                stay = state.stay,
                                loading = state.stayLoading,
                                requesting = state.stayRequesting,
                                error = state.stayError,
                                onRequest = {
                                    viewModel.clearStayError()
                                    showStayRequest = true
                                },
                            )
                        }
                    }
                }
            }
        }
    }

    if (showStayRequest) {
        ConveneModalBottomSheet(onDismissRequest = { if (!state.stayRequesting) showStayRequest = false }) {
            AccommodationRequestSheet { draft ->
                viewModel.requestStay(draft) { showStayRequest = false }
            }
        }
    }

    if (showBooking) {
        ConveneModalBottomSheet(onDismissRequest = { if (!state.booking) showBooking = false }) {
            GuestBookingSheet(
                defaultName = state.guestName,
                email = state.guestEmail,
                submitting = state.booking,
                error = state.bookingError,
                onBook = { draft -> viewModel.book(draft) { showBooking = false } },
            )
        }
    }

    val editLeg = editing
    if (editLeg != null && request != null) {
        ConveneModalBottomSheet(onDismissRequest = { if (!state.updating) editing = null }) {
            GuestLegSheet(
                request = request,
                leg = editLeg,
                submitting = state.updating,
                error = state.updateError,
                onSave = { schedule -> viewModel.scheduleLeg(editLeg, schedule) { editing = null } },
            )
        }
    }

    val cancelLeg = cancelling
    if (cancelLeg != null && request != null) {
        GuestCancelLegDialog(
            request = request,
            leg = cancelLeg,
            submitting = state.updating,
            error = state.updateError,
            onConfirm = { reason -> viewModel.cancelLeg(cancelLeg, reason) { cancelling = null } },
            onDismiss = { cancelling = null },
        )
    }

    val changeLeg = changing
    if (changeLeg != null && request != null) {
        ConveneModalBottomSheet(onDismissRequest = { if (!state.updating) changing = null }) {
            GuestChangePlansSheet(
                request = request,
                leg = changeLeg,
                submitting = state.updating,
                error = state.updateError,
                onSubmit = { intent, message, proposed ->
                    viewModel.requestChange(changeLeg, intent, message, proposed) { changing = null }
                },
            )
        }
    }
}

private enum class GuestView { Loading, Error, Empty, Trip }

internal fun TransportLeg.guestPlace(location: TransportLocation): String = placeLine(location, "your map pin")

private fun LegStatus.guestLabel(): String = when (this) {
    LegStatus.SCHEDULED -> "Requested"
    LegStatus.ALLOTTED -> "Driver assigned"
    LegStatus.DONE -> "Completed"
    LegStatus.CANCELLED -> "Cancelled"
}

private fun LegStatus.guestTone(): StatusTone = when (this) {
    LegStatus.SCHEDULED -> StatusTone.Attention
    LegStatus.ALLOTTED -> StatusTone.Positive
    LegStatus.DONE -> StatusTone.Neutral
    LegStatus.CANCELLED -> StatusTone.Critical
}

@Composable
private fun LoadingCard() {
    DetailHeroCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            CircularProgressIndicator(Modifier.size(24.dp), strokeWidth = 2.5.dp)
            Text(
                "Checking your trips…",
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.padding(start = ConveneSpacing.md),
            )
        }
    }
}

@Composable
private fun ErrorCard(message: String, onRetry: () -> Unit) {
    DetailHeroCard {
        Icon(Icons.Outlined.CloudOff, contentDescription = null, tint = MaterialTheme.colorScheme.error)
        Text("We couldn’t load your trips", style = MaterialTheme.typography.titleLarge)
        Text(message, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Button(onClick = onRetry) { Text("Try again") }
    }
}

@Composable
private fun BookHero(onBook: () -> Unit) {
    DetailHeroCard(
        containerColor = MaterialTheme.colorScheme.primaryContainer,
        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
    ) {
        Box(
            Modifier
                .size(56.dp)
                .background(MaterialTheme.colorScheme.primary, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                Icons.Outlined.LocalTaxi,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.size(30.dp),
            )
        }
        Text(
            "Need a ride?",
            style = MaterialTheme.typography.headlineSmallEmphasized,
            modifier = Modifier.padding(top = ConveneSpacing.xs),
        )
        Text(
            "Book a pickup to campus or a drop when you leave — from the airport, railway station, or any spot on the map.",
            style = MaterialTheme.typography.bodyLarge,
        )
        Button(
            onClick = onBook,
            modifier = Modifier.fillMaxWidth().padding(top = ConveneSpacing.xs).height(52.dp),
        ) {
            Icon(Icons.Outlined.LocalTaxi, contentDescription = null, Modifier.size(20.dp))
            Text("Book a cab", Modifier.padding(start = ConveneSpacing.sm))
        }
    }
}

@Composable
private fun GuestStayCard(
    stay: SelfAccommodationStatus,
    loading: Boolean,
    requesting: Boolean,
    error: String?,
    onRequest: () -> Unit,
) {
    val tone = when (stay.state) {
        SelfAccommodationState.ALLOTTED -> StatusTone.Positive
        SelfAccommodationState.REQUESTED -> StatusTone.Attention
        SelfAccommodationState.NOT_REQUESTED -> StatusTone.Neutral
    }
    val headline = when (stay.state) {
        SelfAccommodationState.ALLOTTED ->
            buildString {
                append(stay.poolName ?: "Room assigned")
                stay.roomNumber?.let { append(" · $it") }
            }
        SelfAccommodationState.REQUESTED -> "Stay requested"
        SelfAccommodationState.NOT_REQUESTED -> "Need a room?"
    }
    val body = when (stay.state) {
        SelfAccommodationState.ALLOTTED -> stay.windowLabel() ?: "The desk assigned your room."
        SelfAccommodationState.REQUESTED -> stay.windowLabel() ?: "Waiting for the accommodation desk."
        SelfAccommodationState.NOT_REQUESTED -> "Ask the desk for a room on campus."
    }
    DetailHeroCard {
        DetailHeroHeader(
            title = headline,
            overline = "Stay",
            status = stay.state.name.replace('_', ' '),
            statusTone = tone,
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Outlined.Hotel, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Text(
                body,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = ConveneSpacing.sm),
            )
        }
        error?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium) }
        if (stay.state == SelfAccommodationState.NOT_REQUESTED && !loading) {
            Button(
                onClick = onRequest,
                enabled = !requesting,
                modifier = Modifier.fillMaxWidth(),
            ) {
                if (requesting) {
                    CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                } else {
                    Text("Request stay")
                }
            }
        }
    }
}

private fun SelfAccommodationStatus.windowLabel(): String? {
    val start = checkInAt ?: return null
    val end = checkOutAt
    return if (end != null) "${formatDay(start)} → ${formatDay(end)}" else formatDay(start)
}

@Composable
private fun HowItWorks() {
    Surface(
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            Modifier.padding(ConveneSpacing.lg),
            verticalArrangement = Arrangement.spacedBy(ConveneSpacing.md),
        ) {
            Text("How it works", style = MaterialTheme.typography.titleMedium)
            HowStep(1, "Book", "Choose a pickup, a drop, or both — with the place and time.")
            HowStep(2, "We assign a driver", "The transport desk confirms a cab for you.")
            HowStep(3, "Ride", "Your driver’s name, car and number plate appear here. Call them in one tap.")
        }
    }
}

@Composable
private fun HowStep(number: Int, title: String, body: String) {
    Row(verticalAlignment = Alignment.Top) {
        Box(
            Modifier
                .size(28.dp)
                .background(MaterialTheme.colorScheme.secondaryContainer, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                "$number",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
            )
        }
        Column(Modifier.padding(start = ConveneSpacing.md)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Text(body, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun GuestActiveLegCard(
    item: TripItem,
    now: Long,
    updating: Boolean,
    onChange: () -> Unit,
    onCancel: () -> Unit,
    onChangePlans: () -> Unit,
    onWithdrawChange: () -> Unit,
) {
    val context = LocalContext.current
    val trip = item.trip
    val overdue = trip.isOverdue(now)
    TripLegCard(prominent = true) {
        TripActiveHeader(leg = item.leg, trip = trip, now = now, mapPin = "your map pin")
        TripProgress(trip.status, item.leg)

        when (trip.status) {
            LegStatus.SCHEDULED -> TripStatusInset(
                title = if (overdue) "Still waiting on a cab" else "Request received",
                body = if (overdue) {
                    "Your time has passed and a cab isn’t assigned yet. The transport team is still on it — reach out if you’re waiting."
                } else {
                    "The transport team is working on allocating a cab for you. Driver and vehicle details will show here once assigned."
                },
                critical = overdue,
            )
            LegStatus.ALLOTTED -> trip.fleet?.let { fleet ->
                DriverPanel(
                    fleet = fleet,
                    cabLabel = trip.cabType?.label(),
                    onCall = { context.dial(fleet.driverContact) },
                )
            }
            else -> Unit
        }

        trip.changeRequest?.let { change ->
            ChangeRequestBanner(
                change = change,
                leg = item.leg,
                now = now,
                onWithdraw = onWithdrawChange,
                withdrawing = updating,
            )
        }

        when (trip.status) {
            LegStatus.SCHEDULED -> Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(ConveneSpacing.sm),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Button(onClick = onChange, modifier = Modifier.weight(1f).height(48.dp)) {
                    Icon(Icons.Outlined.Edit, contentDescription = null, Modifier.size(18.dp))
                    Text("Change ${item.leg.noun()}", Modifier.padding(start = ConveneSpacing.xs))
                }
                TextButton(
                    onClick = onCancel,
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                ) { Text("Cancel request") }
            }
            LegStatus.ALLOTTED -> if (trip.changeRequest == null) {
                TextButton(onClick = onChangePlans, modifier = Modifier.fillMaxWidth()) {
                    Text("Reschedule / Cancel Cab")
                }
            }
            else -> Unit
        }
    }
}

@Composable
private fun GuestQuietLegCard(
    item: TripItem,
    now: Long,
    onRebook: () -> Unit,
) {
    val trip = item.trip
    TripLegCard(prominent = false) {
        TripQuietHeader(
            leg = item.leg,
            trip = trip,
            now = now,
            mapPin = "your map pin",
            statusLabel = trip.status.guestLabel(),
            statusTone = trip.status.guestTone(),
        )
        when (trip.status) {
            LegStatus.CANCELLED -> {
                trip.cancellationReason?.takeIf { it.isNotBlank() }?.let { reason ->
                    Text(reason, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                OutlinedButton(onClick = onRebook, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Outlined.Replay, contentDescription = null, Modifier.size(18.dp))
                    Text("Rebook ${item.leg.noun()}", Modifier.padding(start = ConveneSpacing.xs))
                }
            }
            LegStatus.DONE -> Text(
                trip.fleet?.let { "Completed with ${it.driverName}" } ?: "Completed",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            else -> Unit
        }
    }
}
