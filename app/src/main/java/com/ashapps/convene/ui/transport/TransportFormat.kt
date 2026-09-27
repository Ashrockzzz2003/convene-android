package com.ashapps.convene.ui.transport

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Apartment
import androidx.compose.material.icons.outlined.EventBusy
import androidx.compose.material.icons.outlined.Flight
import androidx.compose.material.icons.outlined.Hail
import androidx.compose.material.icons.outlined.Luggage
import androidx.compose.material.icons.outlined.Place
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Train
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.vector.ImageVector
import com.ashapps.convene.data.model.CabRequest
import com.ashapps.convene.data.model.CabType
import com.ashapps.convene.data.model.CampusLocation
import com.ashapps.convene.data.model.ChangeRequestIntent
import com.ashapps.convene.data.model.LegChangeRequest
import com.ashapps.convene.data.model.LegStatus
import com.ashapps.convene.data.model.TransportDerivedStatus
import com.ashapps.convene.data.model.TransportLeg
import com.ashapps.convene.data.model.TransportLocation
import com.ashapps.convene.data.model.TripLeg
import com.ashapps.convene.ui.components.StatusTone
import java.text.DecimalFormat
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale
import kotlin.math.abs
import kotlinx.coroutines.delay

/** One trip (a pickup or a drop) of a request — the unit the desk works through. */
internal data class TripItem(
    val request: CabRequest,
    val leg: TransportLeg,
    val trip: TripLeg,
) {
    val key: String get() = "${request.id}-${leg.name}"
}

internal fun CabRequest.trips(): List<TripItem> = TransportLeg.entries.mapNotNull { leg ->
    leg(leg)?.let { TripItem(this, leg, it) }
}

internal fun TransportLeg.noun(): String = when (this) {
    TransportLeg.PICKUP -> "pickup"
    TransportLeg.DROP -> "drop"
}

internal fun TransportLeg.other(): TransportLeg = when (this) {
    TransportLeg.PICKUP -> TransportLeg.DROP
    TransportLeg.DROP -> TransportLeg.PICKUP
}

internal fun TransportLeg.title(): String = noun().replaceFirstChar { it.uppercase() }

internal fun TransportLeg.icon(): ImageVector = when (this) {
    TransportLeg.PICKUP -> Icons.Outlined.Hail
    TransportLeg.DROP -> Icons.Outlined.Luggage
}

/** "Pick up from" / "Drop at" — off-campus side of the leg. */
internal fun TransportLeg.placePrompt(): String = when (this) {
    TransportLeg.PICKUP -> "Pick up from"
    TransportLeg.DROP -> "Drop at"
}

/** Where on campus the cab meets the guest for this leg. */
internal fun TransportLeg.campusPrompt(): String = when (this) {
    TransportLeg.PICKUP -> "Campus drop-off"
    TransportLeg.DROP -> "Campus pickup"
}

internal fun TransportLocation.label(): String = when (this) {
    TransportLocation.AIRPORT -> "Airport"
    TransportLocation.RAILWAY_STATION -> "Railway station"
    TransportLocation.AB3_FRONT_DESK -> "AB3 front desk"
    TransportLocation.AB2_FRONT_DESK -> "AB2 front desk"
    TransportLocation.GOOGLE_MAPS_URL -> "Map location"
}

internal fun TransportLocation.icon(): ImageVector = when (this) {
    TransportLocation.AIRPORT -> Icons.Outlined.Flight
    TransportLocation.RAILWAY_STATION -> Icons.Outlined.Train
    TransportLocation.AB3_FRONT_DESK, TransportLocation.AB2_FRONT_DESK -> Icons.Outlined.Apartment
    TransportLocation.GOOGLE_MAPS_URL -> Icons.Outlined.Place
}

internal fun CampusLocation.label(): String = when (this) {
    CampusLocation.COLLEGE -> "Campus"
    CampusLocation.AB3_FRONT_DESK -> "AB3 front desk"
    CampusLocation.AB2_FRONT_DESK -> "AB2 front desk"
}

internal fun CampusLocation.icon(): ImageVector = when (this) {
    CampusLocation.COLLEGE -> Icons.Outlined.Apartment
    CampusLocation.AB3_FRONT_DESK, CampusLocation.AB2_FRONT_DESK -> Icons.Outlined.Apartment
}

/** Off-campus → campus (pickup) or campus → off-campus (drop). */
internal fun TripLeg.routeLabel(leg: TransportLeg, mapPin: String = "map pin"): String {
    val off = if (location == TransportLocation.GOOGLE_MAPS_URL) mapPin else location.label()
    val campus = campusLocation.label()
    return when (leg) {
        TransportLeg.PICKUP -> "$off → $campus"
        TransportLeg.DROP -> "$campus → $off"
    }
}

internal fun CabType.label(): String = when (this) {
    CabType.COLLEGE -> "College cab"
    CabType.PRIVATE -> "Private cab"
}

internal fun ChangeRequestIntent.label(): String = when (this) {
    ChangeRequestIntent.CANCEL -> "Cancel"
    ChangeRequestIntent.RESCHEDULE -> "Move"
}

internal fun ChangeRequestIntent.icon(): ImageVector = when (this) {
    ChangeRequestIntent.CANCEL -> Icons.Outlined.EventBusy
    ChangeRequestIntent.RESCHEDULE -> Icons.Outlined.Schedule
}

internal fun ChangeRequestIntent.tone(): StatusTone = when (this) {
    ChangeRequestIntent.CANCEL -> StatusTone.Critical
    ChangeRequestIntent.RESCHEDULE -> StatusTone.Attention
}

