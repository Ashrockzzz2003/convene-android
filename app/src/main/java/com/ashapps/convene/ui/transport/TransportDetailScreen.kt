@file:OptIn(ExperimentalMaterial3Api::class)

package com.ashapps.convene.ui.transport

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.EventBusy
import androidx.compose.material.icons.outlined.LocalTaxi
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Replay
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.TaskAlt
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ashapps.convene.data.model.CabRequest
import com.ashapps.convene.data.model.ChangeRequestIntent
import com.ashapps.convene.data.model.LegStatus
import com.ashapps.convene.data.model.TransportLeg
import com.ashapps.convene.data.model.TripLeg
import com.ashapps.convene.ui.components.AclLockedHint
import com.ashapps.convene.ui.components.ConveneDetailScaffold
import com.ashapps.convene.ui.components.DetailHeroCard
import com.ashapps.convene.ui.components.OpsSection
import com.ashapps.convene.ui.components.TonalStatusChip
import com.ashapps.convene.ui.theme.ConveneSpacing

@Composable
fun TransportDetailScreen(
    request: CabRequest,
    viewModel: TransportViewModel,
    onBack: () -> Unit,
    onStatus: () -> Unit = {},
    onNotify: () -> Unit = {},
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val now = rememberNow()
    val snackbar = remember { SnackbarHostState() }
    var prompt by remember { mutableStateOf<TransportPrompt?>(null) }
    val busy = request.id in state.busyIds

    fun open(kind: PromptKind, leg: TransportLeg) {
        viewModel.clearError()
        prompt = TransportPrompt(kind, request.id, leg)
    }

    TransportSnackbarEffects(state, viewModel, snackbar, showErrors = prompt == null)

    ConveneDetailScaffold(
        title = "Transport › Request",
        onBack = onBack,
        onRefresh = viewModel::load,
        refreshing = state.loading,
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(ConveneSpacing.lg),
            verticalArrangement = Arrangement.spacedBy(ConveneSpacing.md),
        ) {
            DetailHeroCard {
                TonalStatusChip(request.status.label(), request.status.tone())
                Text(request.guestName, style = MaterialTheme.typography.headlineSmallEmphasized)
                request.guestEmail?.takeIf { it.isNotBlank() }?.let { address ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            address,
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        FilledTonalIconButton(onClick = { context.email(address) }) {
                            Icon(Icons.Outlined.Email, contentDescription = "Email guest")
                        }
                    }
                }
                if (busy) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp)
                        Spacer(Modifier.width(ConveneSpacing.sm))
                        Text("Updating…", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
            val openLegs = TransportLeg.entries.mapNotNull { leg ->
                request.leg(leg)?.takeIf { it.status.isOpen }?.let { leg to it }
            }.sortedBy { it.second.expectedAt }
            val settledLegs = TransportLeg.entries.mapNotNull { leg ->
                request.leg(leg)?.takeUnless { it.status.isOpen }?.let { leg to it }
            }.sortedByDescending { it.second.expectedAt }
            val missing = TransportLeg.entries.filter { request.leg(it) == null }

            openLegs.forEach { (leg, trip) ->
                LegCard(
                    leg = leg,
                    trip = trip,
                    now = now,
                    canAct = state.canAllot,
                    busy = busy,
                    onPrompt = { kind -> open(kind, leg) },
                    onUnallot = { viewModel.unallot(request.id, leg) },
                    onReopen = { keepCab -> viewModel.reopen(request.id, leg, keepCab) },
                )
            }
            missing.forEach { leg ->
                AddLegCard(
                    leg = leg,
                    title = "No ${leg.noun()} booked",
                    body = if (leg == TransportLeg.DROP) {
                        "Add it whenever the guest’s return is known."
                    } else {
                        "Add one if the guest needs a ride in."
                    },
                    onAdd = if (state.canAllot) ({ open(PromptKind.Schedule, leg) }) else null,
                    enabled = !busy,
                )
            }
            settledLegs.forEachIndexed { index, (leg, trip) ->
                if (index == 0 || earlierSectionLabel(trip.expectedAt, now) !=
                    earlierSectionLabel(settledLegs[index - 1].second.expectedAt, now)
                ) {
                    TripSectionLabel(earlierSectionLabel(trip.expectedAt, now))
                }
                LegCard(
                    leg = leg,
                    trip = trip,
                    now = now,
                    canAct = state.canAllot,
                    busy = busy,
                    onPrompt = { kind -> open(kind, leg) },
                    onUnallot = { viewModel.unallot(request.id, leg) },
                    onReopen = { keepCab -> viewModel.reopen(request.id, leg, keepCab) },
                )
            }

            if (!state.canAllot) {
                AclLockedHint("Only transport admins can assign cabs or change trips")
            }
            OpsSection(onStatus = onStatus, onNotify = onNotify)
        }
    }

    TransportPromptHost(prompt, state, viewModel, onDismiss = { prompt = null })
}

