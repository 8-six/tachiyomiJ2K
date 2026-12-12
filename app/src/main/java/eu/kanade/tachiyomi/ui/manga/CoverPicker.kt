package eu.kanade.tachiyomi.ui.manga

import android.widget.ImageView
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.outlined.AddPhotoAlternate
import androidx.compose.material.icons.outlined.ContentPaste
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import coil.load
import eu.kanade.tachiyomi.R
import eu.kanade.tachiyomi.data.track.model.TrackMangaMetadata

// 8SIX -->

private val CELL_WIDTH = 96.dp

/**
 * The covers of the manga's trackers, inline in the edit sheet like global search: a row per tracker that can be
 * opened into a grid. Each tracker's covers are sorted as [EditMangaState.coverSort] says, and every cover shows its
 * size so the sharpest is easy to find. Picking one downloads it and makes it the cover.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun TrackerCoverRows(
    state: EditMangaState,
    actions: EditMangaActions,
) {
    if (state.trackers.isEmpty()) return
    LaunchedEffect(state.trackers) { actions.onLoadTrackers() }
    val expanded = remember { mutableStateMapOf<Int, Boolean>() }
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        state.trackers.forEach { source ->
            key(source.serviceId) {
                when (val data = state.trackerData[source.serviceId]) {
                    is TrackerData.Loaded ->
                        if (data.covers.isNotEmpty()) {
                            val open = expanded[source.serviceId] == true
                            // Two rows of covers fit before a row is worth opening into a grid
                            CoverSection(
                                title = source.name,
                                count = data.covers.size,
                                expanded = open,
                                onToggle = { expanded[source.serviceId] = !open }.takeIf { data.covers.size > 3 },
                            )
                            val covers = state.coverSort.sort(data.covers, state.coverLanguageOrder)
                            val cell: @Composable (TrackMangaMetadata.CoverCandidate) -> Unit = { cover ->
                                CoverCell(
                                    label = coverTitle(cover),
                                    detail = cover.note,
                                    badge = cover.language?.uppercase(),
                                    size = if (cover.width != null && cover.height != null) cover.width to cover.height else null,
                                    measure = { actions.measureCover(cover.url) },
                                    measureKey = cover.url,
                                    selected = state.pickedCoverUrl == cover.url,
                                    onClick = { if (!state.coverBusy) actions.onPickCover(cover.url) },
                                    load = { it.load(cover.url) },
                                )
                            }
                            if (open) {
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) { covers.forEach { key(it.url) { cell(it) } } }
                            } else {
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    items(covers, key = { it.url }) { cell(it) }
                                }
                            }
                        }
                    is TrackerData.Failed -> {
                        CoverSection(title = source.name)
                        Text(
                            data.message,
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                    else -> CoverSection(title = source.name, loading = true)
                }
            }
        }
    }
}

/**
 * The cover card's header actions, like the chapter list's: the order of the tracker covers as a text button with a
 * menu, then the gallery and paste.
 */
@Composable
internal fun CoverHeaderActions(
    state: EditMangaState,
    actions: EditMangaActions,
) {
    val sorts =
        listOf(
            CoverSort.VOLUME to R.string.cover_sort_volume,
            CoverSort.LANGUAGE to R.string.cover_sort_language,
            CoverSort.TRACKER to R.string.cover_sort_tracker,
        )
    if (state.coverBusy) {
        CircularProgressIndicator(modifier = Modifier.padding(horizontal = 8.dp).size(18.dp), strokeWidth = 2.dp)
    }
    if (state.trackers.isNotEmpty()) {
        var menuOpen by remember { mutableStateOf(false) }
        Box {
            TextButton(onClick = { menuOpen = true }, contentPadding = PaddingValues(horizontal = 8.dp)) {
                Text(
                    stringResource(sorts.first { it.first == state.coverSort }.second),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(Modifier.width(4.dp))
                Icon(
                    Icons.AutoMirrored.Filled.Sort,
                    contentDescription = stringResource(R.string.sort_by),
                    tint = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(20.dp),
                )
            }
            DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                sorts.forEach { (sort, label) ->
                    DropdownMenuItem(
                        text = { Text(stringResource(label)) },
                        trailingIcon = { if (state.coverSort == sort) Icon(Icons.Default.Check, contentDescription = null) },
                        onClick = {
                            menuOpen = false
                            state.coverSort = sort
                        },
                    )
                }
            }
        }
    }
    HeaderIconButton(Icons.Outlined.AddPhotoAlternate, stringResource(R.string.cover_from_gallery), actions.onCoverClick)
    if (actions.canPasteCover()) {
        HeaderIconButton(Icons.Outlined.ContentPaste, stringResource(android.R.string.paste), actions.onPasteCover)
    }
}

