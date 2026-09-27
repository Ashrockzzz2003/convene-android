@file:OptIn(ExperimentalMaterial3Api::class)

package com.ashapps.convene.ui.notify

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ashapps.convene.data.model.NotificationDraft
import com.ashapps.convene.data.model.NotificationScope
import com.ashapps.convene.data.model.SentNotificationRecord
import com.ashapps.convene.ui.components.ConveneDetailScaffold
import com.ashapps.convene.ui.components.DetailHeroCard
import com.ashapps.convene.ui.components.DetailHeroHeader
import com.ashapps.convene.ui.components.DetailPrimaryAction
import com.ashapps.convene.ui.components.DetailSectionLabel
import com.ashapps.convene.ui.components.EmptyState
import com.ashapps.convene.ui.components.StatusTone
import com.ashapps.convene.ui.components.rememberJobRefresh
import com.ashapps.convene.ui.theme.ConveneSpacing
import com.ashapps.convene.ui.util.formatDayTime

@Composable
fun NotifyScreen(
    scope: NotificationScope,
    onBack: () -> Unit,
    viewModel: NotifyViewModel = hiltViewModel(),
) {
    val history by viewModel.records.collectAsStateWithLifecycle()
    var subject by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("") }
    var to by remember { mutableStateOf("Involved staff") }
    var cc by remember { mutableStateOf("") }
    LaunchedEffect(scope) { viewModel.load(scope) }
    val refresh = rememberJobRefresh { viewModel.load(scope) }

    ConveneDetailScaffold(
        title = "Ops › Notify",
        onBack = onBack,
        subtitle = scope.type.name.replace('_', ' ').lowercase().replaceFirstChar(Char::uppercase),
        onRefresh = refresh.onRefresh,
        refreshing = refresh.refreshing,
    ) { padding ->
        LazyColumn(
            Modifier.padding(padding),
            contentPadding = PaddingValues(ConveneSpacing.lg),
            verticalArrangement = Arrangement.spacedBy(ConveneSpacing.md),
        ) {
            item {
                DetailHeroCard {
                    DetailHeroHeader(
                        title = "Notify team",
                        overline = "Message",
                        status = if (history.isEmpty()) "New" else "${history.size} sent",
                        statusTone = if (history.isEmpty()) StatusTone.Neutral else StatusTone.Info,
                    )
                    Text(
                        "Reach people involved with this target.",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.extraLarge,
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                ) {
                    Column(
                        Modifier.padding(ConveneSpacing.lg),
                        verticalArrangement = Arrangement.spacedBy(ConveneSpacing.md),
                    ) {
                        Text("Compose", style = MaterialTheme.typography.titleLarge)
                        OutlinedTextField(
                            value = to,
                            onValueChange = { to = it },
                            modifier = Modifier.fillMaxWidth(),
                            label = { Text("To") },
                        )
                        OutlinedTextField(
                            value = cc,
                            onValueChange = { cc = it },
                            modifier = Modifier.fillMaxWidth(),
                            label = { Text("Cc (optional)") },
                        )
                        OutlinedTextField(
                            value = subject,
                            onValueChange = { subject = it },
                            modifier = Modifier.fillMaxWidth(),
                            label = { Text("Subject") },
                        )
                        OutlinedTextField(
                            value = message,
                            onValueChange = { message = it },
                            modifier = Modifier.fillMaxWidth(),
                            label = { Text("Message") },
                            minLines = 4,
                        )
                        DetailPrimaryAction(
                            title = "Send notification",
                            onClick = {
                                viewModel.send(
                                    NotificationDraft(
                                        subject = subject.trim(),
                                        message = message.trim(),
                                        to = to.trim().ifBlank { "Involved staff" },
                                        cc = cc.trim(),
                                    ),
                                    scope,
                                )
                                subject = ""
                                message = ""
                            },
                            icon = Icons.AutoMirrored.Outlined.Send,
                            enabled = subject.isNotBlank() && message.isNotBlank(),
                        )
                    }
                }
            }

            item { DetailSectionLabel("History · ${history.size}") }
            items(history, key = { it.id }) { record ->
                NotificationHistoryCard(record)
            }
            if (history.isEmpty()) {
                item { EmptyState("No notifications sent yet.") }
            }
        }
    }
}

@Composable
private fun NotificationHistoryCard(record: SentNotificationRecord) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(
            Modifier.padding(ConveneSpacing.lg),
            verticalArrangement = Arrangement.spacedBy(ConveneSpacing.sm),
        ) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top,
            ) {
                Text(
                    record.subject,
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.weight(1f).padding(end = ConveneSpacing.sm),
                )
                Text(
                    formatDayTime(record.sentAt),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Text(record.message, style = MaterialTheme.typography.bodyMedium)
            Text(
                buildString {
                    append("To ${record.to}")
                    if (record.cc.isNotBlank()) append(" · Cc ${record.cc}")
                    append(" · ${record.senderName}")
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