/** Short chip label for list/detail — no prose. */
internal fun LegChangeRequest.chipLabel(): String = when (intent) {
    ChangeRequestIntent.CANCEL -> "Guest · Cancel"
    ChangeRequestIntent.RESCHEDULE -> "Guest · Move"
}

internal fun LegStatus.label(): String = when (this) {
    LegStatus.SCHEDULED -> "Needs a cab"
    LegStatus.ALLOTTED -> "Cab assigned"
    LegStatus.DONE -> "Completed"
    LegStatus.CANCELLED -> "Cancelled"
}

internal fun LegStatus.tone(): StatusTone = when (this) {
    LegStatus.SCHEDULED -> StatusTone.Attention
    LegStatus.ALLOTTED -> StatusTone.Info
    LegStatus.DONE -> StatusTone.Positive
    LegStatus.CANCELLED -> StatusTone.Neutral
}

internal val LegStatus.isOpen: Boolean
    get() = this == LegStatus.SCHEDULED || this == LegStatus.ALLOTTED

internal fun TransportDerivedStatus.label(): String = when (this) {
    TransportDerivedStatus.OPEN -> "Open"
    TransportDerivedStatus.COMPLETED -> "Completed"
    TransportDerivedStatus.CANCELLED -> "Cancelled"
}

internal fun TransportDerivedStatus.tone(): StatusTone = when (this) {
    TransportDerivedStatus.OPEN -> StatusTone.Info
    TransportDerivedStatus.COMPLETED -> StatusTone.Positive
    TransportDerivedStatus.CANCELLED -> StatusTone.Neutral
}

/** A trip still waiting for a cab after its time has passed. */
internal fun TripLeg.isOverdue(now: Long): Boolean =
    status == LegStatus.SCHEDULED && expectedAt < now

/** Pickup is done and no return trip exists yet — the desk usually books one next. */
internal val CabRequest.awaitingDrop: Boolean
    get() = pickup?.status == LegStatus.DONE && drop == null

internal fun TripItem.matches(query: String): Boolean {
    if (query.isBlank()) return true
    return listOfNotNull(
        request.guestName,
        request.guestEmail,
        leg.noun(),
        trip.location.label(),
        trip.campusLocation.label(),
        trip.fleet?.driverName,
        trip.fleet?.registrationNumber,
        request.notes,
    ).any { it.contains(query, ignoreCase = true) }
}

private val kmFormat = DecimalFormat("#,##0.#")

internal fun formatKm(km: Double): String = "${kmFormat.format(km)} km"

private val clockFormatter: DateTimeFormatter
    get() = DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT).withLocale(Locale.getDefault())

private val dayFormatter: DateTimeFormatter
    get() = DateTimeFormatter.ofPattern("EEE, d MMM", Locale.getDefault())

internal fun tripClock(millis: Long, zone: ZoneId = ZoneId.systemDefault()): String =
    Instant.ofEpochMilli(millis).atZone(zone).format(clockFormatter)

internal fun tripDay(millis: Long, now: Long, zone: ZoneId = ZoneId.systemDefault()): String {
    val day = Instant.ofEpochMilli(millis).atZone(zone).toLocalDate()
    val today = Instant.ofEpochMilli(now).atZone(zone).toLocalDate()
    return when (day) {
        today -> "Today"
        today.plusDays(1) -> "Tomorrow"
        today.minusDays(1) -> "Yesterday"
        else -> day.format(dayFormatter)
    }
}

internal fun tripWhen(millis: Long, now: Long): String = "${tripDay(millis, now)} · ${tripClock(millis)}"

/** For use inside a sentence: "today at 2:50 PM", "on Sat, 27 Sep at 9:00 AM". */
internal fun tripWhenPhrase(millis: Long, now: Long): String {
    val day = tripDay(millis, now)
    val relativeDay = day == "Today" || day == "Tomorrow" || day == "Yesterday"
    return "${if (relativeDay) day.lowercase() else "on $day"} at ${tripClock(millis)}"
}

/** "in 45 min", "2 h 10 min ago", "now". */
internal fun tripRelative(millis: Long, now: Long): String {
    val diffMinutes = (millis - now) / 60_000
    if (abs(diffMinutes) < 1) return "now"
    val total = abs(diffMinutes)
    val days = total / (60 * 24)
    val hours = (total % (60 * 24)) / 60
    val minutes = total % 60
    val span = when {
        days > 0 -> "$days d${if (hours > 0) " $hours h" else ""}"
        hours > 0 -> "$hours h${if (minutes > 0) " $minutes min" else ""}"
        else -> "$minutes min"
    }
    return if (diffMinutes > 0) "in $span" else "$span ago"
}

/** Wall-clock millis that refreshes every [periodMillis] so relative times stay honest. */
@Composable
internal fun rememberNow(periodMillis: Long = 30_000): Long {
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(periodMillis) {
        while (true) {
            delay(periodMillis)
            now = System.currentTimeMillis()
        }
    }
    return now
}

internal fun Context.dial(phone: String) =
    launch(Intent(Intent.ACTION_DIAL, Uri.parse("tel:${phone.filter { it.isDigit() || it == '+' }}")))

internal fun Context.email(address: String) =
    launch(Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:$address")))

internal fun Context.openUrl(url: String) =
    launch(Intent(Intent.ACTION_VIEW, Uri.parse(url)))

private fun Context.launch(intent: Intent) {
    try {
        startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    } catch (_: ActivityNotFoundException) {
    }
}
