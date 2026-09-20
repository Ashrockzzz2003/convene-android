@file:OptIn(ExperimentalMaterial3Api::class)

package com.ashapps.convene.ui.posters

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.ashapps.convene.data.model.Poster
import com.ashapps.convene.data.model.PosterDraft
import com.ashapps.convene.data.model.PosterStatus
import com.ashapps.convene.ui.components.DetailCallout
import com.ashapps.convene.ui.components.DetailContentScaffold
import com.ashapps.convene.ui.components.DetailHeroCard
import com.ashapps.convene.ui.components.DetailHeroHeader
import com.ashapps.convene.ui.components.DetailMetricRow
import com.ashapps.convene.ui.components.DetailMetricTile
import com.ashapps.convene.ui.components.DetailPrimaryAction
import com.ashapps.convene.ui.components.DetailSecondaryAction
import com.ashapps.convene.ui.components.DetailSectionLabel
import com.ashapps.convene.ui.components.DetailTonalAction
import com.ashapps.convene.ui.components.FormSheetColumn
import com.ashapps.convene.ui.components.OpsSection
import com.ashapps.convene.ui.components.ReviewCommentCard
import com.ashapps.convene.ui.components.ReviewCommentComposer
import com.ashapps.convene.ui.components.ReviewProgressRail
import com.ashapps.convene.ui.components.StatusTone
import com.ashapps.convene.ui.components.WorkflowTimeline
import com.ashapps.convene.ui.theme.ConveneSpacing
import com.ashapps.convene.ui.util.formatDayTime

