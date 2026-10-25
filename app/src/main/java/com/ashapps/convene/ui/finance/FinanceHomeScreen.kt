@file:OptIn(ExperimentalMaterial3Api::class)

package com.ashapps.convene.ui.finance

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Description
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import com.ashapps.convene.ui.components.ConveneModalBottomSheet
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ashapps.convene.access.AccessRules.OrgSlug
import com.ashapps.convene.data.model.BillStatus
import com.ashapps.convene.data.model.FinanceBill
import com.ashapps.convene.data.model.FinanceProcurement
import com.ashapps.convene.data.model.FinanceWorkflowStatus
import com.ashapps.convene.data.remote.OrgCatalog
import com.ashapps.convene.ui.components.ConveneCreateFab
import com.ashapps.convene.ui.components.ConveneRootScaffold
import com.ashapps.convene.ui.components.DeskChromeActions
import com.ashapps.convene.ui.components.DetailHeroCard
import com.ashapps.convene.ui.components.DetailHeroHeader
import com.ashapps.convene.ui.components.DetailMetricRow
import com.ashapps.convene.ui.components.DetailMetricTile
import com.ashapps.convene.ui.components.EmptyState
import com.ashapps.convene.ui.components.EnumFilterChips
import com.ashapps.convene.ui.components.ExpressiveGroupHeader
import com.ashapps.convene.ui.components.PresignedAsyncImage
import com.ashapps.convene.ui.components.SearchField
import com.ashapps.convene.ui.components.StatusTone
import com.ashapps.convene.ui.components.TonalStatusChip
import com.ashapps.convene.ui.components.expressiveGroupShape
import com.ashapps.convene.ui.theme.ConveneSpacing
import com.ashapps.convene.ui.util.formatDay
import java.util.UUID

private val procurementStatusOrder = listOf(
    FinanceWorkflowStatus.IN_REVIEW,
    FinanceWorkflowStatus.DRAFT,
    FinanceWorkflowStatus.REJECTED,
    FinanceWorkflowStatus.APPROVED,
    FinanceWorkflowStatus.CANCELLED,
)

private val billStatusOrder = listOf(
    BillStatus.IN_REVIEW,
    BillStatus.DRAFT,
    BillStatus.REJECTED,
    BillStatus.APPROVED,
    BillStatus.CANCELLED,
)

