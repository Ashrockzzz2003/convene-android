@file:OptIn(ExperimentalMaterial3Api::class)

package com.ashapps.convene.ui.transport

import android.content.ClipData
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.text.font.FontFamily
import com.ashapps.convene.data.model.TransportLeg
import com.ashapps.convene.ui.components.ConveneModalBottomSheet
import com.ashapps.convene.ui.theme.ConveneSpacing
import java.util.UUID
import kotlinx.coroutines.launch

internal enum class PromptKind { Assign, Complete, Cancel, Schedule }

internal data class TransportPrompt(
    val kind: PromptKind,
    val requestId: UUID,
    val leg: TransportLeg,
)

/** Leg sheets and confirm dialogs shared by the queue and the detail screen. */
@Composable
internal fun TransportPromptHost(
    prompt: TransportPrompt?,
    state: TransportUiState,
    viewModel: TransportViewModel,
    onDismiss: () -> Unit,
) {
    prompt ?: return
    val request = state.requests.firstOrNull { it.id == prompt.requestId } ?: return
    val busy = request.id in state.busyIds
    if (prompt.kind == PromptKind.Schedule) {
        ConveneModalBottomSheet(onDismissRequest = onDismiss) {
            ScheduleLegSheet(
                request = request,
                leg = prompt.leg,
                busy = busy,
                error = state.errorMessage,
                onSchedule = { viewModel.schedule(request.id, prompt.leg, it, onDone = onDismiss) },
            )
        }
        return
    }
    val trip = request.leg(prompt.leg) ?: return
    val item = TripItem(request, prompt.leg, trip)
    when (prompt.kind) {
        PromptKind.Assign -> ConveneModalBottomSheet(onDismissRequest = onDismiss) {
            AssignCabSheet(
                item = item,
                busy = busy,
                error = state.errorMessage,
                onAssign = { type, fleet ->
                    viewModel.allot(request.id, prompt.leg, type, fleet, onDone = onDismiss)
                },
            )
        }
        PromptKind.Complete -> CompleteTripDialog(
            item = item,
            onConfirm = { km -> viewModel.complete(request.id, prompt.leg, km); onDismiss() },
            onDismiss = onDismiss,
        )
        PromptKind.Cancel -> CancelTripDialog(
            item = item,
            onConfirm = { reason -> viewModel.cancel(request.id, prompt.leg, reason); onDismiss() },
            onDismiss = onDismiss,
        )
        PromptKind.Schedule -> Unit
    }
}

/** Surfaces view-model notices (and errors when no sheet is open) as snackbars. */
@Composable
internal fun TransportSnackbarEffects(
    state: TransportUiState,
    viewModel: TransportViewModel,
    snackbar: SnackbarHostState,
    showErrors: Boolean,
) {
    LaunchedEffect(state.notice) {
        val notice = state.notice ?: return@LaunchedEffect
        snackbar.showSnackbar(notice)
        viewModel.consumeNotice()
    }
    LaunchedEffect(state.errorMessage, showErrors) {
        val error = state.errorMessage ?: return@LaunchedEffect
        if (!showErrors || state.requests.isEmpty()) return@LaunchedEffect
        snackbar.showSnackbar(error)
        viewModel.clearError()
    }
}

@Composable
internal fun ProvisionalPasswordDialog(
    guestHint: String?,
    password: String,
    onDismiss: () -> Unit,
) {
    val clipboard = LocalClipboard.current
    val scope = rememberCoroutineScope()
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Guest account created") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(ConveneSpacing.md)) {
                Text(
                    "Share this one-time password${guestHint?.let { " with $it" } ?: ""} so they can " +
                        "track their pickup. It won’t be shown again.",
                )
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surfaceContainerHighest,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    SelectionContainer {
                        Text(
                            password,
                            Modifier.padding(ConveneSpacing.md),
                            style = MaterialTheme.typography.titleLarge,
                            fontFamily = FontFamily.Monospace,
                        )
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Done") } },
        dismissButton = {
            TextButton(
                onClick = {
                    scope.launch {
                        clipboard.setClipEntry(ClipEntry(ClipData.newPlainText("Password", password)))
                    }
                },
            ) { Text("Copy") }
        },
    )
}
