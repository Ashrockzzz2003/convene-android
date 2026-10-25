@file:OptIn(ExperimentalMaterial3Api::class)

package com.ashapps.convene.ui.posters

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import com.ashapps.convene.ui.components.ConveneModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.ui.graphics.Color
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.ashapps.convene.data.model.Poster
import com.ashapps.convene.data.model.PosterAttachment
import com.ashapps.convene.data.model.PosterAttachmentKind
import com.ashapps.convene.data.model.PosterDraft
import com.ashapps.convene.data.model.PosterStatus
import com.ashapps.convene.data.model.primaryArtwork
import com.ashapps.convene.data.remote.isPresignedExpired
import com.ashapps.convene.data.remote.mimeForAttachmentKind
import com.ashapps.convene.data.remote.openPresignedInOtherApp
import com.ashapps.convene.ui.components.ChoiceChips
import com.ashapps.convene.ui.components.AclLockedHint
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
import com.ashapps.convene.ui.components.PresignedAsyncImage
import com.ashapps.convene.ui.components.ReviewCommentCard
import com.ashapps.convene.ui.components.ReviewCommentComposer
import com.ashapps.convene.ui.components.ReviewProgressRail
import com.ashapps.convene.ui.components.ReviewerChipsRow
import com.ashapps.convene.ui.components.StatusTone
import com.ashapps.convene.ui.components.WorkflowTimeline
import com.ashapps.convene.ui.components.WorkflowTimelineEvent
import com.ashapps.convene.ui.components.actorCaption
import com.ashapps.convene.ui.components.aclDimmed
import com.ashapps.convene.ui.theme.ConveneSpacing
import com.ashapps.convene.ui.util.formatDayTime
import java.util.UUID
import com.ashapps.convene.ui.components.rememberJobRefresh
import kotlinx.coroutines.Job

