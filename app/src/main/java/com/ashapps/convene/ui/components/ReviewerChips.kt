package com.ashapps.convene.ui.components

import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.ashapps.convene.data.model.ApprovalDecisionStatus
import com.ashapps.convene.data.model.ApprovalReviewer
import com.ashapps.convene.data.model.ApprovalReviewerKind
import com.ashapps.convene.ui.theme.ConveneSpacing
import java.util.UUID

@Composable
fun ReviewerChipsRow(
    reviewers: List<ApprovalReviewer>,
    hint: String? = null,
    onRemovePending: ((UUID) -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(ConveneSpacing.sm),
    ) {
        if (!hint.isNullOrBlank()) {
            DetailCallout(hint)
        }
        if (reviewers.isEmpty() && hint.isNullOrBlank()) {
            Text(
                "No reviewers yet.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            return
        }
        Row(
            Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(ConveneSpacing.sm),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            reviewers.forEach { reviewer ->
                ReviewerMiniChip(
                    reviewer = reviewer,
                    onRemove = onRemovePending
                        ?.takeIf {
                            reviewer.userId != UUID(0L, 0L) &&
                                reviewer.status == ApprovalDecisionStatus.PENDING &&
                                reviewer.kind.isOptionalLike
                        }
                        ?.let { cb -> { cb(reviewer.userId) } },
                )
            }
        }
    }
}

@Composable
fun ReviewerMiniChip(
    reviewer: ApprovalReviewer,
    onRemove: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val tone = when (reviewer.status) {
        ApprovalDecisionStatus.APPROVED -> StatusTone.Positive
        ApprovalDecisionStatus.REJECTED -> StatusTone.Critical
        ApprovalDecisionStatus.PENDING -> StatusTone.Neutral
    }
    val colors = tone.colors()
    val kindLabel = when (reviewer.kind) {
        ApprovalReviewerKind.PR_ADMIN -> "Design"
        ApprovalReviewerKind.MANDATORY -> "req"
        ApprovalReviewerKind.OPTIONAL -> "opt"
        ApprovalReviewerKind.UNKNOWN -> ""
    }
    val borderWidth = if (reviewer.kind.isMandatoryLike) 2.dp else 1.dp
    Surface(
        modifier = modifier.border(borderWidth, colors.content.copy(alpha = 0.45f), MaterialTheme.shapes.large),
        shape = MaterialTheme.shapes.large,
        color = colors.container,
        contentColor = colors.content,
    ) {
        Row(
            Modifier.padding(horizontal = ConveneSpacing.sm, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Column {
                Text(
                    reviewer.name.ifBlank { reviewer.userId.toString().take(8) },
                    style = MaterialTheme.typography.labelLarge,
                )
                reviewer.email?.takeIf { it.isNotBlank() }?.let { email ->
                    Text(
                        email,
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.content.copy(alpha = 0.78f),
                    )
                }
                Text(
                    buildString {
                        if (kindLabel.isNotBlank()) append(kindLabel)
                        if (kindLabel.isNotBlank()) append(" · ")
                        append(reviewer.status.name.lowercase())
                        reviewer.stage?.let { append(" · s$it") }
                    },
                    style = MaterialTheme.typography.labelSmall,
                )
            }
            if (onRemove != null) {
                IconButton(onClick = onRemove) {
                    Icon(Icons.Default.Close, contentDescription = "Remove reviewer")
                }
            }
        }
    }
}
