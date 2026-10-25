@file:OptIn(ExperimentalMaterial3Api::class)

package com.ashapps.convene.ui.posters

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Image
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import com.ashapps.convene.ui.components.ConveneModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ashapps.convene.data.model.Poster
import com.ashapps.convene.data.model.PosterAttachmentKind
import com.ashapps.convene.data.model.PosterStatus
import com.ashapps.convene.data.model.PosterType
import com.ashapps.convene.data.model.audienceLabel
import com.ashapps.convene.data.model.posterAudienceOptions
import com.ashapps.convene.data.model.primaryArtwork
import com.ashapps.convene.ui.components.ConveneCreateFab
import com.ashapps.convene.ui.components.ConveneDetailScaffold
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

/** Artwork overlays stay black/white so titles never follow inverted theme tokens. */
private val ArtworkScrim = Color.Black
private val OnArtwork = Color.White
private val OverdueOnArtwork = Color(0xFFFFB4AB)

private val statusGroupOrder = listOf(
    PosterStatus.IN_REVIEW,
    PosterStatus.REJECTED,
    PosterStatus.DRAFT,
    PosterStatus.APPROVED,
    PosterStatus.CANCELLED,
)

@Composable
fun PosterListScreen(
    onPoster: (UUID) -> Unit,
    viewModel: PostersViewModel = hiltViewModel(),
    title: String = "Design",
    subtitle: String = "Artwork",
    onBack: (() -> Unit)? = null,
    onStaff: (() -> Unit)? = null,
    onAccount: (() -> Unit)? = null,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var showForm by remember { mutableStateOf(false) }
    var statusFilter by remember { mutableStateOf<PosterStatus?>(null) }
    var typeFilter by remember { mutableStateOf<PosterType?>(null) }
    var audienceFilter by remember { mutableStateOf<String?>(null) }
    var query by remember { mutableStateOf("") }

    val visible = remember(state.posters, statusFilter, typeFilter, audienceFilter, query) {
        state.posters.filter {
            (statusFilter == null || it.status == statusFilter) &&
                (typeFilter == null || it.posterType == typeFilter) &&
                (audienceFilter == null || it.audienceType == audienceFilter) &&
                (query.isBlank() || matchesPosterQuery(it, query))
        }
    }
    val groups = remember(visible) {
        statusGroupOrder.mapNotNull { status ->
            val items = visible.filter { it.status == status }
            if (items.isEmpty()) null else status to items
        }
    }
    val inReview = state.posters.count { it.status == PosterStatus.IN_REVIEW }
    val overdue = state.posters.count { it.isOverdue }

    val fab: @Composable () -> Unit = {
        ConveneCreateFab(
            onClick = { showForm = true },
            contentDescription = "New poster",
            icon = Icons.Default.Add,
            enabled = state.canWrite,
        )
    }
    val body: @Composable (PaddingValues) -> Unit = { padding ->
        LazyColumn(
            Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(ConveneSpacing.lg),
            verticalArrangement = Arrangement.spacedBy(ConveneSpacing.sm),
        ) {
            item {
                DetailHeroCard {
                    DetailHeroHeader(
                        title = "Design",
                        overline = "Desk",
                        status = "${state.posters.size} total",
                        statusTone = StatusTone.Info,
                    )
                    DetailMetricRow {
                        DetailMetricTile("Total", state.posters.size.toString(), StatusTone.Info)
                        DetailMetricTile("In review", inReview.toString(), StatusTone.Attention)
                        DetailMetricTile("Overdue", overdue.toString(), StatusTone.Critical)
                    }
                    state.errorMessage?.let { message ->
                        Text(message, color = MaterialTheme.colorScheme.error)
                    }
                }
            }
            item {
                SearchField(query, {
                    query = it
                }, "Search title, venue, or event")
            }
            item {
                EnumFilterChips(
                    options = PosterStatus.entries,
                    selected = statusFilter,
                    onSelect = { statusFilter = it },
                    label = { it.name.replace('_', ' ') },
                    includeAll = true,
                )
            }
            item {
                EnumFilterChips(
                    options = PosterType.entries,
                    selected = typeFilter,
                    onSelect = { typeFilter = it },
                    label = { it.name.replace('_', ' ') },
                    includeAll = true,
                    allLabel = "Any type",
                )
            }
            if (typeFilter == PosterType.ID_CARD) {
                item {
                    EnumFilterChips(
                        options = posterAudienceOptions(),
                        selected = audienceFilter,
                        onSelect = { audienceFilter = it },
                        label = { it.audienceLabel() },
                        includeAll = true,
                        allLabel = "Any audience",
                    )
                }
            }
            groups.forEach { (status, items) ->
                stickyHeader(key = "header-$status") {
                    ExpressiveGroupHeader(
                        title = status.name.replace('_', ' '),
                        count = items.size,
                        tone = status.tone(),
                    )
                }
                itemsIndexed(items, key = { _, p -> p.id }) { index, poster ->
                    PosterCard(
                        poster = poster,
                        showNeedsReview = state.canReview && poster.status == PosterStatus.IN_REVIEW,
                        shape = expressiveGroupShape(index, items.size),
                        modifier = Modifier.clickable { onPoster(poster.id) },
                    )
                }
            }
            if (visible.isEmpty() && !state.loading) {
                item { EmptyState("No poster requests yet.") }
            }
        }
    }

    if (onBack != null) {
        ConveneDetailScaffold(
            title = title,
            onBack = onBack,
            subtitle = subtitle,
            onRefresh = { viewModel.load() },
            refreshing = state.loading,
            floatingActionButton = fab,
            content = body,
        )
    } else {
        ConveneRootScaffold(
            title = title,
            subtitle = subtitle,
            onRefresh = { viewModel.load() },
            refreshing = state.loading,
            actions = { DeskChromeActions(onStaff = onStaff, onAccount = onAccount) },
            floatingActionButton = fab,
            content = body,
        )
    }
    if (showForm) {
        ConveneModalBottomSheet(onDismissRequest = { showForm = false }) {
            PosterFormSheet(
                venues = state.venues,
                events = state.events,
                canPickVenue = true,
                onSave = {
                    viewModel.create(it)
                    showForm = false
                },
            )
        }
    }
}