@Composable
fun FinanceHomeScreen(
    onProcurement: (UUID) -> Unit,
    onBill: (UUID) -> Unit,
    viewModel: FinanceViewModel = hiltViewModel(),
    onStaff: (() -> Unit)? = null,
    onAccount: (() -> Unit)? = null,
    venueId: UUID? = null,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var tab by remember { mutableIntStateOf(0) }
    var showCreate by remember { mutableStateOf(false) }
    var procurementStatusFilter by remember { mutableStateOf<FinanceWorkflowStatus?>(null) }
    var billStatusFilter by remember { mutableStateOf<BillStatus?>(null) }
    var query by remember { mutableStateOf("") }

    val scopedProcurements = remember(state.procurements, venueId) {
        if (venueId == null) state.procurements else state.procurements.filter { it.venueId == venueId }
    }
    val scopedBills = remember(state.bills, scopedProcurements, venueId) {
        if (venueId == null) {
            state.bills
        } else {
            val ids = scopedProcurements.map { it.id }.toSet()
            state.bills.filter { it.procurementId in ids }
        }
    }
    val procurements = remember(scopedProcurements, procurementStatusFilter, query) {
        scopedProcurements.filter {
            (procurementStatusFilter == null || it.status == procurementStatusFilter) &&
                matchesProcurementQuery(it, query)
        }
    }
    val bills = remember(scopedBills, billStatusFilter, query) {
        scopedBills.filter {
            (billStatusFilter == null || it.status == billStatusFilter) &&
                matchesBillQuery(it, query)
        }
    }
    val procurementGroups = remember(procurements) {
        procurementStatusOrder.mapNotNull { status ->
            val items = procurements.filter { it.status == status }
            if (items.isEmpty()) null else status to items
        }
    }
    val billGroups = remember(bills) {
        billStatusOrder.mapNotNull { status ->
            val items = bills.filter { it.status == status }
            if (items.isEmpty()) null else status to items
        }
    }

    val inReviewProcurements = scopedProcurements.count { it.status == FinanceWorkflowStatus.IN_REVIEW }
    val approvedProcurements = scopedProcurements.count { it.status == FinanceWorkflowStatus.APPROVED }
    val inReviewBills = scopedBills.count { it.status == BillStatus.IN_REVIEW }
    val overdueBills = scopedBills.count { it.isOverdue }

    ConveneRootScaffold(
        title = "Finance",
        subtitle = when {
            venueId != null -> scopedProcurements.firstOrNull()?.venueName?.ifBlank { "This place" } ?: "This place"
            tab == 0 -> "Spend"
            else -> "Bills"
        },
        onRefresh = { viewModel.load() },
        refreshing = state.loading,
        actions = { DeskChromeActions(onStaff = onStaff, onAccount = onAccount) },
        floatingActionButton = {
            if (tab == 0) {
                ConveneCreateFab(
                    onClick = { showCreate = true },
                    contentDescription = "New procurement",
                    icon = Icons.Default.Add,
                    enabled = state.canWrite,
                )
            }
        },
    ) { padding ->
        LazyColumn(
            Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(ConveneSpacing.lg),
            verticalArrangement = Arrangement.spacedBy(ConveneSpacing.sm),
        ) {
            item {
                DetailHeroCard {
                    DetailHeroHeader(
                        title = if (tab == 0) "Spend" else "Bills",
                        overline = "Finance",
                        status = if (tab == 0) {
                            "${state.procurements.size} requests"
                        } else {
                            "${state.bills.size} bills"
                        },
                        statusTone = StatusTone.Info,
                    )
                    if (tab == 0) {
                        state.summary?.let { summary ->
                            DetailMetricRow {
                                DetailMetricTile("Income", "₹${summary.incomeRupees}", StatusTone.Positive)
                                DetailMetricTile("Available", "₹${summary.availableRupees}", StatusTone.Info)
                            }
                            DetailMetricRow {
                                DetailMetricTile("To dispatch", "₹${summary.pendingDispatchRupees}", StatusTone.Attention)
                                DetailMetricTile("Dispatched", "₹${summary.dispatchedRupees}", StatusTone.Positive)
                            }
                        }
                        DetailMetricRow {
                            DetailMetricTile("Total", scopedProcurements.size.toString(), StatusTone.Info)
                            DetailMetricTile("In review", inReviewProcurements.toString(), StatusTone.Attention)
                            DetailMetricTile("Approved", approvedProcurements.toString(), StatusTone.Positive)
                        }
                    } else {
                        DetailMetricRow {
                            DetailMetricTile("Total", state.bills.size.toString(), StatusTone.Info)
                            DetailMetricTile("In review", inReviewBills.toString(), StatusTone.Attention)
                            DetailMetricTile("Overdue", overdueBills.toString(), StatusTone.Critical)
                        }
                    }
                    state.errorMessage?.let { message ->
                        Text(message, color = MaterialTheme.colorScheme.error)
                    }
                }
            }
            item {
                SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                    listOf("Spend", "Bills").forEachIndexed { index, label ->
                        SegmentedButton(
                            selected = index == tab,
                            onClick = { tab = index },
                            shape = SegmentedButtonDefaults.itemShape(index, 2),
                        ) { Text(label) }
                    }
                }
            }
            item {
                SearchField(
                    query,
                    { query = it },
                    if (tab == 0) "Search title, venue, event, or vertical" else "Search file name or amount",
                )
            }
            if (tab == 0) {
                item {
                    EnumFilterChips(
                        options = FinanceWorkflowStatus.entries,
                        selected = procurementStatusFilter,
                        onSelect = { procurementStatusFilter = it },
                        label = { it.name.replace('_', ' ') },
                        includeAll = true,
                    )
                }
                procurementGroups.forEach { (status, items) ->
                    stickyHeader(key = "proc-$status") {
                        ExpressiveGroupHeader(
                            title = status.name.replace('_', ' '),
                            count = items.size,
                            tone = status.tone(),
                        )
                    }
                    itemsIndexed(items, key = { _, item -> item.id }) { index, item ->
                        ProcurementCard(
                            item = item,
                            showNeedsReview = viewModel.canActOnProcurement(item) &&
                                item.status == FinanceWorkflowStatus.IN_REVIEW,
                            shape = expressiveGroupShape(index, items.size),
                            modifier = Modifier.clickable { onProcurement(item.id) },
                        )
                    }
                }
                if (procurements.isEmpty() && !state.loading) {
                    item {
                        EmptyState(
                            if (query.isBlank() && procurementStatusFilter == null) {
                                "No procurements yet."
                            } else {
                                "No procurements match."
                            },
                        )
                    }
                }
            } else {
                item {
                    EnumFilterChips(
                        options = BillStatus.entries,
                        selected = billStatusFilter,
                        onSelect = { billStatusFilter = it },
                        label = { it.name.replace('_', ' ') },
                        includeAll = true,
                    )
                }
                billGroups.forEach { (status, items) ->
                    stickyHeader(key = "bill-$status") {
                        ExpressiveGroupHeader(
                            title = status.name.replace('_', ' '),
                            count = items.size,
                            tone = status.tone(),
                        )
                    }
                    itemsIndexed(items, key = { _, bill -> bill.id }) { index, bill ->
                        BillCard(
                            bill = bill,
                            procurementTitle = bill.procurementId?.let { pid ->
                                state.procurements.firstOrNull { it.id == pid }?.title
                            },
                            shape = expressiveGroupShape(index, items.size),
                            modifier = Modifier.clickable { onBill(bill.id) },
                        )
                    }
                }
                if (bills.isEmpty() && !state.loading) {
                    item {
                        EmptyState(
                            if (query.isBlank() && billStatusFilter == null) {
                                "No bills yet."
                            } else {
                                "No bills match."
                            },
                        )
                    }
                }
            }
        }
    }
    if (showCreate) {
        ConveneModalBottomSheet(onDismissRequest = { showCreate = false }) {
            ProcurementFormSheet(
                venues = state.venues,
                events = state.events,
                onSave = {
                    viewModel.createProcurement(it)
                    showCreate = false
                },
            )
        }
    }
}

