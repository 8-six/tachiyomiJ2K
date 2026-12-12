package eu.kanade.tachiyomi.ui.manga

import android.widget.ImageView
import androidx.activity.BackEventCompat
import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.filled.Check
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
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import coil.load
import eu.kanade.tachiyomi.R
import eu.kanade.tachiyomi.data.track.model.TrackMangaMetadata
import kotlin.coroutines.cancellation.CancellationException

// 8SIX -->

private val CELL_WIDTH = 96.dp

/** Every tracker's covers in one list: in tracker order (each sorted), or all of them sorted together. */
private fun EditMangaState.allTrackerCovers(): List<Pair<TrackerSource, TrackMangaMetadata.CoverCandidate>> {
    val perTracker =
        trackers.flatMap { source ->
            val covers = (trackerData[source.serviceId] as? TrackerData.Loaded)?.covers.orEmpty()
            coverSort.sort(covers, coverLanguageOrder).map { source to it }
        }
    if (coverSort == CoverSort.TRACKER) return perTracker
    val order = coverSort.sort(perTracker.map { it.second }, coverLanguageOrder).withIndex().associate { it.value to it.index }
    return perTracker.sortedBy { order[it.second] ?: Int.MAX_VALUE }
}

/**
 * The cover and every tracker's covers in one row, scrolled sideways like a global search row: the current cover
 * first, then the trackers' covers as they come (a spinner ends the row while trackers still answer), then "See all",
 * which opens them in a grid per tracker ([TrackerCoverGallery]). Under each cover: its name, then its language and
 * size, then where it's from, so the sharpest is easy to find.
 */
@Composable
internal fun CoverRow(
    state: EditMangaState,
    actions: EditMangaActions,
    current: @Composable () -> Unit,
) {
    if (state.trackers.isNotEmpty()) LaunchedEffect(state.trackers) { actions.onLoadTrackers() }
    val covers = state.allTrackerCovers()
    val loading =
        state.trackers.any {
            state.trackerData[it.serviceId] !is TrackerData.Loaded &&
                state.trackerData[it.serviceId] !is TrackerData.Failed
        }
    val failed = state.trackers.mapNotNull { source -> (state.trackerData[source.serviceId] as? TrackerData.Failed)?.let { source to it } }
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            item(key = "current") { current() }
            items(covers, key = { (source, cover) -> "${source.serviceId}:${cover.url}" }) { (source, cover) ->
                TrackerCoverCell(state, actions, source, cover, modifier = Modifier.animateItem())
            }
            if (loading) {
                item(key = "loading") {
                    Box(Modifier.width(CELL_WIDTH).aspectRatio(2f / 3f), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.dp)
                    }
                }
            }
            if (covers.size > 3) {
                item(key = "see_all") { SeeAllCell(covers.size, Modifier.animateItem()) { state.coverGalleryOpen = true } }
            }
        }
        failed.forEach { (source, data) ->
            Text(
                "${source.name}: ${data.message}",
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/** The row's last cell: as big as a cover, opening every tracker cover. */
@Composable
private fun SeeAllCell(
    count: Int,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val shape = RoundedCornerShape(12.dp)
    Column(modifier.width(CELL_WIDTH), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Surface(
            onClick = onClick,
            shape = shape,
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            contentColor = MaterialTheme.colorScheme.primary,
            modifier = Modifier.fillMaxWidth().aspectRatio(2f / 3f),
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, modifier = Modifier.size(28.dp))
                Text(stringResource(R.string.see_all), style = MaterialTheme.typography.labelLarge)
            }
        }
        Text(
            pluralStringResource(R.plurals.cover_count, count, count),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
        )
    }
}

@Composable
private fun TrackerCoverCell(
    state: EditMangaState,
    actions: EditMangaActions,
    source: TrackerSource,
    cover: TrackMangaMetadata.CoverCandidate,
    modifier: Modifier = Modifier,
    fillWidth: Boolean = false,
    onPicked: () -> Unit = {},
) {
    CoverCell(
        label = coverTitle(cover),
        detail = listOfNotNull(source.name, cover.note).joinToString(" · "),
        language = cover.language?.uppercase(),
        size = if (cover.width != null && cover.height != null) cover.width to cover.height else null,
        measure = { actions.measureCover(cover.url) },
        measureKey = cover.url,
        selected = state.pickedCoverUrl == cover.url,
        onClick = {
            if (!state.coverBusy) {
                actions.onPickCover(cover.url)
                onPicked()
            }
        },
        load = { it.load(cover.url) },
        modifier = modifier,
        fillWidth = fillWidth,
    )
}

/**
 * The sheet's second page: every tracker's covers in a grid, a section per tracker, sorted like the row. Picking one
 * goes back to the details with it as the cover.
 */
