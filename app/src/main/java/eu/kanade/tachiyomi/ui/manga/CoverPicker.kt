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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.load
import coil.request.Parameters
import eu.kanade.tachiyomi.R
import eu.kanade.tachiyomi.data.image.coil.MangaCoverFetcher
import eu.kanade.tachiyomi.data.image.coil.loadManga
import eu.kanade.tachiyomi.data.track.model.TrackMangaMetadata

// 8SIX -->

private val CELL_WIDTH = 112.dp

/**
 * Every cover that can be used, laid out like global search: the manga's own covers, then one row per tracker that
 * can be opened into a grid. Each tracker's covers are sorted as [EditMangaState.coverSort] says, and every cover
 * shows its size so the sharpest is easy to find. Picking a tracker's cover downloads it.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun CoverPickerDialog(
    state: EditMangaState,
    actions: EditMangaActions,
) {
    LaunchedEffect(Unit) { actions.onLoadTrackers() }
    val expanded = remember { mutableStateMapOf<Int, Boolean>() }
    Dialog(
        onDismissRequest = { state.coverPickerOpen = false },
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            modifier = Modifier.fillMaxWidth(0.94f).fillMaxHeight(0.86f),
        ) {
            // 8SIX: laid out like the "Compare and choose" dialog: a card per group on the dialog's surface
            Column(modifier = Modifier.padding(vertical = 20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.padding(horizontal = 24.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(stringResource(R.string.choose_cover), style = MaterialTheme.typography.titleLarge)
                    Spacer(Modifier.weight(1f))
                    if (state.coverBusy) CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                }
                FlowRow(
                    modifier = Modifier.padding(horizontal = 24.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FilledTonalButton(onClick = {
                        state.coverPickerOpen = false
                        actions.onCoverClick()
                    }) { Text(stringResource(R.string.cover_from_gallery)) }
                    if (actions.canPasteCover()) {
                        FilledTonalButton(onClick = {
                            state.coverPickerOpen = false
                            actions.onPasteCover()
                        }) { Text(stringResource(android.R.string.paste)) }
                    }
                }
                Row(
                    modifier = Modifier.padding(horizontal = 24.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    listOf(
                        CoverSort.VOLUME to R.string.cover_sort_volume,
                        CoverSort.LANGUAGE to R.string.cover_sort_language,
                        CoverSort.TRACKER to R.string.cover_sort_tracker,
                    ).forEach { (sort, label) ->
                        FilterChip(
                            selected = state.coverSort == sort,
                            onClick = { state.coverSort = sort },
                            label = { Text(stringResource(label)) },
                        )
                    }
                }
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    item(key = "own") {
                        PickerCard {
                            CoverSection(title = stringResource(R.string.cover_this_manga))
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 16.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                item {
                                    CoverCell(
                                        label = stringResource(R.string.cover_current),
                                        selected = state.cover is CoverChange.None && state.pickedCoverUrl == null,
                                        onClick = { state.coverPickerOpen = false },
                                        load = { it.loadManga(state.manga) },
                                    )
                                }
                                if (!state.isLocal) {
                                    item {
                                        val url = state.manga.thumbnail_url
                                        CoverCell(
                                            label = stringResource(R.string.cover_source),
                                            selected = state.cover is CoverChange.Reset,
                                            onClick = {
                                                state.cover = CoverChange.Reset
                                                state.pickedCoverUrl = null
                                                state.coverPickerOpen = false
                                            },
                                            load = {
                                                it.load(state.manga) {
                                                    parameters(Parameters.Builder().set(MangaCoverFetcher.useCustomCover, false).build())
                                                }
                                            },
                                            measure = url?.takeIf { it.startsWith("http") }?.let { { actions.measureCover(it) } },
                                            measureKey = url,
                                        )
                                    }
                                }
                            }
                        }
                    }
                    state.trackers.forEach { source ->
                        item(key = "tracker${source.serviceId}") {
                            PickerCard {
                                when (val data = state.trackerData[source.serviceId]) {
                                    is TrackerData.Loaded -> {
                                        val open = expanded[source.serviceId] == true
                                        CoverSection(
                                            title = source.name,
                                            count = data.covers.size,
                                            expanded = open,
                                            onToggle = { expanded[source.serviceId] = !open }.takeIf { data.covers.size > 2 },
                                        )
                                        val covers = state.coverSort.sort(data.covers, state.coverLanguageOrder)
                                        val cell: @Composable (TrackMangaMetadata.CoverCandidate) -> Unit = { cover ->
                                            CoverCell(
                                                label = coverTitle(cover),
                                                detail = cover.note,
                                                badge = cover.language?.uppercase(),
                                                size =
                                                    if (cover.width != null &&
                                                        cover.height != null
                                                    ) {
                                                        cover.width to cover.height
                                                    } else {
                                                        null
                                                    },
                                                measure = { actions.measureCover(cover.url) },
                                                measureKey = cover.url,
                                                selected = state.pickedCoverUrl == cover.url,
                                                onClick = { actions.onPickCover(cover.url) },
                                                load = { it.load(cover.url) },
                                            )
                                        }
                                        if (open) {
                                            FlowRow(
                                                modifier = Modifier.padding(horizontal = 16.dp),
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                verticalArrangement = Arrangement.spacedBy(12.dp),
                                            ) { covers.forEach { cell(it) } }
                                        } else {
                                            LazyRow(
                                                contentPadding = PaddingValues(horizontal = 16.dp),
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            ) { items(covers, key = { it.url }) { cell(it) } }
                                        }
                                    }
                                    is TrackerData.Failed -> {
                                        CoverSection(title = source.name)
                                        Text(
                                            data.message,
                                            color = MaterialTheme.colorScheme.error,
                                            style = MaterialTheme.typography.bodySmall,
                                            modifier = Modifier.padding(horizontal = 16.dp),
                                        )
                                    }
                                    else -> {
                                        CoverSection(title = source.name, loading = true)
                                    }
                                }
                            }
                        }
                    }
                }
                Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
                    Spacer(Modifier.weight(1f))
                    TextButton(onClick = { state.coverPickerOpen = false }) {
                        Text(stringResource(android.R.string.cancel))
                    }
                }
            }
        }
    }
}

/** One group of covers on its own card, like a field of the "Compare and choose" dialog. */
@Composable
private fun PickerCard(content: @Composable () -> Unit) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(bottom = 12.dp)) { content() }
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
                .then(if (onToggle != null) Modifier.clickable(onClick = onToggle) else Modifier)
                .padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
            if (count != null) {
                Text(
                    pluralStringResource(R.plurals.cover_count, count, count),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        if (loading) CircularProgressIndicator(modifier = Modifier.size(18.dp).padding(end = 8.dp), strokeWidth = 2.dp)
        if (onToggle != null) {
            Icon(
                if (expanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                contentDescription = stringResource(if (expanded) R.string.less else R.string.more),
                modifier = Modifier.padding(8.dp),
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