@Composable
fun ProcurementCard(
    item: FinanceProcurement,
    modifier: Modifier = Modifier,
    showNeedsReview: Boolean = false,
    shape: androidx.compose.ui.graphics.Shape = MaterialTheme.shapes.extraLarge,
) {
    val reviewHint = item.reviewSummary
        ?.takeIf { it.needsMandatoryHint() }
        ?.mandatoryHintLabel()
    Card(
        modifier.fillMaxWidth(),
        shape = shape,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
    ) {
        Column(Modifier.padding(ConveneSpacing.lg), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top,
            ) {
                Text(
                    item.title,
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.weight(1f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.width(8.dp))
                TonalStatusChip(item.status.name.replace('_', ' '), item.status.tone())
            }
            if (showNeedsReview) {
                TonalStatusChip(reviewHint ?: "Needs review", StatusTone.Attention)
            }
            Text(
                listOfNotNull(
                    item.category.ifBlank { null },
                    item.venueName.ifBlank { null },
                    item.eventName,
                ).joinToString(" · ").ifBlank { "No venue linked" },
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodyMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom,
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text("Amount", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(item.amount.formatted(), style = MaterialTheme.typography.titleSmall)
                }
                Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    val billCount = item.bills.size.coerceAtLeast(item.linkedBillIds.size)
                    if (billCount > 0) {
                        Text(
                            "$billCount bill${if (billCount == 1) "" else "s"}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                    if (item.requestedBy.isNotBlank()) {
                        Text(
                            "By ${item.requestedBy}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun BillCard(
    bill: FinanceBill,
    modifier: Modifier = Modifier,
    procurementTitle: String? = null,
    shape: androidx.compose.ui.graphics.Shape = MaterialTheme.shapes.extraLarge,
) {
    Card(
        modifier.fillMaxWidth(),
        shape = shape,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
    ) {
        Row(
            Modifier.padding(ConveneSpacing.lg),
            horizontalArrangement = Arrangement.spacedBy(ConveneSpacing.md),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BillThumb(bill)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top,
                ) {
                    Text(
                        bill.displayName,
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.weight(1f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.width(8.dp))
                    TonalStatusChip(bill.status.name.replace('_', ' '), bill.status.tone())
                }
                Text(
                    listOfNotNull(
                        procurementTitle,
                        bill.mimeType?.substringBefore('/')?.replaceFirstChar { it.uppercase() },
                    ).joinToString(" · ").ifBlank { "Bill attachment" },
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom,
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text("Amount", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(bill.amount.formatted(), style = MaterialTheme.typography.titleSmall)
                    }
                    Text(
                        if (bill.isOverdue) "Overdue" else "Due ${formatDay(bill.dueAt)}",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (bill.isOverdue) {
                            MaterialTheme.colorScheme.error
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun BillThumb(bill: FinanceBill) {
    val shape = RoundedCornerShape(16.dp)
    if (bill.isImagePreviewable && !bill.downloadUrl.isNullOrBlank()) {
        PresignedAsyncImage(
            url = bill.downloadUrl,
            contentDescription = bill.displayName,
            modifier = Modifier
                .size(72.dp)
                .clip(shape),
            contentScale = ContentScale.Crop,
        )
    } else {
        Surface(
            Modifier.size(72.dp),
            shape = shape,
            color = MaterialTheme.colorScheme.surfaceContainerHighest,
        ) {
            Column(
                Modifier.fillMaxSize().padding(ConveneSpacing.sm),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Icon(
                    if (bill.isImagePreviewable) Icons.AutoMirrored.Filled.ReceiptLong else Icons.Default.Description,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    bill.fileName.substringAfterLast('.', "").uppercase().ifBlank { "FILE" },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                )
            }
        }
    }
}

internal fun FinanceWorkflowStatus.tone(): StatusTone = when (this) {
    FinanceWorkflowStatus.APPROVED -> StatusTone.Positive
    FinanceWorkflowStatus.IN_REVIEW -> StatusTone.Attention
    FinanceWorkflowStatus.REJECTED, FinanceWorkflowStatus.CANCELLED -> StatusTone.Critical
    FinanceWorkflowStatus.DRAFT -> StatusTone.Neutral
}

internal fun BillStatus.tone(): StatusTone = when (this) {
    BillStatus.APPROVED -> StatusTone.Positive
    BillStatus.IN_REVIEW -> StatusTone.Attention
    BillStatus.REJECTED, BillStatus.CANCELLED -> StatusTone.Critical
    BillStatus.DRAFT -> StatusTone.Neutral
}

private fun matchesProcurementQuery(item: FinanceProcurement, query: String): Boolean {
    val q = query.trim()
    if (q.isEmpty()) return true
    return item.title.contains(q, ignoreCase = true) ||
        item.venueName.contains(q, ignoreCase = true) ||
        item.eventName.orEmpty().contains(q, ignoreCase = true) ||
        item.category.contains(q, ignoreCase = true) ||
        item.requestedBy.contains(q, ignoreCase = true)
}

private fun matchesBillQuery(bill: FinanceBill, query: String): Boolean {
    val q = query.trim()
    if (q.isEmpty()) return true
    return bill.displayName.contains(q, ignoreCase = true) ||
        bill.fileName.contains(q, ignoreCase = true) ||
        bill.billNumber.contains(q, ignoreCase = true) ||
        bill.amount.formatted().contains(q, ignoreCase = true)
}

internal val verticalOrgChoices: List<Pair<OrgSlug, String>> =
    OrgSlug.entries
        .filter { it != OrgSlug.Finance }
        .map { it to OrgCatalog.bySlug.getValue(it) }