@Composable
fun PosterDetailScreen(
    poster: Poster,
    onBack: () -> Unit,
    onStatus: () -> Unit = {},
    onNotify: () -> Unit = {},
    onSubmit: () -> Unit = {},
    onApprove: () -> Unit = {},
    onReject: (String) -> Unit = {},
    onCancel: () -> Unit = {},
    onEdit: (PosterDraft) -> Unit = {},
    onComment: (String) -> Unit = {},
) {
    var showReject by remember { mutableStateOf(false) }
    var showEdit by remember { mutableStateOf(false) }
    var confirmCancel by remember { mutableStateOf(false) }
    val tone = when (poster.status) {
        PosterStatus.APPROVED -> StatusTone.Positive
        PosterStatus.IN_REVIEW -> StatusTone.Attention
        PosterStatus.REJECTED, PosterStatus.CANCELLED -> StatusTone.Critical
        PosterStatus.DRAFT -> StatusTone.Neutral
    }
    val railIndex = when (poster.status) {
        PosterStatus.DRAFT -> 0
        PosterStatus.IN_REVIEW -> 1
        PosterStatus.APPROVED -> 2
        PosterStatus.REJECTED -> 1
        PosterStatus.CANCELLED -> -1
    }

    DetailContentScaffold(
        title = "PR › Poster",
        onBack = onBack,
        subtitle = poster.venueName,
        actions = {
            if (!poster.isTerminal) {
                IconButton(onClick = { showEdit = true }) {
                    Icon(Icons.Default.Edit, contentDescription = "Edit poster")
                }
            }
        },
    ) {
        Column(
            Modifier
                .verticalScroll(rememberScrollState())
                .padding(ConveneSpacing.lg),
            verticalArrangement = Arrangement.spacedBy(ConveneSpacing.md),
        ) {
            DetailHeroCard {
                DetailHeroHeader(
                    title = poster.title,
                    overline = "${poster.posterType.name.replace('_', ' ')} · Version ${poster.version}",
                    status = poster.status.name.replace('_', ' '),
                    statusTone = tone,
                )
                if (railIndex >= 0) {
                    ReviewProgressRail(
                        listOf("Draft", "Review", "Approved"),
                        railIndex,
                    )
                }
            }

            if (poster.isOverdue) {
                DetailCallout("Overdue — needed by ${formatDayTime(poster.dueAt!!)}")
            }
            poster.rejectionReason?.takeIf { poster.status == PosterStatus.REJECTED }?.let {
                DetailCallout("Rejected: $it")
            }

            DetailSectionLabel("Details")
            DetailMetricRow {
                DetailMetricTile("Venue", poster.venueName)
                DetailMetricTile("Requested by", poster.requestedBy)
            }
            poster.eventName?.let {
                Text(it, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.primary)
            }
            if (poster.details.isNotBlank()) {
                Text(poster.details, style = MaterialTheme.typography.bodyLarge)
            }
            poster.assignedDesigner?.let {
                Text("Designer · $it", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
            }
            poster.dueAt?.let {
                Text(
                    "Due · ${formatDayTime(it)}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (poster.isOverdue) MaterialTheme.colorScheme.error
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            DetailSectionLabel("Files")
            if (poster.attachments.isEmpty()) {
                Text(
                    "No artwork uploaded yet.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                poster.attachments.forEach { file ->
                    Surface(
                        Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.large,
                        color = if (file.version == poster.version) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerLow
                        },
                    ) {
                        Column(Modifier.padding(ConveneSpacing.md), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(file.name, style = MaterialTheme.typography.titleSmall)
                                Text("v${file.version}", style = MaterialTheme.typography.labelMedium)
                            }
                            Text(
                                listOfNotNull(
                                    file.kind.name,
                                    file.sizeLabel,
                                    file.dimensions,
                                    "by ${file.uploadedBy}",
                                ).joinToString(" · "),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            OpsSection(onStatus = onStatus, onNotify = onNotify)

            if (!poster.isTerminal) {
                DetailSectionLabel("Review")
                if (poster.status == PosterStatus.DRAFT || poster.status == PosterStatus.REJECTED) {
                    DetailPrimaryAction("Submit for review", onClick = onSubmit)
                }
                if (poster.status == PosterStatus.IN_REVIEW) {
                    DetailTonalAction("Approve", onClick = onApprove)
                    DetailSecondaryAction("Reject", onClick = { showReject = true }, critical = true)
                }
                DetailSecondaryAction("Cancel poster", onClick = { confirmCancel = true }, critical = true)
            }

            DetailSectionLabel("Comments")
            poster.comments.forEach { comment ->
                ReviewCommentCard(
                    author = comment.authorName,
                    body = comment.body,
                    versionLabel = "v${comment.version}",
                )
            }
            if (!poster.isTerminal) {
                ReviewCommentComposer(onPost = onComment)
            }

            DetailSectionLabel("Timeline")
            WorkflowTimeline(
                events = poster.timeline.map { it.message to it.detail },
            )
            Spacer(Modifier.height(24.dp))
        }
    }

    if (showReject) ModalBottomSheet(onDismissRequest = { showReject = false }) {
        var reason by remember { mutableStateOf("") }
        FormSheetColumn {
            Text("Reject poster", style = MaterialTheme.typography.headlineSmall)
            OutlinedTextField(reason, { reason = it }, Modifier.fillMaxWidth(), label = { Text("Reason") }, minLines = 2)
            Button(
                { onReject(reason.trim()); showReject = false },
                enabled = reason.isNotBlank(),
                modifier = Modifier.fillMaxWidth(),
            ) { Text("Reject") }
            TextButton({ showReject = false }, Modifier.fillMaxWidth()) { Text("Cancel") }
            Spacer(Modifier.height(20.dp))
        }
    }

    if (confirmCancel) ModalBottomSheet(onDismissRequest = { confirmCancel = false }) {
        FormSheetColumn {
            Text("Cancel this poster?", style = MaterialTheme.typography.headlineSmall)
            Text(
                "This stops the request. You can still view the timeline.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Button(
                { onCancel(); confirmCancel = false },
                modifier = Modifier.fillMaxWidth(),
            ) { Text("Cancel poster") }
            TextButton({ confirmCancel = false }, Modifier.fillMaxWidth()) { Text("Keep open") }
            Spacer(Modifier.height(20.dp))
        }
    }

    if (showEdit) ModalBottomSheet(onDismissRequest = { showEdit = false }) {
        PosterFormSheet(
            initial = PosterDraft(
                title = poster.title,
                details = poster.details,
                posterType = poster.posterType,
                venueName = poster.venueName,
                eventName = poster.eventName,
                assignedDesigner = poster.assignedDesigner,
                dueAt = poster.dueAt,
            ),
            title = "Edit Poster",
            submitLabel = "Save changes",
            onSave = {
                onEdit(it)
                showEdit = false
            },
        )
    }
}