@Composable
private fun LegCard(
    leg: TransportLeg,
    trip: TripLeg,
    now: Long,
    canAct: Boolean,
    busy: Boolean,
    onPrompt: (PromptKind) -> Unit,
    onUnallot: () -> Unit,
    onReopen: (keepCab: Boolean) -> Unit,
) {
    val context = LocalContext.current
    val overdue = trip.isOverdue(now)
    val open = trip.status.isOpen
    TripLegCard(prominent = open) {
        if (open) {
            TripActiveHeader(
                leg = leg,
                trip = trip,
                now = now,
                mapPin = "a map pin",
                trailing = { if (canAct) LegOverflowMenu(trip, busy, onPrompt, onUnallot, onReopen) },
            )
            TripProgress(trip.status, leg)
        } else {
            TripQuietHeader(
                leg = leg,
                trip = trip,
                now = now,
                mapPin = "a map pin",
                statusLabel = trip.status.label(),
                statusTone = trip.status.tone(),
                trailing = { if (canAct) LegOverflowMenu(trip, busy, onPrompt, onUnallot, onReopen) },
            )
        }

        when (trip.status) {
            LegStatus.SCHEDULED -> TripStatusInset(
                title = if (overdue) "Overdue — still no cab" else "Needs a cab",
                body = if (overdue) {
                    "Assign a driver as soon as you can — the guest’s time has passed."
                } else {
                    "Assign a cab when one is ready."
                },
                critical = overdue,
            )
            LegStatus.ALLOTTED -> trip.fleet?.let { fleet ->
                DriverPanel(
                    fleet = fleet,
                    cabLabel = trip.cabType?.label(),
                    onCall = { context.dial(fleet.driverContact) },
                    prominentCall = false,
                )
            }
            LegStatus.DONE -> Text(
                listOfNotNull(
                    trip.fleet?.let { "Completed with ${it.driverName} (${it.registrationNumber.uppercase()})" } ?: "Completed",
                    trip.distanceKm?.let { "${formatKm(it)} travelled" },
                ).joinToString(" · "),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            LegStatus.CANCELLED -> {
                trip.cancellationReason?.takeIf { it.isNotBlank() }?.let { reason ->
                    Text(reason, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }

        trip.changeRequest?.let { change ->
            ChangeRequestBanner(change = change, leg = leg, now = now)
        }

        if (canAct) {
            when (trip.status) {
                LegStatus.SCHEDULED -> LegPrimaryAction("Assign cab", Icons.Outlined.LocalTaxi, busy) {
                    onPrompt(PromptKind.Assign)
                }
                LegStatus.ALLOTTED -> {
                    when (trip.changeRequest?.intent) {
                        ChangeRequestIntent.CANCEL -> LegPrimaryAction(
                            "Cancel ${leg.noun()}",
                            Icons.Outlined.EventBusy,
                            busy,
                        ) { onPrompt(PromptKind.Cancel) }
                        ChangeRequestIntent.RESCHEDULE -> LegPrimaryAction(
                            "Update time",
                            Icons.Outlined.Schedule,
                            busy,
                        ) { onPrompt(PromptKind.Schedule) }
                        null -> LegPrimaryAction("Complete ${leg.noun()}", Icons.Outlined.TaskAlt, busy) {
                            onPrompt(PromptKind.Complete)
                        }
                    }
                }
                LegStatus.CANCELLED -> OutlinedButton(
                    onClick = { onReopen(false) },
                    enabled = !busy,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(Icons.Outlined.Replay, contentDescription = null, Modifier.size(ButtonDefaults.IconSize))
                    Spacer(Modifier.width(ButtonDefaults.IconSpacing))
                    Text("Reopen ${leg.noun()}")
                }
                LegStatus.DONE -> Unit
            }
        }
    }
}

@Composable
private fun LegOverflowMenu(
    trip: TripLeg,
    busy: Boolean,
    onPrompt: (PromptKind) -> Unit,
    onUnallot: () -> Unit,
    onReopen: (keepCab: Boolean) -> Unit,
) {
    if (trip.status == LegStatus.DONE) return
    var expanded by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { expanded = true }, enabled = !busy) {
            Icon(Icons.Outlined.MoreVert, contentDescription = "More trip actions")
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            val close = { expanded = false }
            when (trip.status) {
                LegStatus.SCHEDULED -> {
                    MenuAction("Change time or place", close) { onPrompt(PromptKind.Schedule) }
                    MenuAction("Cancel trip", close, critical = true) { onPrompt(PromptKind.Cancel) }
                }
                LegStatus.ALLOTTED -> {
                    MenuAction("Change cab", close) { onPrompt(PromptKind.Assign) }
                    MenuAction("Remove cab", close, onClick = onUnallot)
                    MenuAction("Change time or place", close) { onPrompt(PromptKind.Schedule) }
                    MenuAction("Complete trip", close) { onPrompt(PromptKind.Complete) }
                    MenuAction("Cancel trip", close, critical = true) { onPrompt(PromptKind.Cancel) }
                }
                LegStatus.CANCELLED -> {
                    trip.fleet?.let { fleet ->
                        MenuAction("Reopen with ${fleet.driverName}’s cab", close) { onReopen(true) }
                    }
                    MenuAction("Reopen at a new time", close) { onPrompt(PromptKind.Schedule) }
                }
                LegStatus.DONE -> Unit
            }
        }
    }
}

@Composable
private fun MenuAction(
    label: String,
    close: () -> Unit,
    critical: Boolean = false,
    onClick: () -> Unit,
) {
    DropdownMenuItem(
        text = {
            Text(label, color = if (critical) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface)
        },
        onClick = { close(); onClick() },
    )
}

@Composable
private fun LegPrimaryAction(label: String, icon: ImageVector?, busy: Boolean, onClick: () -> Unit) {
    Button(onClick = onClick, enabled = !busy, modifier = Modifier.fillMaxWidth().height(48.dp)) {
        if (icon != null) {
            Icon(icon, null, Modifier.size(ButtonDefaults.IconSize))
            Spacer(Modifier.width(ButtonDefaults.IconSpacing))
        }
        Text(label)
    }
}
