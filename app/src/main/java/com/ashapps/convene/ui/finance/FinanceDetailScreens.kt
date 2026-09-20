@file:OptIn(ExperimentalMaterial3Api::class)

package com.ashapps.convene.ui.finance

import androidx.compose.foundation.clickable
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
import com.ashapps.convene.data.model.BillDraft
import com.ashapps.convene.data.model.BillStatus
import com.ashapps.convene.data.model.FinanceBill
import com.ashapps.convene.data.model.FinanceComment
import com.ashapps.convene.data.model.FinanceProcurement
import com.ashapps.convene.data.model.FinanceWorkflowStatus
import com.ashapps.convene.data.model.Money
import com.ashapps.convene.ui.components.ChoiceChips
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
import com.ashapps.convene.ui.components.FormSheetColumn
import com.ashapps.convene.ui.components.OpsSection
import com.ashapps.convene.ui.components.ReviewCommentCard
import com.ashapps.convene.ui.components.ReviewCommentComposer
import com.ashapps.convene.ui.components.ReviewProgressRail
import com.ashapps.convene.ui.components.StatusTone
import com.ashapps.convene.ui.components.WorkflowTimeline
import com.ashapps.convene.ui.theme.ConveneSpacing
import com.ashapps.convene.ui.util.formatDay
import com.ashapps.convene.ui.util.formatDayTime
import java.util.UUID

