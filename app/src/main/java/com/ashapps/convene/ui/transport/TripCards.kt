package com.ashapps.convene.ui.transport

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ashapps.convene.data.model.CampusLocation
import com.ashapps.convene.data.model.ChangeRequestIntent
import com.ashapps.convene.data.model.LegChangeRequest
import com.ashapps.convene.data.model.LegStatus
import com.ashapps.convene.data.model.TransportFleetAssignment
import com.ashapps.convene.data.model.TransportLeg
import com.ashapps.convene.data.model.TransportLocation
import com.ashapps.convene.data.model.TripLeg
import com.ashapps.convene.ui.components.InitialsAvatar
import com.ashapps.convene.ui.components.StatusTone
import com.ashapps.convene.ui.components.TonalStatusChip
import com.ashapps.convene.ui.theme.ConveneSpacing
/** Shared pickup / drop card. Active legs use [prominent]; settled ones stay quieter. */
@Composable
internal fun TripLegCard(
    prominent: Boolean = true,
    content: @Composable ColumnScope.() -> Unit,
) {
    Surface(
        shape = MaterialTheme.shapes.extraLarge,
        color = if (prominent) {
            MaterialTheme.colorScheme.surfaceContainerHigh
        } else {
            MaterialTheme.colorScheme.surfaceContainerLow
        },
        modifier = Modifier.fillMaxWidth().then(if (prominent) Modifier else Modifier.alpha(0.92f)),
    ) {
        Column(
            Modifier.padding(ConveneSpacing.lg),
            verticalArrangement = Arrangement.spacedBy(if (prominent) ConveneSpacing.md else ConveneSpacing.sm),
            content = content,
        )
    }
}

@Composable
internal fun TripSectionLabel(text: String) {
    Text(
        text.uppercase(),
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = 0.8.sp,
        modifier = Modifier.padding(top = ConveneSpacing.xs),
    )
}

/**
 * Active-leg header: small leg label + relative badge, then time and place as the hero.
 * [trailing] is for desk overflow menus.
 */
@Composable
internal fun TripActiveHeader(
    leg: TransportLeg,
    trip: TripLeg,
    now: Long,
    mapPin: String,
    trailing: @Composable () -> Unit = {},
) {
    val context = LocalContext.current
    val overdue = trip.isOverdue(now)
    val scheme = MaterialTheme.colorScheme
    Column(verticalArrangement = Arrangement.spacedBy(ConveneSpacing.md)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .size(40.dp)
                    .background(scheme.primaryContainer, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(leg.icon(), contentDescription = null, tint = scheme.onPrimaryContainer, modifier = Modifier.size(22.dp))
            }
            Text(
                leg.title(),
                style = MaterialTheme.typography.titleSmall,
                modifier = Modifier.weight(1f).padding(horizontal = ConveneSpacing.md),
            )
            RelativeBadge(
                text = tripRelative(trip.expectedAt, now).replaceFirstChar { it.uppercase() },
                overdue = overdue,
            )
            trailing()
        }
        Column(verticalArrangement = Arrangement.spacedBy(ConveneSpacing.xxs)) {
            Text(
                tripClock(trip.expectedAt),
                style = MaterialTheme.typography.headlineMediumEmphasized,
                color = if (overdue) scheme.error else scheme.onSurface,
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    trip.location.icon(),
                    contentDescription = null,
                    tint = scheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp),
                )
                Text(
                    trip.routeLabel(leg, mapPin),
                    style = MaterialTheme.typography.titleMedium,
                    color = scheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f).padding(start = ConveneSpacing.sm),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                trip.mapsUrl?.takeIf { it.isNotBlank() }?.let { url ->
                    TextButton(onClick = { context.openUrl(url) }) {
                        Icon(Icons.Outlined.Map, contentDescription = null, Modifier.size(18.dp))
                        Text("Map", Modifier.padding(start = ConveneSpacing.xs))
                    }
                }
            }
            Text(
                tripDay(trip.expectedAt, now),
                style = MaterialTheme.typography.bodySmall,
                color = scheme.onSurfaceVariant,
            )
        }
    }
}

/** Compact settled-leg row: place · time · status chip. */
@Composable
internal fun TripQuietHeader(
    leg: TransportLeg,
    trip: TripLeg,
    now: Long,
    mapPin: String,
    statusLabel: String,
    statusTone: StatusTone,
    trailing: @Composable () -> Unit = {},
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier
                .size(36.dp)
                .background(MaterialTheme.colorScheme.surfaceContainerHighest, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                trip.location.icon(),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp),
            )
        }
        Column(Modifier.weight(1f).padding(horizontal = ConveneSpacing.md)) {
            Text(
                trip.routeLabel(leg, mapPin),
                style = MaterialTheme.typography.titleSmall,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                "${tripClock(trip.expectedAt)} · ${tripDay(trip.expectedAt, now)}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        TonalStatusChip(statusLabel, statusTone)
        trailing()
    }
}