@Composable
fun PosterDetailScreen(
    poster: Poster,
    versions: List<Poster> = emptyList(),
    canWrite: Boolean = false,
    canReview: Boolean = false,
    canActOnReview: Boolean = false,
    approveGlobally: Boolean = false,
    uploading: Boolean = false,
    errorMessage: String? = null,
    onBack: () -> Unit,
    onStatus: () -> Unit = {},
    onNotify: () -> Unit = {},
    onStaff: () -> Unit = {},
    onSubmit: () -> Unit = {},
    onApprove: () -> Unit = {},
    onReject: (String) -> Unit = {},
    onCancel: () -> Unit = {},
    onEdit: (PosterDraft) -> Unit = {},
    onComment: (String) -> Unit = {},
    onUpload: (ByteArray, String, String?, PosterAttachmentKind, String?) -> Unit = { _, _, _, _, _ -> },
    onAddReviewers: (List<UUID>) -> Unit = {},
    onRemoveReviewer: (UUID) -> Unit = {},
    onRefreshAttachment: (UUID, (String) -> Unit) -> Unit = { _, _ -> },
    onRefresh: () -> Job? = { null },
) {
    val refresh = rememberJobRefresh(onRefresh)
    var showReject by remember { mutableStateOf(false) }
    var showEdit by remember { mutableStateOf(false) }
    var confirmCancel by remember { mutableStateOf(false) }
    var showUpload by remember { mutableStateOf(false) }
    var showAddReviewers by remember { mutableStateOf(false) }
    var previewImages by remember { mutableStateOf<List<PosterAttachment>?>(null) }
    var previewVersion by remember { mutableStateOf<Int?>(null) }
    val context = LocalContext.current
    val tone = poster.status.tone()
    val railIndex = when (poster.status) {
        PosterStatus.DRAFT -> 0
        PosterStatus.IN_REVIEW -> 1
        PosterStatus.APPROVED -> 2
        PosterStatus.REJECTED -> 1
        PosterStatus.CANCELLED -> -1
    }
    LaunchedEffect(poster.version) { previewVersion = null }
    val viewing = previewVersion?.let { v -> versions.find { it.version == v } } ?: poster
    val isLatest = viewing.version == poster.version
    val stageAttachments = viewing.attachments
    val imageAttachments = stageAttachments.filter { it.kind == PosterAttachmentKind.IMAGE }
    val extraFiles = stageAttachments.filter { it.id != stageAttachments.primaryArtwork()?.id }
    val summaryHint = poster.reviewSummary
        ?.takeIf { it.needsMandatoryHint() }
        ?.mandatoryHintLabel()

    DetailContentScaffold(
        title = "Design › Poster",
        onBack = onBack,
        subtitle = poster.venueName.ifBlank { "Poster" },
        onRefresh = refresh.onRefresh,
        refreshing = refresh.refreshing,
        actions = {
            if (!poster.isTerminal) {
                IconButton(onClick = { if (canWrite) showEdit = true }, enabled = canWrite) {
                    Icon(
                        Icons.Default.Edit,
                        contentDescription = "Edit poster",
                        modifier = Modifier.aclDimmed(canWrite),
                    )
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
            ArtworkStage(
                attachments = stageAttachments,
                version = viewing.version,
                isLatest = isLatest,
                onBackToLatest = if (!isLatest) {
                    { previewVersion = null }
                } else {
                    null
                },
                onPreview = { file ->
                    if (file.kind == PosterAttachmentKind.IMAGE) {
                        previewImages = imageAttachments.ifEmpty { listOf(file) }
                    } else {
                        openAttachment(context, poster.id, file, onRefreshAttachment)
                    }
                },
                onOpenExternal = { file ->
                    openAttachment(context, poster.id, file, onRefreshAttachment)
                },
                emptyAction = if (!poster.isTerminal && isLatest) {
                    {
                        DetailTonalAction(
                            if (uploading) "Uploading…" else "Upload artwork",
                            onClick = { showUpload = true },
                            enabled = canWrite && !uploading,
                        )
                    }
                } else {
                    null
                },
            )

            DetailHeroCard {
                DetailHeroHeader(
                    title = poster.title,
                    overline = buildString {
                        append(poster.posterType.name.replace('_', ' '))
                        poster.audienceType?.let { append(" · ${it.replace('_', ' ')}") }
                        append(" · Version ${poster.version}")
                    },
                    status = poster.status.name.replace('_', ' '),
                    statusTone = tone,
                )
                if (railIndex >= 0) {
                    ReviewProgressRail(listOf("Draft", "Review", "Approved"), railIndex)
                }
                if (poster.details.isNotBlank()) {
                    Text(poster.details, style = MaterialTheme.typography.bodyLarge)
                }
            }

            errorMessage?.let { DetailCallout(it) }
            if (poster.isOverdue) {
                DetailCallout("Overdue — needed by ${formatDayTime(poster.dueAt!!)}")
            }
            poster.rejectionReason?.takeIf { poster.status == PosterStatus.REJECTED }?.let {
                DetailCallout("Rejected: $it")
            }
            if (!isLatest) {
                DetailCallout(
                    "Previewing v${viewing.version}. Review actions still apply to latest (v${poster.version}).",
                )
            }

            if (!poster.isTerminal) {
                DetailSectionLabel("Review")
                if (isLatest && stageAttachments.isNotEmpty()) {
                    DetailTonalAction(
                        if (uploading) "Uploading…" else "Upload artwork",
                        onClick = {
                            previewVersion = null
                            showUpload = true
                        },
                        enabled = canWrite && !uploading,
                    )
                    if (!canWrite) AclLockedHint("Upload requires write access")
                }
                if (poster.status == PosterStatus.DRAFT || poster.status == PosterStatus.REJECTED) {
                    DetailPrimaryAction("Submit for review", onClick = onSubmit, enabled = canWrite)
                    if (!canWrite) AclLockedHint()
                }
                if (poster.status == PosterStatus.IN_REVIEW) {
                    DetailTonalAction(
                        if (approveGlobally) "Approve globally" else "Approve",
                        onClick = onApprove,
                        enabled = canActOnReview,
                    )
                    DetailSecondaryAction(
                        "Reject",
                        onClick = { showReject = true },
                        critical = true,
                        enabled = canActOnReview,
                    )
                    if (!canActOnReview) {
                        AclLockedHint("Waiting on assigned reviewers")
                    }
                }
                DetailSecondaryAction(
                    "Cancel poster",
                    onClick = { confirmCancel = true },
                    critical = true,
                    enabled = canWrite,
                )
            }

            DetailSectionLabel("Reviewers")
            ReviewerChipsRow(
                reviewers = poster.reviewers,
                hint = summaryHint,
                onRemovePending = if (canWrite) onRemoveReviewer else null,
            )
            if (!poster.isTerminal) {
                DetailTonalAction(
                    "Add optional reviewers",
                    onClick = { showAddReviewers = true },
                    enabled = canWrite,
                )
                if (!canWrite) AclLockedHint()
            }

            DetailSectionLabel("Details")
            DetailMetricRow {
                DetailMetricTile("Venue", poster.venueName.ifBlank { "—" })
                DetailMetricTile("Event", poster.eventName ?: "—")
            }
            DetailMetricRow {
                DetailMetricTile("Type", poster.posterType.name.replace('_', ' '))
                DetailMetricTile(
                    if (poster.audienceType != null) "Audience" else "Due",
                    poster.audienceType?.replace('_', ' ')
                        ?: poster.dueAt?.let { formatDayTime(it) }
                        ?: "—",
                )
            }
            poster.assignedDesigner?.let {
                Text("Designer · $it", style = MaterialTheme.typography.bodyMedium)
            }

            if (extraFiles.isNotEmpty()) {
                DetailSectionLabel("More files")
                extraFiles.forEach { file ->
                    AttachmentCard(
                        file = file,
                        isCurrent = file.version == poster.version,
                        compact = true,
                        onOpenExternal = {
                            openAttachment(context, poster.id, file, onRefreshAttachment)
                        },
                        onPreview = {
                            if (file.kind == PosterAttachmentKind.IMAGE) {
                                previewImages = imageAttachments.ifEmpty { listOf(file) }
                            } else {
                                openAttachment(context, poster.id, file, onRefreshAttachment)
                            }
                        },
                    )
                }
            }

            if (versions.isNotEmpty()) {
                DetailSectionLabel("Versions")
                Text(
                    "Tap an older version to preview its artwork.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                versions.sortedByDescending { it.version }.forEach { version ->
                    val selected = viewing.version == version.version
                    val latest = version.version == poster.version
                    Surface(
                        Modifier
                            .fillMaxWidth()
                            .clickable {
                                previewVersion = if (latest) null else version.version
                            },
                        shape = MaterialTheme.shapes.large,
                        color = if (selected) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerLow
                        },
                    ) {
                        Column(Modifier.padding(ConveneSpacing.md)) {
                            Text(
                                buildString {
                                    append("v${version.version}")
                                    if (latest) append(" · latest")
                                    append(" · ${version.status.name.replace('_', ' ')}")
                                },
                                style = MaterialTheme.typography.titleSmall,
                            )
                            Text(
                                version.attachments.primaryArtwork()?.name
                                    ?: "${version.attachments.size} file(s) · ${version.title}",
                                style = MaterialTheme.typography.bodySmall,
                                color = LocalContentColor.current.copy(alpha = 0.72f),
                            )
                        }
                    }
                }
            }

            OpsSection(onStatus = onStatus, onNotify = onNotify, onStaff = onStaff)

            DetailSectionLabel("Comments")
            poster.comments.forEach { comment ->
                ReviewCommentCard(
                    author = comment.authorName,
                    authorEmail = comment.authorEmail,
                    body = comment.body,
                    versionLabel = "v${comment.version}",
                )
            }
            if (!poster.isTerminal) {
                if (canWrite) {
                    ReviewCommentComposer(onPost = onComment)
                } else {
                    AclLockedHint("Commenting requires write access")
                }
            }

            DetailSectionLabel("Timeline")
            WorkflowTimeline(
                events = poster.timeline.map {
                    WorkflowTimelineEvent(
                        title = it.message,
                        detail = it.detail,
                        timestamp = formatDayTime(it.occurredAt),
                        actor = actorCaption(it.actorName, it.actorEmail),
                    )
                },
            )
            Spacer(Modifier.height(24.dp))
        }
    }

    previewImages?.let { images ->
        ImagePreviewDialog(
            images = images,
            onDismiss = { previewImages = null },
            onOpenExternal = { file ->
                openAttachment(context, poster.id, file, onRefreshAttachment)
            },
        )
    }

    if (showReject) ConveneModalBottomSheet(onDismissRequest = { showReject = false }) {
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

    if (confirmCancel) ConveneModalBottomSheet(onDismissRequest = { confirmCancel = false }) {
        FormSheetColumn {
            Text("Cancel this poster?", style = MaterialTheme.typography.headlineSmall)
            Button({ onCancel(); confirmCancel = false }, Modifier.fillMaxWidth()) { Text("Cancel poster") }
            TextButton({ confirmCancel = false }, Modifier.fillMaxWidth()) { Text("Keep open") }
            Spacer(Modifier.height(20.dp))
        }
    }

    if (showEdit) ConveneModalBottomSheet(onDismissRequest = { showEdit = false }) {
        PosterFormSheet(
            initial = PosterDraft(
                title = poster.title,
                details = poster.details,
                posterType = poster.posterType,
                audienceType = poster.audienceType,
                venueId = poster.venueId,
                eventId = poster.eventId,
                venueName = poster.venueName,
                eventName = poster.eventName,
                assignedDesigner = poster.assignedDesigner,
                dueAt = poster.dueAt,
                lockVenueEvent = true,
            ),
            canPickVenue = false,
            title = "Edit Poster",
            submitLabel = "Save changes",
            onSave = {
                onEdit(it)
                showEdit = false
            },
        )
    }

    if (showUpload) {
        UploadArtworkSheet(
            onDismiss = { showUpload = false },
            onUpload = { bytes, name, mime, kind, dims ->
                onUpload(bytes, name, mime, kind, dims)
                showUpload = false
            },
        )
    }

    if (showAddReviewers) ConveneModalBottomSheet(onDismissRequest = { showAddReviewers = false }) {
        var raw by remember { mutableStateOf("") }
        FormSheetColumn {
            Text("Add optional reviewers", style = MaterialTheme.typography.headlineSmall)
            Text(
                "Paste user UUIDs, comma-separated.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            OutlinedTextField(raw, { raw = it }, Modifier.fillMaxWidth(), label = { Text("User IDs") }, minLines = 2)
            Button(
                {
                    val ids = raw.split(',', ' ', '\n')
                        .mapNotNull { runCatching { UUID.fromString(it.trim()) }.getOrNull() }
                    if (ids.isNotEmpty()) {
                        onAddReviewers(ids)
                        showAddReviewers = false
                    }
                },
                enabled = raw.isNotBlank(),
                modifier = Modifier.fillMaxWidth(),
            ) { Text("Add") }
            TextButton({ showAddReviewers = false }, Modifier.fillMaxWidth()) { Text("Cancel") }
            Spacer(Modifier.height(20.dp))
        }
    }
}

@Composable
private fun ArtworkStage(
    attachments: List<PosterAttachment>,
    version: Int,
    isLatest: Boolean,
    onPreview: (PosterAttachment) -> Unit,
    onOpenExternal: (PosterAttachment) -> Unit,
    onBackToLatest: (() -> Unit)?,
    emptyAction: (@Composable () -> Unit)?,
) {
    val primary = attachments.primaryArtwork()
    Surface(
        Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.extraLarge,
        color = if (primary?.kind == PosterAttachmentKind.IMAGE) {
            Color.Black
        } else {
            MaterialTheme.colorScheme.surfaceContainerHigh
        },
        border = if (primary == null) {
            BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        } else {
            null
        },
    ) {
        Box(Modifier.fillMaxWidth()) {
            when {
                primary == null -> {
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .heightIn(min = 220.dp)
                            .padding(ConveneSpacing.xl),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(ConveneSpacing.sm, Alignment.CenterVertically),
                    ) {
                        Icon(
                            Icons.Default.Image,
                            contentDescription = null,
                            modifier = Modifier.size(40.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text("No artwork yet", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "Upload the poster file being reviewed — images show here; PDFs open in another app.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                        )
                        emptyAction?.invoke()
                    }
                }
                primary.kind == PosterAttachmentKind.IMAGE && !primary.downloadUrl.isNullOrBlank() -> {
                    PresignedAsyncImage(
                        url = primary.downloadUrl,
                        contentDescription = primary.name,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 220.dp, max = 420.dp)
                            .clickable { onPreview(primary) },
                        contentScale = ContentScale.Fit,
                    )
                }
                else -> {
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .heightIn(min = 180.dp)
                            .clickable { onPreview(primary) }
                            .padding(ConveneSpacing.xl),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(ConveneSpacing.sm, Alignment.CenterVertically),
                    ) {
                        Icon(
                            Icons.Default.Description,
                            contentDescription = null,
                            modifier = Modifier.size(40.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(primary.name, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
                        TextButton(onClick = { onOpenExternal(primary) }) { Text("Open in another app") }
                    }
                }
            }
            Row(
                Modifier
                    .align(Alignment.TopEnd)
                    .padding(ConveneSpacing.sm),
                horizontalArrangement = Arrangement.spacedBy(ConveneSpacing.xs),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = Color.Black.copy(alpha = 0.7f),
                    contentColor = Color.White,
                ) {
                    Text(
                        buildString {
                            append("v$version")
                            if (isLatest) append(" · latest")
                        },
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        style = MaterialTheme.typography.labelMedium,
                    )
                }
                if (onBackToLatest != null) {
                    Surface(
                        onClick = onBackToLatest,
                        shape = MaterialTheme.shapes.small,
                        color = Color.Black.copy(alpha = 0.7f),
                        contentColor = Color.White,
                    ) {
                        Text(
                            "Latest",
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            style = MaterialTheme.typography.labelMedium,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AttachmentCard(
    file: PosterAttachment,
    isCurrent: Boolean,
    onOpenExternal: () -> Unit,
    onPreview: () -> Unit,
    compact: Boolean = false,
) {
    Surface(
        Modifier
            .fillMaxWidth()
            .clickable(onClick = onPreview),
        shape = MaterialTheme.shapes.large,
        color = if (isCurrent) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainerLow
        },
    ) {
        Column(Modifier.padding(ConveneSpacing.md), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (!compact && file.kind == PosterAttachmentKind.IMAGE && !file.downloadUrl.isNullOrBlank()) {
                PresignedAsyncImage(
                    url = file.downloadUrl,
                    contentDescription = file.name,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 160.dp, max = 240.dp),
                    contentScale = ContentScale.Crop,
                )
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(file.name, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                IconButton(onClick = onOpenExternal) {
                    Icon(Icons.Default.OpenInNew, contentDescription = "Open in another app")
                }
            }
            Text(
                listOfNotNull(
                    file.kind.name,
                    file.sizeLabel.takeIf { it.isNotBlank() },
                    file.dimensions,
                ).joinToString(" · "),
                style = MaterialTheme.typography.bodySmall,
                color = LocalContentColor.current.copy(alpha = 0.72f),
            )
            if (!compact) {
                TextButton(onClick = onOpenExternal) { Text("Open in another app") }
            }
        }
    }
}

@Composable
private fun ImagePreviewDialog(
    images: List<PosterAttachment>,
    onDismiss: () -> Unit,
    onOpenExternal: (PosterAttachment) -> Unit,
) {
    val pager = rememberPagerState(pageCount = { images.size })
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(Modifier.fillMaxSize(), color = Color.Black.copy(alpha = 0.94f), contentColor = Color.White) {
            Column(Modifier.fillMaxSize().padding(ConveneSpacing.lg)) {
                val onPreview = ButtonDefaults.textButtonColors(contentColor = Color.White)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    TextButton(onClick = onDismiss, colors = onPreview) { Text("Close") }
                    TextButton(
                        onClick = { onOpenExternal(images[pager.currentPage]) },
                        colors = onPreview,
                    ) {
                        Text("Open in another app")
                    }
                }
                HorizontalPager(state = pager, modifier = Modifier.weight(1f)) { page ->
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        PresignedAsyncImage(
                            url = images[page].downloadUrl,
                            contentDescription = images[page].name,
                            modifier = Modifier.fillMaxWidth().heightIn(max = 520.dp),
                            contentScale = ContentScale.Fit,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun UploadArtworkSheet(
    onDismiss: () -> Unit,
    onUpload: (ByteArray, String, String?, PosterAttachmentKind, String?) -> Unit,
) {
    val context = LocalContext.current
    var kind by remember { mutableStateOf(PosterAttachmentKind.IMAGE) }
    var dimensions by remember { mutableStateOf("") }
    var pendingName by remember { mutableStateOf<String?>(null) }
    var pendingBytes by remember { mutableStateOf<ByteArray?>(null) }
    var pendingMime by remember { mutableStateOf<String?>(null) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        val resolver = context.contentResolver
        val name = uri.lastPathSegment ?: "artwork"
        val mime = resolver.getType(uri)
        val bytes = resolver.openInputStream(uri)?.use { it.readBytes() }
        if (bytes != null) {
            pendingName = name
            pendingBytes = bytes
            pendingMime = mime
            kind = when {
                mime?.contains("pdf") == true -> PosterAttachmentKind.PDF
                mime?.contains("svg") == true -> PosterAttachmentKind.VECTOR
                else -> PosterAttachmentKind.IMAGE
            }
        }
    }
    ConveneModalBottomSheet(onDismissRequest = onDismiss) {
        FormSheetColumn {
            Text("Upload artwork", style = MaterialTheme.typography.headlineSmall)
            DetailTonalAction("Choose file", onClick = { picker.launch("*/*") })
            pendingName?.let { Text("Selected · $it") }
            Text("Kind", style = MaterialTheme.typography.labelLarge)
            ChoiceChips(
                options = PosterAttachmentKind.entries,
                selected = kind,
                onSelect = { kind = it },
                label = { it.name },
            )
            OutlinedTextField(
                dimensions,
                { dimensions = it },
                Modifier.fillMaxWidth(),
                label = { Text("Dimensions (optional)") },
                placeholder = { Text("1080x1920") },
            )
            Button(
                {
                    val bytes = pendingBytes ?: return@Button
                    val name = pendingName ?: "artwork"
                    onUpload(bytes, name, pendingMime, kind, dimensions.trim().ifBlank { null })
                },
                enabled = pendingBytes != null,
                modifier = Modifier.fillMaxWidth(),
            ) { Text("Upload") }
            TextButton(onDismiss, Modifier.fillMaxWidth()) { Text("Cancel") }
            Spacer(Modifier.height(20.dp))
        }
    }
}

private fun openAttachment(
    context: android.content.Context,
    lineageId: UUID,
    file: PosterAttachment,
    onRefresh: (UUID, (String) -> Unit) -> Unit,
) {
    fun open(url: String) {
        val ok = openPresignedInOtherApp(
            context = context,
            url = url,
            mimeType = mimeForAttachmentKind(file.kind.name),
            displayName = file.name,
        )
        if (!ok) {
            // no-op; caller surfaces errors via view model when refresh fails
        }
    }
    val url = file.downloadUrl
    if (url.isNullOrBlank() || isPresignedExpired(file.expiresAt)) {
        onRefresh(file.id) { fresh -> open(fresh) }
    } else {
        open(url)
    }
}
