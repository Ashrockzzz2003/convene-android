@file:OptIn(ExperimentalMaterial3Api::class)

package com.ashapps.convene.ui.finance

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import com.ashapps.convene.ui.components.ConveneModalBottomSheet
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.ashapps.convene.access.AccessRules.OrgSlug
import com.ashapps.convene.data.model.BillStatus
import com.ashapps.convene.data.model.deskName
import com.ashapps.convene.data.model.BillFileReplaceDraft
import com.ashapps.convene.data.model.BillUploadDraft
import com.ashapps.convene.data.model.FinanceBill
import com.ashapps.convene.data.model.FinanceProcurement
import com.ashapps.convene.data.model.FinanceSettlement
import com.ashapps.convene.data.model.FinanceWorkflowStatus
import com.ashapps.convene.data.model.HubEventItem
import com.ashapps.convene.data.model.ProcurementDraft
import com.ashapps.convene.data.model.StaffMember
import com.ashapps.convene.data.model.StageAssignee
import com.ashapps.convene.data.model.Venue
import com.ashapps.convene.data.remote.OrgCatalog
import com.ashapps.convene.data.remote.openPresignedInOtherApp
import com.ashapps.convene.ui.components.AclLockedHint
import com.ashapps.convene.ui.components.DetailCallout
import com.ashapps.convene.ui.components.DetailContentScaffold
import com.ashapps.convene.ui.components.DetailHeroCard
import com.ashapps.convene.ui.components.DetailHeroHeader
import com.ashapps.convene.ui.components.DetailHighlightMetric
import com.ashapps.convene.ui.components.DetailMetricRow
import com.ashapps.convene.ui.components.DetailMetricTile
import com.ashapps.convene.ui.components.DetailPrimaryAction
import com.ashapps.convene.ui.components.DetailSecondaryAction
import com.ashapps.convene.ui.components.DetailSectionLabel
import com.ashapps.convene.ui.components.DetailTonalAction
import com.ashapps.convene.ui.components.FilterChipRow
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
import com.ashapps.convene.ui.components.rememberJobRefresh
import kotlinx.coroutines.Job
import com.ashapps.convene.ui.theme.ConveneSpacing
import com.ashapps.convene.ui.util.formatDayTime
import java.util.UUID