@Composable
private fun RelativeBadge(text: String, overdue: Boolean) {
    val scheme = MaterialTheme.colorScheme
    Surface(
        shape = MaterialTheme.shapes.small,
        color = if (overdue) scheme.errorContainer else scheme.primaryContainer,
        contentColor = if (overdue) scheme.onErrorContainer else scheme.onPrimaryContainer,
    ) {
        Text(
            text,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = ConveneSpacing.sm, vertical = ConveneSpacing.xxs),
        )
    }
}

/**
 * Requested → Driver assigned → Pickup/Drop. Only the current step is highlighted
 * (previous steps stay quiet so the eye lands on “where am I”).
 */
@Composable
internal fun TripProgress(status: LegStatus, leg: TransportLeg) {
    val reached = when (status) {
        LegStatus.SCHEDULED -> 0
        LegStatus.ALLOTTED -> 1
        LegStatus.DONE -> 2
        LegStatus.CANCELLED -> -1
    }
    if (reached < 0) return
    val steps = listOf("Requested", "Driver assigned", leg.title())
    val on = MaterialTheme.colorScheme.primary
    val off = MaterialTheme.colorScheme.outlineVariant
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    Column(verticalArrangement = Arrangement.spacedBy(ConveneSpacing.xs)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            steps.indices.forEach { index ->
                val current = index == reached
                Box(
                    Modifier
                        .size(if (current) 12.dp else 8.dp)
                        .background(if (current) on else off, CircleShape),
                )
                if (index < steps.lastIndex) {
                    Box(
                        Modifier
                            .weight(1f)
                            .height(2.dp)
                            .padding(horizontal = ConveneSpacing.xxs)
                            .background(if (index < reached) on.copy(alpha = 0.35f) else off, CircleShape),
                    )
                }
            }
        }
        Row {
            steps.forEachIndexed { index, label ->
                val current = index == reached
                Text(
                    label,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = if (current) FontWeight.SemiBold else FontWeight.Normal,
                    color = if (current) MaterialTheme.colorScheme.onSurface else muted,
                    textAlign = when (index) {
                        0 -> TextAlign.Start
                        steps.lastIndex -> TextAlign.End
                        else -> TextAlign.Center
                    },
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

/** Nested status block for “finding a driver” (and similar waiting states). */
@Composable
internal fun TripStatusInset(
    title: String,
    body: String,
    loading: Boolean = false,
    critical: Boolean = false,
) {
    val scheme = MaterialTheme.colorScheme
    Surface(
        shape = MaterialTheme.shapes.large,
        color = scheme.surfaceContainerLowest,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            Modifier.padding(ConveneSpacing.md),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(ConveneSpacing.md),
        ) {
            if (loading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(22.dp).padding(top = 2.dp),
                    strokeWidth = 2.5.dp,
                    color = if (critical) scheme.error else scheme.primary,
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(ConveneSpacing.xxs)) {
                Text(
                    title,
                    style = MaterialTheme.typography.titleSmall,
                    color = if (critical) scheme.error else scheme.onSurface,
                )
                Text(body, style = MaterialTheme.typography.bodyMedium, color = scheme.onSurfaceVariant)
            }
        }
    }
}

/**
 * Compact open change-of-plans signal — chip + optional proposed route/time.
 * [onWithdraw] for guests; desk passes null and acts via Cancel / Reschedule.
 */
@Composable
internal fun ChangeRequestBanner(
    change: LegChangeRequest,
    leg: TransportLeg,
    now: Long,
    onWithdraw: (() -> Unit)? = null,
    withdrawing: Boolean = false,
) {
    val scheme = MaterialTheme.colorScheme
    val critical = change.intent == ChangeRequestIntent.CANCEL
    Surface(
        shape = MaterialTheme.shapes.large,
        color = if (critical) scheme.errorContainer else scheme.tertiaryContainer,
        contentColor = if (critical) scheme.onErrorContainer else scheme.onTertiaryContainer,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            Modifier.padding(ConveneSpacing.md),
            verticalArrangement = Arrangement.spacedBy(ConveneSpacing.sm),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(ConveneSpacing.sm),
            ) {
                Icon(change.intent.icon(), contentDescription = null, modifier = Modifier.size(22.dp))
                TonalStatusChip(change.chipLabel(), change.intent.tone())
                Spacer(Modifier.weight(1f))
                onWithdraw?.let { withdraw ->
                    TextButton(onClick = withdraw, enabled = !withdrawing) {
                        if (withdrawing) {
                            CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp)
                        } else {
                            Text("Withdraw")
                        }
                    }
                }
            }
            change.proposedSchedule?.let { proposed ->
                val off = if (proposed.location == TransportLocation.GOOGLE_MAPS_URL) {
                    "map pin"
                } else {
                    proposed.location.label()
                }
                val campus = (proposed.campusLocation ?: CampusLocation.COLLEGE).label()
                val route = when (leg) {
                    TransportLeg.PICKUP -> "$off → $campus"
                    TransportLeg.DROP -> "$campus → $off"
                }
                Text(
                    "$route · ${tripWhen(proposed.expectedAt, now)}",
                    style = MaterialTheme.typography.titleSmall,
                )
            }
            change.message.takeIf { it.isNotBlank() }?.let { note ->
                Text(
                    note,
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

/**
 * Driver, car and plate. [prominentCall] gives the call button full emphasis for guests;
 * the desk keeps it tonal so the leg's own primary action stands out.
 */
@Composable
internal fun DriverPanel(
    fleet: TransportFleetAssignment,
    cabLabel: String?,
    onCall: () -> Unit,
    prominentCall: Boolean = true,
) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            Modifier.padding(ConveneSpacing.md),
            verticalArrangement = Arrangement.spacedBy(ConveneSpacing.md),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                InitialsAvatar(fleet.driverName)
                Column(Modifier.weight(1f).padding(start = ConveneSpacing.md)) {
                    Text(fleet.driverName, style = MaterialTheme.typography.titleMedium)
                    Text(
                        listOfNotNull(fleet.carModel.takeIf { it.isNotBlank() }, cabLabel).joinToString(" · "),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "Look for",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(end = ConveneSpacing.sm),
                )
                NumberPlate(fleet.registrationNumber)
            }
            if (fleet.driverContact.isNotBlank()) {
                val label = "Call ${fleet.driverName.substringBefore(' ')} · ${fleet.driverContact}"
                val modifier = Modifier.fillMaxWidth().height(48.dp)
                if (prominentCall) {
                    Button(onClick = onCall, modifier = modifier) { CallLabel(label) }
                } else {
                    FilledTonalButton(onClick = onCall, modifier = modifier) { CallLabel(label) }
                }
            }
        }
    }
}

@Composable
private fun CallLabel(label: String) {
    Icon(Icons.Default.Call, contentDescription = null, Modifier.size(18.dp))
    Text(label, Modifier.padding(start = ConveneSpacing.sm), maxLines = 1)
}

/** Registration styled like a plate so it's easy to match against the car at the kerb. */
@Composable
internal fun NumberPlate(registration: String) {
    Surface(
        shape = MaterialTheme.shapes.small,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.onSurface),
    ) {
        Text(
            registration.uppercase(),
            style = MaterialTheme.typography.labelLarge.copy(
                fontFamily = FontFamily.Monospace,
                letterSpacing = 1.sp,
                fontWeight = FontWeight.Bold,
            ),
            modifier = Modifier.padding(horizontal = ConveneSpacing.sm, vertical = ConveneSpacing.xxs),
        )
    }
}

/** Placeholder for a leg the trip doesn't have yet; [onAdd] is null when the viewer can't add it. */
@Composable
internal fun AddLegCard(
    leg: TransportLeg,
    title: String,
    body: String,
    onAdd: (() -> Unit)?,
    enabled: Boolean = true,
) {
    Surface(
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(Modifier.padding(ConveneSpacing.lg), verticalAlignment = Alignment.CenterVertically) {
            Icon(leg.icon(), contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Column(Modifier.weight(1f).padding(horizontal = ConveneSpacing.md)) {
                Text(title, style = MaterialTheme.typography.titleSmall)
                Text(
                    body,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (onAdd != null) {
                FilledTonalButton(onClick = onAdd, enabled = enabled) {
                    Icon(Icons.Default.Add, contentDescription = null, Modifier.size(18.dp))
                    Text("Add ${leg.noun()}", Modifier.padding(start = ConveneSpacing.xs))
                }
            }
        }
    }
}

internal fun TransportLeg.placeLine(location: TransportLocation, mapPin: String): String {
    val place = if (location == TransportLocation.GOOGLE_MAPS_URL) mapPin else location.label()
    return when (this) {
        TransportLeg.PICKUP -> "From $place"
        TransportLeg.DROP -> "To $place"
    }
}

/** Section label for settled legs relative to [now]. */
internal fun earlierSectionLabel(expectedAt: Long, now: Long): String {
    val day = tripDay(expectedAt, now)
    return when (day) {
        "Today" -> "Earlier today"
        "Yesterday" -> "Yesterday"
        else -> day
    }
}
