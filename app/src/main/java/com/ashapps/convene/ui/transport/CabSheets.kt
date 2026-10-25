@file:OptIn(ExperimentalMaterial3Api::class)

package com.ashapps.convene.ui.transport

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenu
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.ashapps.convene.data.model.CabRequest
import com.ashapps.convene.data.model.CabRequestDraft
import com.ashapps.convene.data.model.CabType
import com.ashapps.convene.data.model.StaffMember
import com.ashapps.convene.data.model.label
import com.ashapps.convene.data.model.CampusLocation
import com.ashapps.convene.data.model.ChangeRequestIntent
import com.ashapps.convene.data.model.LegSchedule
import com.ashapps.convene.data.model.LegStatus
import com.ashapps.convene.data.model.TransportFleetAssignment
import com.ashapps.convene.data.model.TransportLeg
import com.ashapps.convene.data.model.TransportLocation
import com.ashapps.convene.data.model.TripLeg
import com.ashapps.convene.ui.components.FilterChipRow
import com.ashapps.convene.ui.components.FormSheetColumn
import com.ashapps.convene.ui.theme.ConveneSpacing
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZoneOffset

private val quickMinutesOptions = listOf(30, 60, 120)
private val carModelSuggestions = listOf("Innova", "Ertiga", "Dzire", "Tempo Traveller")
private val changeNoteHints = listOf("Flight delayed", "Plans changed", "Wrong time")