@Composable
fun ProcurementDetailScreen(
    item: FinanceProcurement,
    linkedBills: List<FinanceBill> = emptyList(),
    canWrite: Boolean = false,
    canApprove: Boolean = false,
    approveGlobally: Boolean = false,
    canBillWrite: Boolean = false,
    staff: List<StaffMember> = emptyList(),
    financeStaff: List<StaffMember> = emptyList(),
    verticalStaff: List<StaffMember> = emptyList(),
    uploading: Boolean = false,
    errorMessage: String? = null,
    onBack: () -> Unit,
    onStatus: () -> Unit = {},
    onNotify: () -> Unit = {},
    onSubmit: (List<StageAssignee>) -> Unit = {},
    onApprove: () -> Unit = {},
    canDispatch: Boolean = false,
    onDispatch: (Long) -> Unit = {},
    onUndispatch: (Long) -> Unit = {},
    onReject: (String) -> Unit = {},
    onCancel: () -> Unit = {},
    onComment: (String) -> Unit = {},
    onRemoveComment: (UUID) -> Unit = {},
    onOpenBill: (UUID) -> Unit = {},
    onUploadBill: (BillUploadDraft) -> Unit = {},
    onRefresh: () -> Job? = { null },
) {
    val refresh = rememberJobRefresh(onRefresh)
    var showSubmit by remember { mutableStateOf(false) }
    var showReject by remember { mutableStateOf(false) }
    var confirmCancel by remember { mutableStateOf(false) }
    var showUpload by remember { mutableStateOf(false) }
    var showDispatch by remember { mutableStateOf(false) }
    var showUndispatch by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val railIndex = when (item.status) {
        FinanceWorkflowStatus.APPROVED -> 2
        FinanceWorkflowStatus.IN_REVIEW -> 1
        FinanceWorkflowStatus.CANCELLED -> -1
        else -> 0
    }

    DetailContentScaffold(
        "Finance › Procurement",
        onBack,
        subtitle = item.category.ifBlank { "Request" },
        onRefresh = refresh.onRefresh,
        refreshing = refresh.refreshing,
    ) {
        Column(
            Modifier
                .verticalScroll(rememberScrollState())
                .padding(ConveneSpacing.lg),
            verticalArrangement = Arrangement.spacedBy(ConveneSpacing.md),
        ) {
            errorMessage?.let { DetailCallout(it) }
            DetailHeroCard {
                DetailHeroHeader(
                    title = item.title,
                    overline = item.category,
                    status = item.status.name.replace('_', ' '),
                    statusTone = item.status.tone(),
                )
                if (railIndex >= 0) {
                    ReviewProgressRail(listOf("Draft", "Review", "Approved"), railIndex)
                }
            }
            DetailHighlightMetric("Amount", item.amount.formatted())
            DetailSectionLabel("Request")
            DetailMetricRow {
                DetailMetricTile("Vertical", item.category)
                DetailMetricTile("Venue", item.venueName.ifBlank { "—" })
            }
            DetailMetricRow {
                DetailMetricTile("Event", item.eventName ?: "—")
                DetailMetricTile("Requested by", item.requestedBy.ifBlank { "—" })
            }
            if (item.purpose.isNotBlank()) {
                DetailSectionLabel("Purpose")
                Text(item.purpose, style = MaterialTheme.typography.bodyLarge)
            }
            item.rejectionReason?.let { DetailCallout("Rejected · $it") }
            if (
                item.status == FinanceWorkflowStatus.IN_REVIEW &&
                item.reviewSummary?.financeApproved == true &&
                item.reviewSummary?.mandatoryDone != true
            ) {
                DetailCallout("Finance approved — waiting on vertical admin")
            }

            OpsSection(onStatus = onStatus, onNotify = onNotify)

            DetailSectionLabel("Reviewers")
            ReviewerChipsRow(
                reviewers = item.reviewers,
                hint = item.reviewSummary?.takeIf { it.needsMandatoryHint() }?.mandatoryHintLabel(),
            )

            val amount = item.amount.paise
            val marked = item.dispatchedCents ?: 0L
            val left = (amount - marked).coerceAtLeast(0L)
            val canMoveMoney = item.status == FinanceWorkflowStatus.APPROVED && amount > 0 && canDispatch
            if (canMoveMoney) {
                DetailSectionLabel("Dispatch")
                Text(
                    when (item.settlement) {
                        FinanceSettlement.DISPATCHED -> "Dispatched"
                        FinanceSettlement.PARTIALLY_DISPATCHED ->
                            "₹${marked / 100} dispatched · ₹${left / 100} still to go"
                        else -> "Approved. Mark it dispatched when the money goes out."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (item.settlement != FinanceSettlement.DISPATCHED && left > 0) {
                    DetailPrimaryAction("Dispatch", onClick = { showDispatch = true })
                }
                if (marked > 0) {
                    DetailSecondaryAction("Undispatch", onClick = { showUndispatch = true })
                }
            }

            if (!item.isTerminal) {
                DetailSectionLabel("Actions")
                if (item.status == FinanceWorkflowStatus.DRAFT) {
                    DetailPrimaryAction(
                        "Submit for approval",
                        onClick = { showSubmit = true },
                        enabled = canWrite,
                    )
                    if (!canWrite) AclLockedHint()
                }
                if (item.status == FinanceWorkflowStatus.IN_REVIEW) {
                    DetailTonalAction(
                        if (approveGlobally) "Approve globally" else "Approve",
                        onClick = onApprove,
                        enabled = canApprove,
                    )
                    DetailSecondaryAction(
                        "Reject",
                        onClick = { showReject = true },
                        critical = true,
                        enabled = canApprove,
                    )
                    if (!canApprove) AclLockedHint("You can’t act on the current review stage")
                }
                if (item.status != FinanceWorkflowStatus.CANCELLED) {
                    DetailSecondaryAction(
                        "Cancel request",
                        onClick = { confirmCancel = true },
                        critical = true,
                        enabled = canWrite,
                    )
                }
            }

            DetailSectionLabel("Comments")
            item.comments.forEach { comment ->
                ReviewCommentCard(
                    author = comment.authorName,
                    authorEmail = comment.authorEmail,
                    body = comment.body,
                    onRemove = if (canWrite) ({ onRemoveComment(comment.id) }) else null,
                )
            }
            if (!item.isTerminal) {
                if (canWrite) {
                    ReviewCommentComposer(onPost = onComment)
                } else {
                    AclLockedHint("Commenting requires write access")
                }
            }

            DetailSectionLabel("Bills")
            val canAttachBill = item.status != FinanceWorkflowStatus.CANCELLED &&
                item.status != FinanceWorkflowStatus.REJECTED
            if (canAttachBill) {
                DetailTonalAction(
                    if (uploading) "Uploading…" else "Upload bill",
                    onClick = { showUpload = true },
                    enabled = canBillWrite && !uploading,
                )
                if (!canBillWrite) AclLockedHint("Bill upload requires write access")
            }
            if (linkedBills.isEmpty()) {
                Text("No bills yet.", color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else {
                linkedBills.forEach { bill ->
                    Surface(
                        Modifier.fillMaxWidth().clickable { onOpenBill(bill.id) },
                        shape = MaterialTheme.shapes.large,
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                    ) {
                        Column(Modifier.padding(ConveneSpacing.md)) {
                            if (bill.isImagePreviewable && !bill.downloadUrl.isNullOrBlank()) {
                                PresignedAsyncImage(
                                    url = bill.downloadUrl,
                                    contentDescription = bill.displayName,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 96.dp, max = 160.dp),
                                    contentScale = ContentScale.Crop,
                                )
                                Spacer(Modifier.height(8.dp))
                            }
                            Text(bill.displayName, style = MaterialTheme.typography.titleSmall)
                            Text(
                                "${bill.amount.formatted()} · ${bill.status.name.replace('_', ' ')}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            DetailSectionLabel("Timeline")
            WorkflowTimeline(
                events = item.timeline.map {
                    WorkflowTimelineEvent(
                        title = it.title,
                        detail = it.detail,
                        timestamp = formatDayTime(it.occurredAt),
                        actor = actorCaption(it.actorName, it.actorEmail),
                    )
                },
            )
            Spacer(Modifier.height(24.dp))
        }
    }

    if (showSubmit) {
        ConveneModalBottomSheet(onDismissRequest = { showSubmit = false }) {
            SubmitAssigneesSheet(
                financeStaff = financeStaff.ifEmpty { staff },
                verticalStaff = verticalStaff.ifEmpty { staff },
                onSubmit = {
                    onSubmit(it)
                    showSubmit = false
                },
                onDismiss = { showSubmit = false },
            )
        }
    }
    if (showReject) {
        ConveneModalBottomSheet(onDismissRequest = { showReject = false }) {
            var reason by remember { mutableStateOf("") }
            FormSheetColumn {
                Text("Reject procurement", style = MaterialTheme.typography.headlineSmall)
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
    }
    if (confirmCancel) {
        ConveneModalBottomSheet(onDismissRequest = { confirmCancel = false }) {
            FormSheetColumn {
                Text("Cancel this procurement?", style = MaterialTheme.typography.headlineSmall)
                Button({ onCancel(); confirmCancel = false }, Modifier.fillMaxWidth()) { Text("Cancel request") }
                TextButton({ confirmCancel = false }, Modifier.fillMaxWidth()) { Text("Keep open") }
                Spacer(Modifier.height(20.dp))
            }
        }
    }
    if (showDispatch) {
        val defaultRupees = ((item.amount.paise - (item.dispatchedCents ?: 0L)).coerceAtLeast(0L) / 100).toString()
        ConveneModalBottomSheet(onDismissRequest = { showDispatch = false }) {
            var rupees by remember { mutableStateOf(defaultRupees) }
            FormSheetColumn {
                Text("Dispatch", style = MaterialTheme.typography.headlineSmall)
                OutlinedTextField(
                    rupees,
                    { rupees = it.filter { ch -> ch.isDigit() } },
                    Modifier.fillMaxWidth(),
                    label = { Text("Amount (₹)") },
                )
                Button(
                    onClick = {
                        val cents = rupees.toLongOrNull()?.times(100) ?: return@Button
                        onDispatch(cents)
                        showDispatch = false
                    },
                    enabled = rupees.toLongOrNull()?.let { it > 0 } == true,
                    modifier = Modifier.fillMaxWidth(),
                ) { Text("Dispatch") }
                TextButton({ showDispatch = false }, Modifier.fillMaxWidth()) { Text("Cancel") }
                Spacer(Modifier.height(20.dp))
            }
        }
    }
    if (showUndispatch) {
        val defaultRupees = ((item.dispatchedCents ?: 0L) / 100).toString()
        ConveneModalBottomSheet(onDismissRequest = { showUndispatch = false }) {
            var rupees by remember { mutableStateOf(defaultRupees) }
            FormSheetColumn {
                Text("Undispatch", style = MaterialTheme.typography.headlineSmall)
                OutlinedTextField(
                    rupees,
                    { rupees = it.filter { ch -> ch.isDigit() } },
                    Modifier.fillMaxWidth(),
                    label = { Text("Amount (₹)") },
                )
                Button(
                    onClick = {
                        val cents = rupees.toLongOrNull()?.times(100) ?: return@Button
                        onUndispatch(cents)
                        showUndispatch = false
                    },
                    enabled = rupees.toLongOrNull()?.let { it > 0 } == true,
                    modifier = Modifier.fillMaxWidth(),
                ) { Text("Undispatch") }
                TextButton({ showUndispatch = false }, Modifier.fillMaxWidth()) { Text("Cancel") }
                Spacer(Modifier.height(20.dp))
            }
        }
    }
    if (showUpload) {
        ConveneModalBottomSheet(onDismissRequest = { showUpload = false }) {
            UploadBillSheet(
                procurementId = item.id,
                onUpload = {
                    onUploadBill(it)
                    showUpload = false
                },
                onDismiss = { showUpload = false },
            )
        }
    }
}

@Composable
fun BillDetailScreen(
    item: FinanceBill,
    procurementTitle: String? = null,
    versions: List<FinanceBill> = emptyList(),
    canApprove: Boolean = false,
    approveGlobally: Boolean = false,
    canBillWrite: Boolean = false,
    financeStaff: List<StaffMember> = emptyList(),
    verticalStaff: List<StaffMember> = emptyList(),
    errorMessage: String? = null,
    onBack: () -> Unit,
    onStatus: () -> Unit = {},
    onNotify: () -> Unit = {},
    onSubmit: (List<StageAssignee>) -> Unit = {},
    onApprove: () -> Unit = {},
    onReject: (String) -> Unit = {},
    onDelete: () -> Unit = {},
    onOpenProcurement: (UUID) -> Unit = {},
    onReplaceFile: (BillFileReplaceDraft) -> Unit = {},
    onRefresh: () -> Job? = { null },
) {
    val refresh = rememberJobRefresh(onRefresh)
    var showSubmit by remember { mutableStateOf(false) }
    var showReject by remember { mutableStateOf(false) }
    var showHistory by remember { mutableStateOf(false) }
    var showReplace by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val tone = when (item.status) {
        BillStatus.APPROVED -> StatusTone.Positive
        BillStatus.IN_REVIEW -> StatusTone.Attention
        BillStatus.REJECTED, BillStatus.CANCELLED -> StatusTone.Critical
        BillStatus.DRAFT -> StatusTone.Neutral
    }
    val downloadUrl = item.downloadUrl
    val canPreviewImage = item.isImagePreviewable && !downloadUrl.isNullOrBlank()
    val history = versions.ifEmpty { listOf(item) }

    DetailContentScaffold(
        title = "Finance › Bill",
        onBack = onBack,
        subtitle = procurementTitle ?: item.displayName,
        onRefresh = refresh.onRefresh,
        refreshing = refresh.refreshing,
        actions = {
            if (!downloadUrl.isNullOrBlank()) {
                IconButton(
                    onClick = {
                        openPresignedInOtherApp(
                            context,
                            downloadUrl,
                            item.mimeType ?: "application/octet-stream",
                            item.fileName,
                        )
                    },
                ) {
                    Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = "Open file")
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
            errorMessage?.let { DetailCallout(it) }
            DetailHeroCard {
                DetailHeroHeader(
                    title = item.displayName,
                    overline = "Bill · v${item.version}",
                    status = item.status.name.replace('_', ' '),
                    statusTone = tone,
                )
            }
            if (canPreviewImage) {
                DetailSectionLabel("Preview")
                Surface(
                    Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                ) {
                    PresignedAsyncImage(
                        url = downloadUrl,
                        contentDescription = item.displayName,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 200.dp, max = 520.dp)
                            .padding(ConveneSpacing.sm),
                        contentScale = ContentScale.Fit,
                    )
                }
            } else if (!downloadUrl.isNullOrBlank()) {
                DetailSectionLabel("File")
                DetailTonalAction(
                    "Open ${item.fileName.ifBlank { "attachment" }}",
                    onClick = {
                        openPresignedInOtherApp(
                            context,
                            downloadUrl,
                            item.mimeType ?: "application/octet-stream",
                            item.fileName,
                        )
                    },
                )
            }
            DetailHighlightMetric("Amount", item.amount.formatted())
            item.procurementId?.let { pid ->
                DetailTonalAction(
                    "Open procurement${procurementTitle?.let { " · $it" }.orEmpty()}",
                    onClick = { onOpenProcurement(pid) },
                )
            }
            OpsSection(onStatus = onStatus, onNotify = onNotify)
            ReviewerChipsRow(
                reviewers = item.reviewers,
                hint = item.reviewSummary?.takeIf { it.needsMandatoryHint() }?.mandatoryHintLabel(),
            )
            if (
                item.status == BillStatus.IN_REVIEW &&
                item.reviewSummary?.financeApproved == true &&
                item.reviewSummary?.mandatoryDone != true
            ) {
                DetailCallout("Finance approved — waiting on vertical admin")
            }
            DetailTonalAction(
                "Version history (${history.size})",
                onClick = { showHistory = true },
            )
            if (canBillWrite) {
                DetailTonalAction("Replace file", onClick = { showReplace = true })
            }
            DetailSectionLabel("Actions")
            if (item.status == BillStatus.DRAFT) {
                DetailPrimaryAction(
                    "Submit for approval",
                    onClick = { showSubmit = true },
                    enabled = canBillWrite,
                )
                DetailSecondaryAction(
                    "Delete draft",
                    onClick = onDelete,
                    critical = true,
                    enabled = canBillWrite,
                )
                if (!canBillWrite) AclLockedHint()
            }
            if (item.status == BillStatus.IN_REVIEW) {
                DetailTonalAction(
                    if (approveGlobally) "Approve globally" else "Approve",
                    onClick = onApprove,
                    enabled = canApprove,
                )
                DetailSecondaryAction(
                    "Reject",
                    onClick = { showReject = true },
                    critical = true,
                    enabled = canApprove,
                )
                if (!canApprove) AclLockedHint("You can’t act on the current review stage")
            }
            Spacer(Modifier.height(24.dp))
        }
    }
    if (showSubmit) {
        ConveneModalBottomSheet(onDismissRequest = { showSubmit = false }) {
            SubmitAssigneesSheet(
                financeStaff = financeStaff,
                verticalStaff = verticalStaff,
                onSubmit = { onSubmit(it); showSubmit = false },
                onDismiss = { showSubmit = false },
            )
        }
    }
    if (showHistory) {
        ConveneModalBottomSheet(onDismissRequest = { showHistory = false }) {
            FormSheetColumn {
                Text("Bill versions", style = MaterialTheme.typography.headlineSmall)
                history.sortedByDescending { it.version }.forEach { version ->
                    Surface(
                        Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.large,
                        color = if (version.id == item.id) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerLow
                        },
                    ) {
                        Column(Modifier.padding(ConveneSpacing.md)) {
                            Text(
                                "v${version.version} · ${version.displayName}",
                                style = MaterialTheme.typography.titleSmall,
                            )
                            Text(
                                version.status.name.replace('_', ' '),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
                TextButton({ showHistory = false }, Modifier.fillMaxWidth()) { Text("Close") }
                Spacer(Modifier.height(20.dp))
            }
        }
    }
    if (showReplace) {
        ConveneModalBottomSheet(onDismissRequest = { showReplace = false }) {
            ReplaceBillFileSheet(
                lineageId = item.lineageId ?: item.id,
                onReplace = {
                    onReplaceFile(it)
                    showReplace = false
                },
                onDismiss = { showReplace = false },
            )
        }
    }
    if (showReject) {
        ConveneModalBottomSheet(onDismissRequest = { showReject = false }) {
            var reason by remember { mutableStateOf("") }
            FormSheetColumn {
                Text("Reject bill", style = MaterialTheme.typography.headlineSmall)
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
    }
}

@Composable
fun ProcurementFormSheet(
    venues: List<Venue>,
    events: List<HubEventItem>,
    initial: ProcurementDraft? = null,
    title: String = "New procurement",
    onSave: (ProcurementDraft) -> Unit,
) {
    var draftTitle by remember { mutableStateOf(initial?.title.orEmpty()) }
    var description by remember { mutableStateOf(initial?.description.orEmpty()) }
    var verticalOrgId by remember {
        mutableStateOf(initial?.verticalOrgId ?: OrgCatalog.bySlug.getValue(OrgSlug.Hall))
    }
    var amountText by remember {
        mutableStateOf(initial?.amountCents?.let { (it / 100.0).toString() }.orEmpty())
    }
    var venueId by remember { mutableStateOf(initial?.venueId) }
    var venueName by remember { mutableStateOf(initial?.venueName.orEmpty()) }
    var eventId by remember { mutableStateOf(initial?.eventId) }
    var eventName by remember { mutableStateOf(initial?.eventName.orEmpty()) }
    val venueEvents = remember(events, venueId) {
        if (venueId == null) emptyList() else events.filter { it.event.venueId == venueId }
    }

    FormSheetColumn {
        Text(title, style = MaterialTheme.typography.headlineSmall)
        OutlinedTextField(draftTitle, { draftTitle = it }, Modifier.fillMaxWidth(), label = { Text("Title") })
        OutlinedTextField(description, { description = it }, Modifier.fillMaxWidth(), label = { Text("Description") }, minLines = 2)
        OutlinedTextField(amountText, { amountText = it }, Modifier.fillMaxWidth(), label = { Text("Amount (₹)") })
        Text("Vertical org", style = MaterialTheme.typography.labelLarge)
        FilterChipRow {
            verticalOrgChoices.forEach { (slug, orgId) ->
                FilterChip(
                    selected = verticalOrgId == orgId,
                    onClick = { verticalOrgId = orgId },
                    label = { Text(deskName(slug.apiValue)) },
                )
            }
        }
        Text("Venue (optional)", style = MaterialTheme.typography.labelLarge)
        FilterChipRow {
            FilterChip(
                selected = venueId == null,
                onClick = { venueId = null; venueName = ""; eventId = null; eventName = "" },
                label = { Text("None") },
            )
            venues.forEach { venue ->
                FilterChip(
                    selected = venueId == venue.id,
                    onClick = {
                        if (venueId != venue.id) { eventId = null; eventName = "" }
                        venueId = venue.id
                        venueName = venue.name
                    },
                    label = { Text(venue.name) },
                )
            }
        }
        if (venueId != null) {
            Text("Event (optional)", style = MaterialTheme.typography.labelLarge)
            FilterChipRow {
                FilterChip(
                    selected = eventId == null,
                    onClick = { eventId = null; eventName = "" },
                    label = { Text("None") },
                )
                venueEvents.forEach { item ->
                    FilterChip(
                        selected = eventId == item.event.id,
                        onClick = { eventId = item.event.id; eventName = item.event.name },
                        label = { Text(item.event.name) },
                    )
                }
            }
        }
        Button(
            onClick = {
                val rupees = amountText.toDoubleOrNull()
                onSave(
                    ProcurementDraft(
                        title = draftTitle.trim(),
                        description = description.trim(),
                        verticalOrgId = verticalOrgId,
                        amountCents = rupees?.let { (it * 100).toLong() },
                        venueId = venueId,
                        eventId = eventId,
                        venueName = venueName,
                        eventName = eventName.ifBlank { null },
                    ),
                )
            },
            enabled = draftTitle.isNotBlank(),
            modifier = Modifier.fillMaxWidth(),
        ) { Text("Create") }
        Spacer(Modifier.height(20.dp))
    }
}

@Composable
private fun SubmitAssigneesSheet(
    financeStaff: List<StaffMember>,
    verticalStaff: List<StaffMember>,
    onSubmit: (List<StageAssignee>) -> Unit,
    onDismiss: () -> Unit,
) {
    var nameAssignees by remember { mutableStateOf(false) }
    var stage0 by remember { mutableStateOf<UUID?>(null) }
    var stage1 by remember { mutableStateOf<UUID?>(null) }
    FormSheetColumn {
        Text("Submit for approval", style = MaterialTheme.typography.headlineSmall)
        Text(
            "Open slots let any admin of that org approve. Named assignees must already be org admins.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Button(
            onClick = { onSubmit(emptyList()) },
            modifier = Modifier.fillMaxWidth(),
        ) { Text("Submit with open slots") }
        TextButton(
            onClick = { nameAssignees = !nameAssignees },
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(if (nameAssignees) "Hide named assignees" else "Name assignees (optional)")
        }
        if (nameAssignees) {
            Text("Stage 0 · Finance admin", style = MaterialTheme.typography.labelLarge)
            FilterChipRow {
                financeStaff.forEach { member ->
                    FilterChip(
                        selected = stage0 == member.id,
                        onClick = { stage0 = if (stage0 == member.id) null else member.id },
                        label = { Text(member.name) },
                    )
                }
            }
            Text("Stage 1 · Vertical admin", style = MaterialTheme.typography.labelLarge)
            FilterChipRow {
                verticalStaff.forEach { member ->
                    FilterChip(
                        selected = stage1 == member.id,
                        onClick = { stage1 = if (stage1 == member.id) null else member.id },
                        label = { Text(member.name) },
                    )
                }
            }
            Button(
                onClick = {
                    val assignees = buildList {
                        stage0?.let { add(StageAssignee(0, it)) }
                        stage1?.let { add(StageAssignee(1, it)) }
                    }
                    onSubmit(assignees)
                },
                enabled = stage0 != null || stage1 != null,
                modifier = Modifier.fillMaxWidth(),
            ) { Text("Submit with named assignees") }
        }
        TextButton(onDismiss, Modifier.fillMaxWidth()) { Text("Cancel") }
        Spacer(Modifier.height(20.dp))
    }
}

@Composable
private fun UploadBillSheet(
    procurementId: UUID,
    onUpload: (BillUploadDraft) -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    var pendingName by remember { mutableStateOf<String?>(null) }
    var pendingMime by remember { mutableStateOf<String?>(null) }
    var pendingBytes by remember { mutableStateOf<ByteArray?>(null) }
    var amountText by remember { mutableStateOf("") }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        val cr = context.contentResolver
        pendingMime = cr.getType(uri)
        pendingName = uri.lastPathSegment?.substringAfterLast('/') ?: "bill"
        pendingBytes = cr.openInputStream(uri)?.use { it.readBytes() }
    }
    FormSheetColumn {
        Text("Upload bill", style = MaterialTheme.typography.headlineSmall)
        Text(pendingName ?: "No file selected", color = MaterialTheme.colorScheme.onSurfaceVariant)
        Button({ picker.launch("*/*") }, Modifier.fillMaxWidth()) { Text("Choose file") }
        OutlinedTextField(amountText, { amountText = it }, Modifier.fillMaxWidth(), label = { Text("Amount (₹, optional)") })
        Button(
            {
                val bytes = pendingBytes ?: return@Button
                val rupees = amountText.toDoubleOrNull()
                onUpload(
                    BillUploadDraft(
                        procurementId = procurementId,
                        bytes = bytes,
                        fileName = pendingName ?: "bill",
                        mimeType = pendingMime,
                        amountCents = rupees?.let { (it * 100).toLong() },
                    ),
                )
            },
            enabled = pendingBytes != null,
            modifier = Modifier.fillMaxWidth(),
        ) { Text("Upload") }
        TextButton(onDismiss, Modifier.fillMaxWidth()) { Text("Cancel") }
        Spacer(Modifier.height(20.dp))
    }
}

@Composable
private fun ReplaceBillFileSheet(
    lineageId: UUID,
    onReplace: (BillFileReplaceDraft) -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    var pendingName by remember { mutableStateOf<String?>(null) }
    var pendingMime by remember { mutableStateOf<String?>(null) }
    var pendingBytes by remember { mutableStateOf<ByteArray?>(null) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        val cr = context.contentResolver
        pendingMime = cr.getType(uri)
        pendingName = uri.lastPathSegment?.substringAfterLast('/') ?: "bill"
        pendingBytes = cr.openInputStream(uri)?.use { it.readBytes() }
    }
    FormSheetColumn {
        Text("Replace file", style = MaterialTheme.typography.headlineSmall)
        Text(
            "Uploads a new version of this bill. Previous files stay in history.",
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(pendingName ?: "No file selected", color = MaterialTheme.colorScheme.onSurfaceVariant)
        Button({ picker.launch("*/*") }, Modifier.fillMaxWidth()) { Text("Choose file") }
        Button(
            {
                val bytes = pendingBytes ?: return@Button
                onReplace(
                    BillFileReplaceDraft(
                        lineageId = lineageId,
                        bytes = bytes,
                        fileName = pendingName ?: "bill",
                        mimeType = pendingMime,
                    ),
                )
            },
            enabled = pendingBytes != null,
            modifier = Modifier.fillMaxWidth(),
        ) { Text("Replace") }
        TextButton(onDismiss, Modifier.fillMaxWidth()) { Text("Cancel") }
        Spacer(Modifier.height(20.dp))
    }
}