@Composable
fun PosterCard(
    poster: Poster,
    modifier: Modifier = Modifier,
    showNeedsReview: Boolean = false,
    shape: androidx.compose.ui.graphics.Shape = MaterialTheme.shapes.extraLarge,
) {
    Card(
        modifier.fillMaxWidth(),
        shape = shape,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
    ) {
        Column {
            Box(
                Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                    .background(MaterialTheme.colorScheme.surfaceContainerHighest),
            ) {
                ArtworkThumb(poster = poster, modifier = Modifier.fillMaxSize())
                TonalStatusChip(
                    poster.status.name.replace('_', ' '),
                    poster.status.tone(),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(ConveneSpacing.sm),
                )
                val onArtwork = hasArtworkImage(poster)
                Column(
                    Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth()
                        .background(
                            if (onArtwork) {
                                Brush.verticalGradient(
                                    listOf(Color.Transparent, ArtworkScrim.copy(alpha = 0.82f)),
                                )
                            } else {
                                Brush.verticalGradient(
                                    listOf(Color.Transparent, MaterialTheme.colorScheme.surfaceContainerHighest),
                                )
                            },
                        )
                        .padding(ConveneSpacing.lg),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    val titleColor = if (onArtwork) OnArtwork else MaterialTheme.colorScheme.onSurface
                    val metaColor = if (onArtwork) {
                        OnArtwork.copy(alpha = 0.88f)
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    }
                    Text(
                        poster.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = titleColor,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        buildString {
                            append(
                                listOfNotNull(poster.venueName.ifBlank { null }, poster.eventName)
                                    .joinToString(" · ")
                                    .ifBlank { "No venue linked" },
                            )
                            append(" · ")
                            append(poster.posterType.name.replace('_', ' '))
                            poster.audienceType?.let { append(" · ${it.replace('_', ' ')}") }
                            append(" · v${poster.version}")
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = metaColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(ConveneSpacing.sm),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (showNeedsReview) {
                            TonalStatusChip("Needs review", StatusTone.Attention)
                        }
                        poster.dueAt?.let {
                            Text(
                                if (poster.isOverdue) "Overdue" else "Due ${formatDay(it)}",
                                color = when {
                                    poster.isOverdue && onArtwork -> OverdueOnArtwork
                                    poster.isOverdue -> MaterialTheme.colorScheme.error
                                    else -> metaColor
                                },
                                style = MaterialTheme.typography.labelMedium,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ArtworkThumb(
    poster: Poster,
    modifier: Modifier = Modifier,
) {
    val art = poster.primaryArtwork()
    when {
        art?.kind == PosterAttachmentKind.IMAGE && !art.downloadUrl.isNullOrBlank() -> {
            PresignedAsyncImage(
                url = art.downloadUrl,
                contentDescription = poster.title,
                modifier = modifier,
                contentScale = ContentScale.Crop,
            )
        }
        art != null -> {
            Box(modifier, contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        Icons.Default.Description,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        art.name,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
        else -> {
            Box(modifier, contentAlignment = Alignment.Center) {
                Icon(
                    Icons.Default.Image,
                    contentDescription = "No artwork",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

fun PosterStatus.tone(): StatusTone = when (this) {
    PosterStatus.APPROVED -> StatusTone.Positive
    PosterStatus.IN_REVIEW -> StatusTone.Attention
    PosterStatus.REJECTED, PosterStatus.CANCELLED -> StatusTone.Critical
    PosterStatus.DRAFT -> StatusTone.Neutral
}

private fun hasArtworkImage(poster: Poster): Boolean {
    val art = poster.primaryArtwork()
    return art?.kind == PosterAttachmentKind.IMAGE && !art.downloadUrl.isNullOrBlank()
}

private fun matchesPosterQuery(poster: Poster, query: String): Boolean {
    val q = query.trim()
    if (q.isEmpty()) return true
    return poster.title.contains(q, ignoreCase = true) ||
        poster.venueName.contains(q, ignoreCase = true) ||
        poster.eventName.orEmpty().contains(q, ignoreCase = true) ||
        poster.assignedDesigner.orEmpty().contains(q, ignoreCase = true)
}