@Composable
fun NewRequestSheet(
    submitting: Boolean,
    error: String?,
    guests: List<StaffMember> = emptyList(),
    onCreate: (CabRequestDraft) -> Unit,
) {
    var name by rememberSaveable { mutableStateOf("") }
    var email by rememberSaveable { mutableStateOf("") }
    var notes by rememberSaveable { mutableStateOf("") }
    var guestQuery by rememberSaveable { mutableStateOf("") }
    var wantsPickup by rememberSaveable { mutableStateOf(true) }
    var wantsDrop by rememberSaveable { mutableStateOf(false) }
    val pickup = rememberLegScheduleState()
    val drop = rememberLegScheduleState()

    val emailOk = email.trim().let { it.contains('@') && it.substringAfter('@').contains('.') }
    val legsOk = (wantsPickup || wantsDrop) &&
        (!wantsPickup || pickup.isComplete) &&
        (!wantsDrop || drop.isComplete)
    val canCreate = !submitting && name.isNotBlank() && emailOk && legsOk

    FormSheetColumn {
        SheetHeader("New transport request", "Book a pickup, a drop, or both. You can add the other one later.")

        SectionLabel("Guest")
        if (guests.isNotEmpty()) {
            OutlinedTextField(
                guestQuery,
                { guestQuery = it },
                Modifier.fillMaxWidth(),
                label = { Text("Find existing guest") },
                singleLine = true,
            )
            val matches = remember(guestQuery, guests) {
                val q = guestQuery.trim()
                if (q.isBlank()) guests.take(6)
                else guests.filter {
                    it.name.contains(q, true) || it.email.contains(q, true)
                }.take(8)
            }
            matches.forEach { guest ->
                Surface(
                    onClick = {
                        name = guest.name
                        email = guest.email
                        guestQuery = guest.name
                    },
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(Modifier.padding(ConveneSpacing.md)) {
                        Text(guest.name, style = MaterialTheme.typography.titleSmall)
                        Text(
                            buildString {
                                append(guest.email)
                                guest.category.let { append(" · ${it.label()}") }
                                guest.conferenceRole?.let { append(" · ${it.label()}") }
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
        OutlinedTextField(
            name,
            { name = it },
            Modifier.fillMaxWidth(),
            label = { Text("Name") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.Words,
                imeAction = ImeAction.Next,
            ),
        )
        OutlinedTextField(
            email,
            { email = it },
            Modifier.fillMaxWidth(),
            label = { Text("Email") },
            singleLine = true,
            isError = email.isNotBlank() && !emailOk,
            supportingText = { Text("Trip updates and sign-in go to this address") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Next),
        )

        LegToggleCard(
            leg = TransportLeg.PICKUP,
            supporting = "Bring the guest to campus",
            checked = wantsPickup,
            onCheckedChange = { wantsPickup = it },
        ) { LegScheduleFields(TransportLeg.PICKUP, pickup, showCampus = true) }
        LegToggleCard(
            leg = TransportLeg.DROP,
            supporting = "Take the guest back when they leave",
            checked = wantsDrop,
            onCheckedChange = { wantsDrop = it },
        ) { LegScheduleFields(TransportLeg.DROP, drop, showCampus = true) }
        if (!wantsPickup && !wantsDrop) {
            Text(
                "Turn on a pickup or a drop.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
            )
        }

        OutlinedTextField(
            notes,
            { notes = it },
            Modifier.fillMaxWidth(),
            label = { Text("Notes (optional)") },
            placeholder = { Text("Flight / train number, luggage, placard…") },
            minLines = 2,
        )

        error?.let { SheetError(it) }
        SheetSubmitButton(
            label = "Next",
            enabled = canCreate,
            loading = submitting,
            onClick = {
                onCreate(
                    CabRequestDraft(
                        guestName = name.trim(),
                        guestEmail = email.trim(),
                        notes = notes.trim(),
                        pickup = if (wantsPickup) pickup.toSchedule(includeCampus = true) else null,
                        drop = if (wantsDrop) drop.toSchedule(includeCampus = true) else null,
                    ),
                )
            },
        )
        Spacer(Modifier.height(ConveneSpacing.lg))
    }
}

/**
 * Self-booking for a signed-in guest: the account supplies the email, so only the
 * name (prefilled), trips and notes are asked for.
 */
@Composable
fun GuestBookingSheet(
    defaultName: String,
    email: String,
    submitting: Boolean,
    error: String?,
    onBook: (CabRequestDraft) -> Unit,
) {
    var name by rememberSaveable { mutableStateOf(defaultName) }
    var notes by rememberSaveable { mutableStateOf("") }
    var wantsPickup by rememberSaveable { mutableStateOf(true) }
    var wantsDrop by rememberSaveable { mutableStateOf(false) }
    val pickup = rememberLegScheduleState()
    val drop = rememberLegScheduleState()
    val now = rememberNow(periodMillis = 15_000)

    val pickupAt = pickup.plannedAt(now).takeIf { wantsPickup }
    val dropAt = drop.plannedAt(now).takeIf { wantsDrop }
    val pickupTimeError = pickup.customAt?.takeIf { wantsPickup && it <= now }?.let { "Pick a time that hasn’t passed yet." }
    val dropTimeError = when {
        !wantsDrop -> null
        drop.customAt?.let { it <= now } == true -> "Pick a time that hasn’t passed yet."
        pickupAt != null && dropAt != null && dropAt <= pickupAt -> "Your drop should be after your pickup."
        else -> null
    }
    val legsOk = (wantsPickup || wantsDrop) &&
        (!wantsPickup || (pickup.isComplete && pickupTimeError == null)) &&
        (!wantsDrop || (drop.isComplete && dropTimeError == null))
    val canBook = !submitting && name.isNotBlank() && legsOk

    FormSheetColumn {
        SheetHeader(
            "Book a cab",
            "Tell us where and when. The transport desk assigns a driver and you’ll see their details on your home screen.",
        )

        LegToggleCard(
            leg = TransportLeg.PICKUP,
            supporting = "We’ll collect you and bring you to campus",
            checked = wantsPickup,
            onCheckedChange = { wantsPickup = it },
        ) { LegScheduleFields(TransportLeg.PICKUP, pickup, pickupTimeError) }
        LegToggleCard(
            leg = TransportLeg.DROP,
            supporting = "We’ll collect you on campus and take you out",
            checked = wantsDrop,
            onCheckedChange = { on ->
                wantsDrop = on
                if (on && drop.location == null) drop.location = pickup.location?.takeIf { wantsPickup }
            },
        ) { LegScheduleFields(TransportLeg.DROP, drop, dropTimeError) }
        if (!wantsPickup && !wantsDrop) {
            Text(
                "Turn on a pickup, a drop, or both.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
            )
        }

        SectionLabel("About you")
        OutlinedTextField(
            name,
            { name = it },
            Modifier.fillMaxWidth(),
            label = { Text("Name for the driver") },
            singleLine = true,
            isError = name.isBlank(),
            supportingText = {
                Text(if (email.isBlank()) "Trip updates go to your account email" else "Trip updates go to $email")
            },
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.Words,
                imeAction = ImeAction.Next,
            ),
        )
        OutlinedTextField(
            notes,
            { notes = it },
            Modifier.fillMaxWidth(),
            label = { Text("Anything the driver should know? (optional)") },
            placeholder = { Text("Flight or train number, luggage, number of people…") },
            minLines = 2,
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
        )

        error?.let { SheetError(it) }
        SheetSubmitButton(
            label = when {
                wantsPickup && wantsDrop -> "Request pickup & drop"
                wantsDrop -> "Request drop"
                else -> "Request pickup"
            },
            enabled = canBook,
            loading = submitting,
            onClick = {
                onBook(
                    CabRequestDraft(
                        guestName = name.trim(),
                        guestEmail = email,
                        notes = notes.trim(),
                        pickup = if (wantsPickup) pickup.toSchedule(includeCampus = false) else null,
                        drop = if (wantsDrop) drop.toSchedule(includeCampus = false) else null,
                    ),
                )
            },
        )
        Text(
            "You can change or cancel a ride here until a driver is assigned.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(ConveneSpacing.lg))
    }
}

/**
 * Guest-side add / change for one leg of their own trip. A missing or cancelled leg is
 * booked fresh; a leg still waiting for a driver can be moved.
 */
@Composable
fun GuestLegSheet(
    request: CabRequest,
    leg: TransportLeg,
    submitting: Boolean,
    error: String?,
    onSave: (LegSchedule) -> Unit,
) {
    val existing = request.leg(leg)
    val adding = existing == null || existing.status == LegStatus.CANCELLED
    val state = remember(request.id, leg) {
        LegScheduleState(existing?.takeUnless { adding }).apply {
            if (adding) {
                location = existing?.location ?: request.leg(leg.other())?.location
                mapsUrl = (existing?.mapsUrl ?: request.leg(leg.other())?.mapsUrl).orEmpty()
            }
        }
    }
    val now = rememberNow(periodMillis = 15_000)
    val plannedAt = state.plannedAt(now)
    val other = request.leg(leg.other())?.takeIf { it.status != LegStatus.CANCELLED }
    val timeError = when {
        state.customAt?.let { it <= now } == true -> "Pick a time that hasn’t passed yet."
        other == null || plannedAt == null -> null
        leg == TransportLeg.DROP && plannedAt <= other.expectedAt ->
            "Your drop should be after your pickup ${tripWhenPhrase(other.expectedAt, now)}."
        leg == TransportLeg.PICKUP && plannedAt >= other.expectedAt ->
            "Your pickup should be before your drop ${tripWhenPhrase(other.expectedAt, now)}."
        else -> null
    }
    val changed = adding ||
        state.location != existing?.location ||
        state.mapsUrl.trim() != existing?.mapsUrl.orEmpty().trim() ||
        plannedAt != existing?.expectedAt

    FormSheetColumn {
        SheetHeader(
            when {
                existing == null -> "Add a ${leg.noun()}"
                adding -> "Book your ${leg.noun()} again"
                else -> "Change your ${leg.noun()}"
            },
            "You can change this until a driver is assigned.",
        )
        LegScheduleFields(leg, state, timeError, showCampus = false)
        error?.let { SheetError(it) }
        SheetSubmitButton(
            label = if (adding) "Add ${leg.noun()}" else "Save changes",
            enabled = !submitting && state.isComplete && timeError == null && changed,
            loading = submitting,
            onClick = { onSave(state.toSchedule(includeCampus = false)) },
        )
        Spacer(Modifier.height(ConveneSpacing.lg))
    }
}

private val guestCancelReasons = listOf("Plans changed", "Found another ride", "Booked by mistake")

@Composable
fun GuestCancelLegDialog(
    request: CabRequest,
    leg: TransportLeg,
    submitting: Boolean,
    error: String?,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var reason by rememberSaveable { mutableStateOf<String?>(null) }
    val now = rememberNow()
    val otherOpen = request.leg(leg.other())?.takeIf { it.status.isOpen }
    AlertDialog(
        onDismissRequest = { if (!submitting) onDismiss() },
        title = { Text("Cancel your ${leg.noun()}?") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(ConveneSpacing.sm)) {
                Text(
                    otherOpen?.let { "Your ${leg.other().noun()} ${tripWhenPhrase(it.expectedAt, now)} stays booked." }
                        ?: "This is the only ride on your trip, so the whole trip will be cancelled.",
                )
                Text(
                    "Reason (optional)",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = ConveneSpacing.xs),
                )
                FilterChipRow {
                    guestCancelReasons.forEach { option ->
                        FilterChip(
                            selected = reason == option,
                            onClick = { reason = if (reason == option) null else option },
                            label = { Text(option) },
                        )
                    }
                }
                error?.let {
                    Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(reason ?: "Cancelled by guest") }, enabled = !submitting) {
                if (submitting) {
                    CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                } else {
                    Text("Cancel ${leg.noun()}", color = MaterialTheme.colorScheme.error)
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !submitting) { Text("Keep it") }
        },
    )
}

@Composable
fun GuestChangePlansSheet(
    request: CabRequest,
    leg: TransportLeg,
    submitting: Boolean,
    error: String?,
    onSubmit: (ChangeRequestIntent, String, LegSchedule?) -> Unit,
) {
    val trip = request.leg(leg)
    var intent by remember { mutableStateOf(ChangeRequestIntent.RESCHEDULE) }
    var note by rememberSaveable { mutableStateOf("") }
    val schedule = remember(trip) { LegScheduleState(trip) }
    val canSubmit = note.isNotBlank() &&
        (intent == ChangeRequestIntent.CANCEL || schedule.isComplete)

    FormSheetColumn {
        SheetHeader(leg.title(), "Driver stays assigned until the desk responds")
        SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
            ChangeRequestIntent.entries.forEachIndexed { index, option ->
                SegmentedButton(
                    selected = intent == option,
                    onClick = { intent = option },
                    shape = SegmentedButtonDefaults.itemShape(index, ChangeRequestIntent.entries.size),
                    icon = { Icon(option.icon(), contentDescription = null) },
                    label = { Text(option.label()) },
                )
            }
        }
        AnimatedVisibility(intent == ChangeRequestIntent.RESCHEDULE) {
            Column(verticalArrangement = Arrangement.spacedBy(ConveneSpacing.sm)) {
                LegScheduleFields(leg, schedule, showCampus = false)
            }
        }
        FilterChipRow {
            changeNoteHints.forEach { hint ->
                FilterChip(
                    selected = note == hint,
                    onClick = { note = if (note == hint) "" else hint },
                    label = { Text(hint) },
                )
            }
        }
        OutlinedTextField(
            note,
            { note = it },
            Modifier.fillMaxWidth(),
            label = { Text("Note") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.Sentences,
                imeAction = ImeAction.Done,
            ),
        )
        error?.let { SheetError(it) }
        SheetSubmitButton(
            label = when (intent) {
                ChangeRequestIntent.CANCEL -> "Ask to cancel"
                ChangeRequestIntent.RESCHEDULE -> "Ask to move"
            },
            enabled = canSubmit,
            loading = submitting,
            onClick = {
                onSubmit(
                    intent,
                    note.trim(),
                    if (intent == ChangeRequestIntent.RESCHEDULE) {
                        schedule.toSchedule(includeCampus = false)
                    } else {
                        null
                    },
                )
            },
        )
        Spacer(Modifier.height(ConveneSpacing.lg))
    }
}

@Composable
fun ScheduleLegSheet(
    request: CabRequest,
    leg: TransportLeg,
    busy: Boolean,
    error: String?,
    onSchedule: (LegSchedule) -> Unit,
) {
    val existing = request.leg(leg)
    val state = remember(existing) {
        LegScheduleState(existing).apply {
            if (existing == null) location = request.leg(leg.other())?.location
        }
    }
    FormSheetColumn {
        SheetHeader(
            if (existing == null) "Schedule ${leg.noun()}" else "Reschedule ${leg.noun()}",
            if (existing?.fleet != null) {
                "${request.guestName} · the assigned cab stays on this trip"
            } else {
                request.guestName
            },
        )
        LegScheduleFields(leg, state, showCampus = true)
        error?.let { SheetError(it) }
        SheetSubmitButton(
            label = if (existing == null) "Schedule ${leg.noun()}" else "Save changes",
            enabled = state.isComplete && !busy,
            loading = busy,
            onClick = { onSchedule(state.toSchedule(includeCampus = true)) },
        )
        Spacer(Modifier.height(ConveneSpacing.lg))
    }
}

@Composable
internal fun AssignCabSheet(
    item: TripItem,
    busy: Boolean,
    error: String?,
    onAssign: (CabType, TransportFleetAssignment) -> Unit,
) {
    val editing = item.trip.fleet != null
    val fleet = remember(item.trip.fleet) { FleetFormState(item.trip.fleet) }
    var cabType by remember(item.trip.cabType) { mutableStateOf(item.trip.cabType) }
    val now = rememberNow()
    FormSheetColumn {
        SheetHeader(
            if (editing) "Change cab" else "Assign a cab",
            "${item.leg.title()} · ${item.request.guestName} · ${item.trip.location.label()} · " +
                tripWhen(item.trip.expectedAt, now),
        )
        SectionLabel("Cab type")
        SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
            CabType.entries.forEachIndexed { index, type ->
                SegmentedButton(
                    selected = cabType == type,
                    onClick = { cabType = type },
                    shape = SegmentedButtonDefaults.itemShape(index, CabType.entries.size),
                ) { Text(type.label()) }
            }
        }
        FleetFields(fleet)
        error?.let { SheetError(it) }
        SheetSubmitButton(
            label = if (editing) "Save cab details" else "Assign cab",
            enabled = cabType != null && fleet.isComplete && !busy,
            loading = busy,
            onClick = { cabType?.let { onAssign(it, fleet.toAssignment()) } },
        )
        Spacer(Modifier.height(ConveneSpacing.lg))
    }
}

@Composable
internal fun CompleteTripDialog(
    item: TripItem,
    onConfirm: (Double) -> Unit,
    onDismiss: () -> Unit,
) {
    var km by rememberSaveable { mutableStateOf(item.trip.distanceKm?.toString().orEmpty()) }
    val value = km.replace(',', '.').toDoubleOrNull()
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Complete ${item.leg.noun()}?") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(ConveneSpacing.md)) {
                Text(
                    "${item.request.guestName}’s ${item.leg.noun()}" +
                        (item.trip.fleet?.let { " with ${it.driverName}" } ?: "") +
                        ". Completed trips can’t be reopened.",
                )
                OutlinedTextField(
                    km,
                    { km = it },
                    Modifier.fillMaxWidth(),
                    label = { Text("Distance travelled") },
                    suffix = { Text("km") },
                    singleLine = true,
                    isError = km.isNotBlank() && (value == null || value <= 0),
                    supportingText = { Text("From the odometer or the driver’s trip sheet") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Done),
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { value?.let(onConfirm) }, enabled = value != null && value > 0) {
                Text("Complete")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Not yet") } },
    )
}

private val cancelReasons = listOf("Guest cancelled", "Plans changed", "Arranged own transport", "Duplicate request")

@Composable
internal fun CancelTripDialog(
    item: TripItem,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var reason by rememberSaveable { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Cancel ${item.request.guestName}’s ${item.leg.noun()}?") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(ConveneSpacing.sm)) {
                Text(
                    buildString {
                        append("You can reopen it later if plans change.")
                        item.request.leg(item.leg.other())?.let {
                            append(" The ${item.leg.other().noun()} isn’t affected.")
                        }
                    },
                )
                FilterChipRow {
                    cancelReasons.forEach { option ->
                        FilterChip(
                            selected = reason == option,
                            onClick = { reason = option },
                            label = { Text(option) },
                        )
                    }
                }
                OutlinedTextField(
                    reason,
                    { reason = it },
                    Modifier.fillMaxWidth(),
                    label = { Text("Reason") },
                    singleLine = true,
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(reason.trim()) }, enabled = reason.isNotBlank()) {
                Text("Cancel ${item.leg.noun()}", color = MaterialTheme.colorScheme.error)
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Keep") } },
    )
}

@Stable
internal class LegScheduleState(initial: TripLeg?) {
    var location by mutableStateOf(initial?.location?.takeIf { it.isOffCampus })
    var campusLocation by mutableStateOf(initial?.campusLocation ?: CampusLocation.COLLEGE)
    var mapsUrl by mutableStateOf(initial?.mapsUrl.orEmpty())
    var quickMinutes by mutableStateOf<Int?>(null)
    var customAt by mutableStateOf(initial?.expectedAt)

    val mapsOk: Boolean
        get() = location != TransportLocation.GOOGLE_MAPS_URL || mapsUrl.trim().startsWith("http")

    val isComplete: Boolean
        get() = location != null && mapsOk && (quickMinutes != null || customAt != null)

    /** When this trip would happen if booked at [now], or null while no time is chosen. */
    fun plannedAt(now: Long): Long? = customAt ?: quickMinutes?.let { now + it * 60_000L }

    fun toSchedule(includeCampus: Boolean) = LegSchedule(
        location = requireNotNull(location),
        expectedAt = customAt ?: (System.currentTimeMillis() + (quickMinutes ?: 0) * 60_000L),
        mapsUrl = mapsUrl.trim().takeIf { location == TransportLocation.GOOGLE_MAPS_URL },
        campusLocation = campusLocation.takeIf { includeCampus },
    )
}

@Composable
private fun rememberLegScheduleState(initial: TripLeg? = null) = remember(initial) { LegScheduleState(initial) }

@Composable
private fun LegToggleCard(
    leg: TransportLeg,
    supporting: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    content: @Composable () -> Unit,
) {
    Surface(
        shape = MaterialTheme.shapes.extraLarge,
        color = if (checked) {
            MaterialTheme.colorScheme.surfaceContainerHigh
        } else {
            MaterialTheme.colorScheme.surfaceContainerLow
        },
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            Modifier.padding(ConveneSpacing.md),
            verticalArrangement = Arrangement.spacedBy(ConveneSpacing.sm),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(leg.icon(), contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Column(Modifier.weight(1f).padding(horizontal = ConveneSpacing.md)) {
                    Text(leg.title(), style = MaterialTheme.typography.titleMedium)
                    Text(
                        supporting,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Switch(checked, onCheckedChange)
            }
            AnimatedVisibility(checked) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) { content() }
            }
        }
    }
}

@Composable
private fun LegScheduleFields(
    leg: TransportLeg,
    state: LegScheduleState,
    timeError: String? = null,
    showCampus: Boolean = false,
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        SectionLabel(leg.placePrompt())
        FilterChipRow {
            TransportLocation.entries.filter { it.isOffCampus }.forEach { option ->
                FilterChip(
                    selected = state.location == option,
                    onClick = { state.location = option },
                    label = { Text(option.label()) },
                    leadingIcon = {
                        Icon(option.icon(), contentDescription = null, Modifier.size(FilterChipDefaults.IconSize))
                    },
                )
            }
        }
        if (state.location == TransportLocation.GOOGLE_MAPS_URL) {
            OutlinedTextField(
                state.mapsUrl,
                { state.mapsUrl = it },
                Modifier.fillMaxWidth(),
                label = { Text("Google Maps link") },
                placeholder = { Text("https://maps.app.goo.gl/…") },
                supportingText = { Text("In Google Maps, tap Share on the spot and paste the link here") },
                singleLine = true,
                isError = state.mapsUrl.isNotBlank() && !state.mapsOk,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri, imeAction = ImeAction.Next),
            )
        }
        if (showCampus) {
            SectionLabel(leg.campusPrompt())
            Text(
                when (leg) {
                    TransportLeg.PICKUP -> "Where on campus should the cab drop the guest?"
                    TransportLeg.DROP -> "Where on campus should the cab collect the guest?"
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            FilterChipRow {
                CampusLocation.entries.forEach { option ->
                    FilterChip(
                        selected = state.campusLocation == option,
                        onClick = { state.campusLocation = option },
                        label = { Text(option.label()) },
                        leadingIcon = {
                            Icon(option.icon(), contentDescription = null, Modifier.size(FilterChipDefaults.IconSize))
                        },
                    )
                }
            }
        }
        SectionLabel("When")
        TripTimeChips(
            quickMinutes = state.quickMinutes,
            customAt = state.customAt,
            onQuick = { state.quickMinutes = it; state.customAt = null },
            onCustom = { state.customAt = it; state.quickMinutes = null },
        )
        timeError?.let {
            Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
        }
    }
}

@Stable
internal class FleetFormState(initial: TransportFleetAssignment?) {
    var driver by mutableStateOf(initial?.driverName.orEmpty())
    var phone by mutableStateOf(initial?.driverContact.orEmpty())
    var registration by mutableStateOf(initial?.registrationNumber.orEmpty())
    var model by mutableStateOf(initial?.carModel.orEmpty())

    val isComplete: Boolean
        get() = driver.isNotBlank() &&
            phone.count { it.isDigit() } >= 6 &&
            registration.isNotBlank() &&
            model.isNotBlank()

    fun toAssignment() = TransportFleetAssignment(
        registrationNumber = registration.trim().uppercase(),
        driverName = driver.trim(),
        driverContact = phone.trim(),
        carModel = model.trim(),
    )
}

@Composable
private fun FleetFields(state: FleetFormState) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        SectionLabel("Driver")
        OutlinedTextField(
            state.driver,
            { state.driver = it },
            Modifier.fillMaxWidth(),
            label = { Text("Driver name") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.Words,
                imeAction = ImeAction.Next,
            ),
        )
        OutlinedTextField(
            state.phone,
            { state.phone = it },
            Modifier.fillMaxWidth(),
            label = { Text("Driver phone") },
            singleLine = true,
            supportingText = { Text("Guests and staff can call this number") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone, imeAction = ImeAction.Next),
        )
        SectionLabel("Vehicle")
        OutlinedTextField(
            state.registration,
            { state.registration = it },
            Modifier.fillMaxWidth(),
            label = { Text("Registration number") },
            placeholder = { Text("TN 09 AB 1234") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.Characters,
                imeAction = ImeAction.Next,
            ),
        )
        CarModelField(state.model) { state.model = it }
    }
}

