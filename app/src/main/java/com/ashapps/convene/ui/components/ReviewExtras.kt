package com.ashapps.convene.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.ashapps.convene.ui.theme.ConveneSpacing

@Composable
fun ReviewCommentComposer(
    onPost: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = "Add a comment",
) {
    var body by remember { mutableStateOf("") }
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(ConveneSpacing.sm)) {
        OutlinedTextField(
            value = body,
            onValueChange = { body = it },
            modifier = Modifier.fillMaxWidth(),
            label = { Text(placeholder) },
            minLines = 2,
        )
        Button(
            onClick = {
                onPost(body.trim())
                body = ""
            },
            enabled = body.isNotBlank(),
            modifier = Modifier.fillMaxWidth(),
        ) { Text("Post comment") }
    }
}

@Composable
fun ReviewCommentCard(
    author: String,
    body: String,
    authorEmail: String? = null,
    versionLabel: String? = null,
    onEdit: (() -> Unit)? = null,
    onRemove: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(Modifier.padding(ConveneSpacing.md), verticalArrangement = Arrangement.spacedBy(ConveneSpacing.xs)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                InitialsAvatar(author)
                Spacer(Modifier.width(ConveneSpacing.sm))
                Column(Modifier.weight(1f)) {
                    Text(author, style = MaterialTheme.typography.titleSmall)
                    authorEmail?.takeIf { it.isNotBlank() }?.let { email ->
                        Text(
                            email,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                versionLabel?.let {
                    Text(
                        it,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
            Text(body, style = MaterialTheme.typography.bodyMedium)
            if (onEdit != null || onRemove != null) {
                Row(horizontalArrangement = Arrangement.spacedBy(ConveneSpacing.sm)) {
                    onEdit?.let { TextButton(it) { Text("Edit") } }
                    onRemove?.let {
                        TextButton(it) {
                            Text("Remove", color = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }
        }
    }
}

data class WorkflowTimelineEvent(
    val title: String,
    val detail: String? = null,
    val timestamp: String? = null,
    val actor: String? = null,
)

fun actorCaption(name: String?, email: String?): String? {
    val n = name?.trim()?.takeIf { it.isNotEmpty() }
    val e = email?.trim()?.takeIf { it.isNotEmpty() }
    return when {
        n != null && e != null -> "$n · $e"
        n != null -> n
        e != null -> e
        else -> null
    }
}

@Composable
fun WorkflowTimeline(
    events: List<WorkflowTimelineEvent>,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(0.dp)) {
        events.asReversed().forEachIndexed { index, event ->
            Row(Modifier.fillMaxWidth()) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(
                        Modifier
                            .size(12.dp)
                            .clip(CircleShape)
                            .background(
                                if (index == 0) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.secondaryContainer,
                            ),
                    )
                    if (index != events.lastIndex) {
                        Box(
                            Modifier
                                .width(2.dp)
                                .height(36.dp)
                                .background(MaterialTheme.colorScheme.outlineVariant),
                        )
                    }
                }
                Spacer(Modifier.width(ConveneSpacing.md))
                Column(Modifier.padding(bottom = ConveneSpacing.md)) {
                    Text(event.title, style = MaterialTheme.typography.titleSmall)
                    event.detail?.takeIf { it.isNotBlank() }?.let {
                        Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    event.actor?.takeIf { it.isNotBlank() }?.let {
                        Text(it, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    event.timestamp?.takeIf { it.isNotBlank() }?.let {
                        Text(it, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

@Composable
fun InitialsAvatar(name: String, modifier: Modifier = Modifier) {
    val initials = name.split(" ").mapNotNull { it.firstOrNull()?.uppercaseChar() }.take(2).joinToString("")
    Box(
        modifier = modifier
            .size(40.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.primaryContainer),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = initials.ifBlank { "?" },
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onPrimaryContainer,
            fontWeight = FontWeight.SemiBold,
        )
    }
}