@Composable
fun ProcurementDetailScreen(
    item: FinanceProcurement,
    linkedBills: List<FinanceBill> = emptyList(),
    onBack: () -> Unit,
    onStatus: () -> Unit = {},
    onNotify: () -> Unit = {},
    onUpdateStatus: (FinanceWorkflowStatus) -> Unit = {},
    onComment: (String) -> Unit = {},
    onEditComment: (UUID, String) -> Unit = { _, _ -> },
    onRemoveComment: (UUID) -> Unit = {},
    onOpenBill: (UUID) -> Unit = {},
) {
    var editingComment by remember { mutableStateOf<FinanceComment?>(null) }
    val tone = when (item.status) {
        FinanceWorkflowStatus.APPROVED -> StatusTone.Positive
        FinanceWorkflowStatus.PENDING_APPROVAL -> StatusTone.Attention
        FinanceWorkflowStatus.REJECTED, FinanceWorkflowStatus.CANCELLED -> StatusTone.Critical
        FinanceWorkflowStatus.DRAFT -> StatusTone.Neutral
    }
    val railIndex = when (item.status) {
        FinanceWorkflowStatus.APPROVED -> 2
        FinanceWorkflowStatus.PENDING_APPROVAL -> 1
        FinanceWorkflowStatus.CANCELLED -> -1
        else -> 0
    }

    DetailContentScaffold("Finance › Procurement", onBack, subtitle = item.vendorName) {
        Column(
            Modifier
                .verticalScroll(rememberScrollState())
                .padding(ConveneSpacing.lg),
            verticalArrangement = Arrangement.spacedBy(ConveneSpacing.md),
        ) {
            DetailHeroCard {
                DetailHeroHeader(
                    title = item.title,
                    overline = item.category,
                    status = item.status.name.replace('_', ' '),
                    statusTone = tone,
                )
                if (railIndex >= 0) {
                    ReviewProgressRail(listOf("Draft", "Review", "Approved"), railIndex)
                }
            }

            DetailHighlightMetric("Amount", item.amount.formatted())

            DetailSectionLabel("Request")
            DetailMetricRow {
                DetailMetricTile("Category", item.category)
                DetailMetricTile("Venue", item.venueName)
            }
            DetailMetricRow {
                DetailMetricTile("Requested by", item.requestedBy)
                DetailMetricTile("Vendor", item.vendorName)
            }
            item.neededBy?.let {
                Text(
                    "Needed by · ${formatDayTime(it)}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            DetailSectionLabel("Purpose")
            Text(item.purpose, style = MaterialTheme.typography.bodyLarge)

            OpsSection(onStatus = onStatus, onNotify = onNotify)

            if (!item.isTerminal) {
                DetailSectionLabel("Review")
                if (item.status == FinanceWorkflowStatus.DRAFT || item.status == FinanceWorkflowStatus.REJECTED) {
                    DetailPrimaryAction(
                        "Submit for approval",
                        onClick = { onUpdateStatus(FinanceWorkflowStatus.PENDING_APPROVAL) },
                    )
                }
                if (item.status == FinanceWorkflowStatus.PENDING_APPROVAL) {
                    DetailTonalAction("Approve", onClick = { onUpdateStatus(FinanceWorkflowStatus.APPROVED) })
                    DetailSecondaryAction(
                        "Reject",
                        onClick = { onUpdateStatus(FinanceWorkflowStatus.REJECTED) },
                        critical = true,
                    )
                }
                if (item.status != FinanceWorkflowStatus.CANCELLED) {
                    DetailSecondaryAction(
                        "Cancel request",
                        onClick = { onUpdateStatus(FinanceWorkflowStatus.CANCELLED) },
                        critical = true,
                    )
                }
            }

            DetailSectionLabel("Comments")
            item.comments.forEach { comment ->
                ReviewCommentCard(
                    author = comment.authorName,
                    body = comment.body,
                    versionLabel = "v${comment.version}",
                    onEdit = { editingComment = comment },
                    onRemove = { onRemoveComment(comment.id) },
                )
            }
            if (!item.isTerminal) {
                ReviewCommentComposer(onPost = onComment)
            }

            DetailSectionLabel("Linked Bills")
            if (linkedBills.isEmpty()) {
                Text(
                    "No bills linked.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                linkedBills.forEach { bill ->
                    Surface(
                        Modifier
                            .fillMaxWidth()
                            .clickable { onOpenBill(bill.id) },
                        shape = MaterialTheme.shapes.large,
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                    ) {
                        Column(Modifier.padding(ConveneSpacing.md)) {
                            Text(bill.billNumber, style = MaterialTheme.typography.titleSmall)
                            Text(
                                "${bill.vendorName} · ${bill.amount.formatted()} · ${bill.status.name}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            DetailSectionLabel("Timeline")
            WorkflowTimeline(events = item.timeline.map { it.title to it.detail })
            Spacer(Modifier.height(24.dp))
        }
    }

    editingComment?.let { comment ->
        ModalBottomSheet(onDismissRequest = { editingComment = null }) {
            var body by remember { mutableStateOf(comment.body) }
            FormSheetColumn {
                Text("Edit comment", style = MaterialTheme.typography.headlineSmall)
                OutlinedTextField(body, { body = it }, Modifier.fillMaxWidth(), label = { Text("Comment") }, minLines = 3)
                Button(
                    {
                        onEditComment(comment.id, body.trim())
                        editingComment = null
                    },
                    enabled = body.isNotBlank(),
                    modifier = Modifier.fillMaxWidth(),
                ) { Text("Save") }
                TextButton({ editingComment = null }, Modifier.fillMaxWidth()) { Text("Cancel") }
                Spacer(Modifier.height(20.dp))
            }
        }
    }
}

@Composable
fun BillDetailScreen(
    item: FinanceBill,
    procurementTitle: String? = null,
    onBack: () -> Unit,
    onStatus: () -> Unit = {},
    onNotify: () -> Unit = {},
    onCancel: () -> Unit = {},
    onEdit: (BillDraft) -> Unit = {},
    onOpenProcurement: (UUID) -> Unit = {},
    procurements: List<FinanceProcurement> = emptyList(),
) {
    var showEdit by remember { mutableStateOf(false) }
    var confirmCancel by remember { mutableStateOf(false) }
    val tone = when (item.status) {
        BillStatus.PAID -> StatusTone.Positive
        BillStatus.SUBMITTED -> StatusTone.Attention
        BillStatus.CANCELLED -> StatusTone.Critical
        BillStatus.DRAFT -> StatusTone.Neutral
    }
    val canEdit = item.status != BillStatus.CANCELLED

    DetailContentScaffold(
        title = "Finance › Bill",
        onBack = onBack,
        subtitle = item.vendorName,
        actions = {
            if (canEdit) {
                IconButton(onClick = { showEdit = true }) {
                    Icon(Icons.Default.Edit, contentDescription = "Edit bill")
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
                    title = item.billNumber,
                    overline = item.vendorName,
                    status = item.status.name,
                    statusTone = tone,
                )
            }
            DetailHighlightMetric("Amount", item.amount.formatted())

            DetailSectionLabel("Bill")
            DetailMetricRow {
                DetailMetricTile("Issued", formatDay(item.issuedAt))
                DetailMetricTile(
                    "Due",
                    formatDay(item.dueAt),
                    tone = if (item.isOverdue) StatusTone.Critical else StatusTone.Info,
                )
            }
            if (item.isOverdue) DetailCallout("This bill is overdue.")

            if (item.notes.isNotBlank()) {
                DetailSectionLabel("Notes")
                Text(item.notes, style = MaterialTheme.typography.bodyLarge)
            }

            OpsSection(onStatus = onStatus, onNotify = onNotify)

            DetailSectionLabel("Procurement")
            if (item.procurementId != null) {
                Surface(
                    Modifier
                        .fillMaxWidth()
                        .clickable { onOpenProcurement(item.procurementId) },
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                ) {
                    Column(Modifier.padding(ConveneSpacing.md)) {
                        Text(
                            procurementTitle ?: "Linked procurement",
                            style = MaterialTheme.typography.titleSmall,
                        )
                        Text(
                            "Open request",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            } else {
                Text(
                    "Not linked",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            if (canEdit && item.status != BillStatus.PAID) {
                DetailSecondaryAction("Cancel bill", onClick = { confirmCancel = true }, critical = true)
            }
            Spacer(Modifier.height(24.dp))
        }
    }

    if (confirmCancel) ModalBottomSheet(onDismissRequest = { confirmCancel = false }) {
        FormSheetColumn {
            Text("Cancel this bill?", style = MaterialTheme.typography.headlineSmall)
            Button({ onCancel(); confirmCancel = false }, Modifier.fillMaxWidth()) { Text("Cancel bill") }
            TextButton({ confirmCancel = false }, Modifier.fillMaxWidth()) { Text("Keep open") }
            Spacer(Modifier.height(20.dp))
        }
    }

    if (showEdit) ModalBottomSheet(onDismissRequest = { showEdit = false }) {
        BillEditor(
            initial = BillDraft(
                procurementId = item.procurementId,
                billNumber = item.billNumber,
                vendorName = item.vendorName,
                amount = item.amount,
                status = item.status,
                notes = item.notes,
                issuedAt = item.issuedAt,
                dueAt = item.dueAt,
            ),
            procurements = procurements,
            title = "Edit Bill",
            submitLabel = "Save changes",
            onSave = {
                onEdit(it)
                showEdit = false
            },
        )
    }
}

@Composable
fun BillEditor(
    initial: BillDraft? = null,
    procurements: List<FinanceProcurement> = emptyList(),
    title: String = "New Bill",
    submitLabel: String = "Save bill",
    onSave: (BillDraft) -> Unit,
) {
    var number by remember { mutableStateOf(initial?.billNumber.orEmpty()) }
    var vendor by remember { mutableStateOf(initial?.vendorName.orEmpty()) }
    var amount by remember {
        mutableStateOf(
            initial?.amount?.paise?.let { (it / 100).toString() }.orEmpty(),
        )
    }
    var status by remember { mutableStateOf(initial?.status ?: BillStatus.DRAFT) }
    var notes by remember { mutableStateOf(initial?.notes.orEmpty()) }
    var issuedAt by remember { mutableStateOf(initial?.issuedAt ?: System.currentTimeMillis()) }
    var dueAt by remember {
        mutableStateOf(initial?.dueAt ?: (System.currentTimeMillis() + 7L * 86_400_000))
    }
    var linkId by remember { mutableStateOf(initial?.procurementId) }
    val statusOptions = BillStatus.entries.filter { it != BillStatus.CANCELLED }

    FormSheetColumn {
        Text(title, style = MaterialTheme.typography.headlineSmall)
        OutlinedTextField(number, { number = it }, Modifier.fillMaxWidth(), label = { Text("Bill number") })
        OutlinedTextField(vendor, { vendor = it }, Modifier.fillMaxWidth(), label = { Text("Vendor") })
        OutlinedTextField(
            amount,
            { amount = it.filter(Char::isDigit) },
            Modifier.fillMaxWidth(),
            label = { Text("Amount in rupees") },
        )
        Text("Status", style = MaterialTheme.typography.labelLarge)
        ChoiceChips(
            options = statusOptions,
            selected = status,
            onSelect = { status = it },
            label = { it.name },
        )
        Text("Issued · ${formatDay(issuedAt)}", style = MaterialTheme.typography.bodyMedium)
        Text("Due · ${formatDay(dueAt)}", style = MaterialTheme.typography.bodyMedium)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(ConveneSpacing.sm)) {
            TextButton({ issuedAt = System.currentTimeMillis() }) { Text("Issued today") }
            TextButton({ dueAt = System.currentTimeMillis() + 7L * 86_400_000 }) { Text("Due in 7 days") }
        }
        if (procurements.isNotEmpty()) {
            Text("Link procurement", style = MaterialTheme.typography.labelLarge)
            ChoiceChips(
                options = listOf(null) + procurements.map { it.id },
                selected = linkId,
                onSelect = { linkId = it },
                label = { id ->
                    if (id == null) "None"
                    else procurements.firstOrNull { it.id == id }?.title ?: id.toString().take(8)
                },
            )
        }
        OutlinedTextField(notes, { notes = it }, Modifier.fillMaxWidth(), label = { Text("Notes") }, minLines = 2)
        Button(
            {
                onSave(
                    BillDraft(
                        procurementId = linkId,
                        billNumber = number,
                        vendorName = vendor,
                        amount = Money((amount.toLongOrNull() ?: 0) * 100),
                        status = status,
                        notes = notes,
                        issuedAt = issuedAt,
                        dueAt = dueAt.coerceAtLeast(issuedAt),
                    ),
                )
            },
            enabled = number.isNotBlank() && vendor.isNotBlank() && (amount.toLongOrNull() ?: 0) > 0,
            modifier = Modifier.fillMaxWidth(),
        ) { Text(submitLabel) }
        Spacer(Modifier.height(20.dp))
    }
}