/** Free-text model with common models offered as autocomplete, not as a fixed list. */
@Composable
private fun CarModelField(value: String, onValueChange: (String) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    val suggestions = carModelSuggestions.filter {
        it.contains(value.trim(), ignoreCase = true) && !it.equals(value.trim(), ignoreCase = true)
    }
    ExposedDropdownMenuBox(expanded = expanded && suggestions.isNotEmpty(), onExpandedChange = { expanded = it }) {
        OutlinedTextField(
            value,
            { onValueChange(it); expanded = true },
            Modifier
                .fillMaxWidth()
                .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryEditable),
            label = { Text("Car model") },
            placeholder = { Text("Any make or model") },
            supportingText = { Text("Type any model — common ones are suggested") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.Words,
                imeAction = ImeAction.Done,
            ),
        )
        ExposedDropdownMenu(
            expanded = expanded && suggestions.isNotEmpty(),
            onDismissRequest = { expanded = false },
        ) {
            suggestions.forEach { model ->
                DropdownMenuItem(
                    text = { Text(model) },
                    onClick = { onValueChange(model); expanded = false },
                    contentPadding = ExposedDropdownMenuDefaults.ItemContentPadding,
                )
            }
        }
    }
}

@Composable
private fun TripTimeChips(
    quickMinutes: Int?,
    customAt: Long?,
    onQuick: (Int) -> Unit,
    onCustom: (Long) -> Unit,
) {
    var pickingDate by remember { mutableStateOf(false) }
    var pickedDate by remember { mutableStateOf<LocalDate?>(null) }
    val now = rememberNow()
    FilterChipRow {
        quickMinutesOptions.forEach { minutes ->
            FilterChip(
                selected = quickMinutes == minutes,
                onClick = { onQuick(minutes) },
                label = { Text(if (minutes < 60) "In $minutes min" else "In ${minutes / 60} h") },
            )
        }
        FilterChip(
            selected = customAt != null,
            onClick = { pickingDate = true },
            label = { Text(customAt?.let { tripWhen(it, now) } ?: "Pick date & time") },
            leadingIcon = {
                Icon(Icons.Outlined.CalendarMonth, contentDescription = null, Modifier.size(FilterChipDefaults.IconSize))
            },
        )
    }
    quickMinutes?.let {
        Text(
            "Around ${tripClock(now + it * 60_000L)}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }

    if (pickingDate) {
        val zone = ZoneId.systemDefault()
        val today = LocalDate.now(zone)
        val initial = customAt?.let { Instant.ofEpochMilli(it).atZone(zone).toLocalDate() } ?: today
        val dateState = rememberDatePickerState(
            initialSelectedDateMillis = initial.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(),
            selectableDates = object : SelectableDates {
                override fun isSelectableDate(utcTimeMillis: Long) =
                    !Instant.ofEpochMilli(utcTimeMillis).atZone(ZoneOffset.UTC).toLocalDate().isBefore(today)
            },
        )
        DatePickerDialog(
            onDismissRequest = { pickingDate = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        pickedDate = dateState.selectedDateMillis?.let {
                            Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate()
                        }
                        pickingDate = false
                    },
                    enabled = dateState.selectedDateMillis != null,
                ) { Text("Next") }
            },
            dismissButton = { TextButton(onClick = { pickingDate = false }) { Text("Cancel") } },
        ) {
            DatePicker(dateState)
        }
    }

    pickedDate?.let { date ->
        val zone = ZoneId.systemDefault()
        val initialTime = customAt?.let { Instant.ofEpochMilli(it).atZone(zone).toLocalTime() }
            ?: LocalTime.now(zone).plusHours(1).withMinute(0)
        val timeState = rememberTimePickerState(initialTime.hour, initialTime.minute)
        AlertDialog(
            onDismissRequest = { pickedDate = null },
            title = { Text("Time") },
            text = { TimePicker(timeState) },
            confirmButton = {
                TextButton(
                    onClick = {
                        onCustom(date.atTime(timeState.hour, timeState.minute).atZone(zone).toInstant().toEpochMilli())
                        pickedDate = null
                    },
                ) { Text("Set time") }
            },
            dismissButton = { TextButton(onClick = { pickedDate = null }) { Text("Cancel") } },
        )
    }
}

@Composable
private fun SheetHeader(title: String, supporting: String) {
    Column(verticalArrangement = Arrangement.spacedBy(ConveneSpacing.xxs)) {
        Text(title, style = MaterialTheme.typography.headlineSmallEmphasized)
        Text(
            supporting,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(top = ConveneSpacing.xs),
    )
}

@Composable
private fun SheetError(message: String) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.errorContainer,
        contentColor = MaterialTheme.colorScheme.onErrorContainer,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Text(message, Modifier.padding(ConveneSpacing.md), style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun SheetSubmitButton(
    label: String,
    enabled: Boolean,
    loading: Boolean,
    onClick: () -> Unit,
) {
    Button(onClick = onClick, enabled = enabled, modifier = Modifier.fillMaxWidth().height(52.dp)) {
        if (loading) {
            CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
        } else {
            Text(label)
        }
    }
}
