@file:OptIn(ExperimentalMaterial3Api::class)

package com.ashapps.convene.ui.finance

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ashapps.convene.data.model.FinanceWorkflowStatus
import com.ashapps.convene.ui.components.ConveneCreateFab
import com.ashapps.convene.ui.components.ConveneRootScaffold
import com.ashapps.convene.ui.components.EnumFilterChips
import com.ashapps.convene.ui.components.StatusTone
import com.ashapps.convene.ui.components.TonalStatusChip
import com.ashapps.convene.ui.theme.ConveneSpacing
import com.ashapps.convene.ui.util.formatDay
import java.util.UUID

@Composable
fun FinanceHomeScreen(
    onProcurement: (UUID) -> Unit,
    onBill: (UUID) -> Unit,
    viewModel: FinanceViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var tab by remember { mutableIntStateOf(0) }
    var addBill by remember { mutableStateOf(false) }
    var statusFilter by remember { mutableStateOf<FinanceWorkflowStatus?>(null) }
    val procurements = state.procurements.filter {
        statusFilter == null || it.status == statusFilter
    }
    ConveneRootScaffold(
        title = "Finance",
        subtitle = if (tab == 0) "Procurements" else "Bills",
        floatingActionButton = {
            if (tab == 1) {
                ConveneCreateFab(
                    onClick = { addBill = true },
                    contentDescription = "Add bill",
                    icon = Icons.Default.Add,
                )
            }
        },
    ) { padding ->
        Column(Modifier.padding(padding)) {
            SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth().padding(horizontal = ConveneSpacing.lg)) {
                listOf("Procurements", "Bills").forEachIndexed { index, label ->
                    SegmentedButton(index == tab, { tab = index }, SegmentedButtonDefaults.itemShape(index, 2)) {
                        Text(label)
                    }
                }
            }
            LazyColumn(
                contentPadding = PaddingValues(ConveneSpacing.lg),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (tab == 0) {
                    item {
                        EnumFilterChips(
                            options = FinanceWorkflowStatus.entries,
                            selected = statusFilter,
                            onSelect = { statusFilter = it },
                            label = { it.name.replace('_', ' ') },
                        )
                    }
                    items(procurements, key = { it.id }) { item ->
                        val tone = when (item.status) {
                            FinanceWorkflowStatus.APPROVED -> StatusTone.Positive
                            FinanceWorkflowStatus.PENDING_APPROVAL -> StatusTone.Attention
                            FinanceWorkflowStatus.REJECTED, FinanceWorkflowStatus.CANCELLED -> StatusTone.Critical
                            FinanceWorkflowStatus.DRAFT -> StatusTone.Neutral
                        }
                        Card(
                            Modifier
                                .fillMaxWidth()
                                .clickable { onProcurement(item.id) },
                            shape = MaterialTheme.shapes.extraLarge,
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            ),
                        ) {
                            Column(
                                Modifier.padding(ConveneSpacing.lg),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Row(
                                    Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text(item.title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                                    TonalStatusChip(item.status.name.replace('_', ' '), tone)
                                }
                                Text(
                                    "${item.vendorName} · ${item.amount.formatted()}",
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                item.neededBy?.let {
                                    Text(
                                        "Needed by ${formatDay(it)}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                }
                            }
                        }
                    }
                } else {
                    items(state.bills, key = { it.id }) { bill ->
                        ListItem(
                            headlineContent = { Text(bill.billNumber) },
                            modifier = Modifier.clickable { onBill(bill.id) },
                            supportingContent = {
                                Text(
                                    buildString {
                                        append("${bill.vendorName} · ${bill.amount.formatted()}")
                                        if (bill.isOverdue) append(" · Overdue")
                                        else append(" · Due ${formatDay(bill.dueAt)}")
                                    },
                                )
                            },
                            trailingContent = { Text(bill.status.name) },
                        )
                    }
                }
            }
        }
    }
    if (addBill) ModalBottomSheet(onDismissRequest = { addBill = false }) {
        BillEditor(
            procurements = state.procurements,
            onSave = {
                viewModel.createBill(it)
                addBill = false
            },
        )
    }
}