/** A compact icon button for card headers, so the heading row stays short. */
@Composable
internal fun HeaderIconButton(
    icon: ImageVector,
    description: String,
    onClick: () -> Unit,
    enabled: Boolean = true,
) {
    IconButton(onClick = onClick, enabled = enabled, modifier = Modifier.size(36.dp)) {
        Icon(icon, contentDescription = description, modifier = Modifier.size(20.dp))
    }
}

/** A row heading like global search's: the name, how many covers, and an arrow opening them all in a grid. */
@Composable
private fun CoverSection(
    title: String,
    count: Int? = null,
    expanded: Boolean = false,
    loading: Boolean = false,
    onToggle: (() -> Unit)? = null,
) {
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .heightIn(min = 32.dp)
                .clip(RoundedCornerShape(8.dp))
                .then(if (onToggle != null) Modifier.clickable(onClick = onToggle) else Modifier),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            title,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurface,
        )
        if (count != null) {
            Text(
                " · " + pluralStringResource(R.plurals.cover_count, count, count),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(Modifier.weight(1f))
        if (loading) CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
        if (onToggle != null) {
            Icon(
                if (expanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                contentDescription = stringResource(if (expanded) R.string.less else R.string.more),
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

/** "Volume 1", "Season 2" or plain "Cover" for covers the tracker doesn't describe. */
@Composable
private fun coverTitle(cover: TrackMangaMetadata.CoverCandidate): String {
    val index = cover.index
    return when (cover.type) {
        "volume" -> if (index != null) stringResource(R.string.cover_volume, index) else stringResource(R.string.cover_generic)
        "season" -> if (index != null) stringResource(R.string.cover_season, index) else stringResource(R.string.cover_generic)
        null, "other" -> stringResource(R.string.cover_generic) + (index?.let { " $it" } ?: "")
        else -> cover.type.replaceFirstChar { it.uppercase() } + (index?.let { " $it" } ?: "")
    }
}

@Composable
private fun CoverCell(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    load: (ImageView) -> Unit,
    detail: String? = null,
    badge: String? = null,
    size: Pair<Int, Int>? = null,
    measure: (suspend () -> Pair<Int, Int>?)? = null,
    measureKey: String? = null,
) {
    // The size the tracker gave, or read from the image itself; null while that is still being read
    val knownSize by produceState<Pair<Int, Int>?>(initialValue = size, size, measureKey) {
        if (size == null && measure != null) value = measure() ?: (0 to 0)
    }
    // Same card shape and outline as the covers of the library
    val shape = RoundedCornerShape(12.dp)
    val outline =
        if (selected) {
            BorderStroke(2.dp, MaterialTheme.colorScheme.primary)
        } else {
            BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        }
    Column(
        modifier = Modifier.width(CELL_WIDTH).clickable(onClick = onClick),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Box(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .aspectRatio(2f / 3f)
                    .clip(shape)
                    .border(outline, shape),
        ) {
            AndroidView(
                factory = { context -> ImageView(context).apply { scaleType = ImageView.ScaleType.CENTER_CROP } },
                update = { load(it) },
                modifier = Modifier.fillMaxSize(),
            )
            if (badge != null) {
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.align(Alignment.TopStart).padding(6.dp),
                ) {
                    Text(
                        badge,
                        style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                    )
                }
            }
            // The size on the cover itself, like a quality badge
            if (measure != null || size != null) {
                val text =
                    when (val s = knownSize) {
                        null -> "…"
                        0 to 0 -> stringResource(R.string.cover_size_unknown)
                        else -> "${s.first}×${s.second}"
                    }
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.9f),
                    contentColor = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.align(Alignment.BottomEnd).padding(6.dp),
                ) {
                    Text(text, style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
                }
            }
        }
        Text(label, style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
        if (detail != null) {
            Text(
                detail,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
// 8SIX <--