@Composable
internal fun TrackerCoverGallery(
    state: EditMangaState,
    actions: EditMangaActions,
) {
    // Predictive back: the page shrinks and moves toward the swipe's edge as it's dragged, then goes back to the
    // details; a cancelled swipe springs it back
    var backProgress by remember { mutableFloatStateOf(0f) }
    var backFromLeft by remember { mutableStateOf(true) }
    PredictiveBackHandler { events ->
        try {
            events.collect {
                backProgress = it.progress
                backFromLeft = it.swipeEdge == BackEventCompat.EDGE_LEFT
            }
            state.coverGalleryOpen = false
        } catch (e: CancellationException) {
            backProgress = 0f
            throw e
        }
    }
    val progress by animateFloatAsState(backProgress, spring(dampingRatio = 0.9f, stiffness = 1400f), label = "back")
    Column(
        Modifier
            .fillMaxSize()
            .graphicsLayer {
                val scale = 1f - 0.1f * progress
                scaleX = scale
                scaleY = scale
                translationX = (if (backFromLeft) 1f else -1f) * 8.dp.toPx() * progress
                shape = RoundedCornerShape(28.dp * progress)
                clip = progress > 0f
            },
    ) {
        Row(
            Modifier.fillMaxWidth().padding(start = 4.dp, end = 8.dp, top = 4.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = { state.coverGalleryOpen = false }) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back))
            }
            Text(
                stringResource(R.string.tracker_covers),
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.weight(1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            CoverHeaderActions(state, actions, gallery = false)
        }
        LazyVerticalGrid(
            columns = GridCells.Adaptive(CELL_WIDTH),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.weight(1f),
        ) {
            state.trackers.forEach { source ->
                val data = state.trackerData[source.serviceId]
                val covers = (data as? TrackerData.Loaded)?.covers?.let { state.coverSort.sort(it, state.coverLanguageOrder) }.orEmpty()
                if (data is TrackerData.Loaded && covers.isEmpty()) return@forEach
                item(key = "header:${source.serviceId}", span = { GridItemSpan(maxLineSpan) }) {
                    CoverSection(
                        title = source.name,
                        count = covers.size.takeIf { it > 0 },
                        loading =
                            data !is TrackerData.Loaded && data !is TrackerData.Failed,
                    )
                }
                if (data is TrackerData.Failed) {
                    item(key = "error:${source.serviceId}", span = { GridItemSpan(maxLineSpan) }) {
                        Text(data.message, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                    }
                }
                items(covers, key = { "${source.serviceId}:${it.url}" }) { cover ->
                    TrackerCoverCell(
                        state,
                        actions,
                        source,
                        cover,
                        fillWidth = true,
                        onPicked = { state.coverGalleryOpen = false },
                    )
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
    // 8SIX: the gallery and paste buttons, left out on the tracker covers page
    gallery: Boolean = true,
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
    if (!gallery) return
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

/** A row heading like global search's: the name, how many covers, and "See all" when there are more to see. */
@Composable
private fun CoverSection(
    title: String,
    count: Int? = null,
    loading: Boolean = false,
    onSeeAll: (() -> Unit)? = null,
) {
    Row(
        modifier = Modifier.fillMaxWidth().heightIn(min = 32.dp),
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
        if (onSeeAll != null) {
            TextButton(onClick = onSeeAll, contentPadding = PaddingValues(horizontal = 8.dp)) {
                Text(stringResource(R.string.see_all), style = MaterialTheme.typography.labelLarge)
                Icon(
                    Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
            }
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

/** A cover as in the library (card shape and outline) with its name, language and size, and origin under it. */
@Composable
internal fun CoverCell(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    load: (ImageView) -> Unit,
    detail: String? = null,
    language: String? = null,
    size: Pair<Int, Int>? = null,
    measure: (suspend () -> Pair<Int, Int>?)? = null,
    measureKey: String? = null,
    modifier: Modifier = Modifier,
    // In a grid cell rather than the row
    fillWidth: Boolean = false,
    onLongClick: (() -> Unit)? = null,
    overlay: @Composable BoxScope.() -> Unit = {},
) {
    // The size the tracker gave, or read from the image itself; null while that is still being read
    // A size that arrives later (the current cover reports it once loaded) has to win over what was measured
    val measured by produceState<Pair<Int, Int>?>(initialValue = null, size, measureKey) {
        value = null
        if (size == null && measure != null) value = measure() ?: (0 to 0)
    }
    val knownSize = size ?: measured
    val shape = RoundedCornerShape(12.dp)
    val outline =
        if (selected) {
            BorderStroke(2.dp, MaterialTheme.colorScheme.primary)
        } else {
            BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        }
    val sizeText =
        if (measure != null || size != null) {
            when (val s = knownSize) {
                null -> "…"
                0 to 0 -> stringResource(R.string.cover_size_unknown)
                else -> "${s.first}×${s.second}"
            }
        } else {
            null
        }
    Column(
        modifier =
            modifier
                .then(if (fillWidth) Modifier.fillMaxWidth() else Modifier.width(CELL_WIDTH))
                .combinedClickable(onClick = onClick, onLongClick = onLongClick),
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
            overlay()
        }
        Text(label, style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
        val info = listOfNotNull(language, sizeText).joinToString(" · ")
        if (info.isNotEmpty()) {
            Text(
                info,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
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
