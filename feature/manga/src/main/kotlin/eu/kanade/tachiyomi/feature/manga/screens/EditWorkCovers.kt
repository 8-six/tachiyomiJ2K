package eu.kanade.tachiyomi.feature.manga.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTokens
import eu.kanade.tachiyomi.core.ui.components.TachiDropdownMenu
import eu.kanade.tachiyomi.core.ui.components.TachiLoadingIndicator
import eu.kanade.tachiyomi.core.ui.components.TachiMenuItem
import eu.kanade.tachiyomi.core.ui.components.TachiTextButton
import eu.kanade.tachiyomi.core.ui.cover.CoverImage
import eu.kanade.tachiyomi.feature.manga.R
import eu.kanade.tachiyomi.feature.manga.state.CoverProblem
import eu.kanade.tachiyomi.feature.manga.state.CoverSort
import eu.kanade.tachiyomi.feature.manga.state.EntryCoverChoice
import eu.kanade.tachiyomi.feature.manga.state.EntryEditEvent
import eu.kanade.tachiyomi.feature.manga.state.EntryLookup
import eu.kanade.tachiyomi.feature.manga.state.WorkEditState
import eu.kanade.tachiyomi.feature.manga.state.sortedBy

private val ThumbnailWidth = 64.dp
private const val COVER_RATIO = 2f / 3f

const val COVER_ROW_TAG = "cover_row"

internal val CoverSort.label: Int
    get() =
        when (this) {
            CoverSort.VOLUME -> R.string.entry_edit_cover_sort_volume
            CoverSort.LANGUAGE -> R.string.entry_edit_cover_sort_language
            CoverSort.SOURCE -> R.string.entry_edit_cover_sort_source
        }

/** The trackers' covers as a strip of small pictures; the grid of all of them says more about each. */
@Composable
internal fun OfferedCovers(
    state: WorkEditState,
    picker: CoverPickerState,
    onEvent: (EntryEditEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val lookup = state.lookup
    val sort = picker.sort
    val covers = remember(lookup, sort) { lookup?.covers.orEmpty().sortedBy(sort, lookup?.coverLanguages.orEmpty()) }

    LazyRow(
        modifier = modifier.testTag(COVER_ROW_TAG),
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        items(covers, key = { cover -> cover.url }) { cover ->
            CoverThumbnail(
                cover = cover,
                isSelected = state.pickedCoverUrl == cover.url,
                isLoading = state.loadingCoverUrl == cover.url,
                onClick = { onEvent(EntryEditEvent.CoverChosen(cover.url)) },
                modifier = Modifier.animateItem(),
            )
        }

        item(key = "see_all") { SeeAllCell(count = covers.size, onClick = { picker.isGalleryOpen = true }) }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun CoverThumbnail(
    cover: EntryCoverChoice,
    isSelected: Boolean,
    isLoading: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = MaterialTheme.shapes.small

    Column(
        modifier =
            modifier
                .width(ThumbnailWidth)
                .clip(shape)
                .selectable(selected = isSelected, role = Role.RadioButton, onClick = onClick),
        verticalArrangement = Arrangement.spacedBy(2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(contentAlignment = Alignment.Center) {
            CoverImage(
                model = cover.url,
                contentDescription = null,
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .aspectRatio(COVER_RATIO)
                        .clip(shape)
                        .border(coverOutline(isSelected), shape),
            )

            if (isLoading) TachiLoadingIndicator(modifier = Modifier.size(32.dp))
        }

        Text(
            text = shortCoverLabel(cover),
            style = MaterialTheme.typography.labelSmall,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

// The search for covers holds nothing back: what failed is named, and the rest of the editor works.
@Composable
internal fun LookupProblem(
    lookup: EntryLookup?,
    onRetry: () -> Unit,
) {
    val hasProblem = lookup != null && (lookup.isFailed || lookup.failures.isNotEmpty())

    if (lookup == null || !hasProblem) return

    Row(
        modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text =
                if (lookup.failures.isEmpty()) {
                    stringResource(R.string.entry_edit_lookup_failed)
                } else {
                    stringResource(R.string.entry_edit_lookup_unreached, lookup.failures.joinToString(", "))
                },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        TachiTextButton(onClick = onRetry) { Text(stringResource(R.string.entry_edit_retry)) }
    }
}

@Composable
internal fun SortButton(
    sort: CoverSort,
    onSort: (CoverSort) -> Unit,
) {
    var isOpen by remember { mutableStateOf(false) }
    val description = stringResource(R.string.entry_edit_cover_sort)

    Box {
        Row(
            modifier =
                Modifier
                    .clip(MaterialTheme.shapes.small)
                    .clickable(onClickLabel = description, role = Role.Button) { isOpen = true }
                    .heightIn(min = TachiTokens.TouchTarget)
                    .padding(horizontal = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(stringResource(sort.label), style = MaterialTheme.typography.labelMedium)
            Icon(
                painter = painterResource(R.drawable.ic_sort_24dp),
                contentDescription = null,
                modifier = Modifier.size(18.dp),
            )
        }

        TachiDropdownMenu(expanded = isOpen, onDismissRequest = { isOpen = false }) {
            CoverSort.entries.forEach { option ->
                TachiMenuItem(
                    text = { Text(stringResource(option.label)) },
                    trailingIcon =
                        if (option == sort) {
                            { Icon(Icons.Filled.Check, contentDescription = null) }
                        } else {
                            null
                        },
                    onClick = {
                        isOpen = false
                        onSort(option)
                    },
                )
            }
        }
    }
}

/** One of the trackers' covers in the gallery; [onPick] runs after it was chosen. */
@Composable
internal fun OfferedCoverCell(
    state: WorkEditState,
    cover: EntryCoverChoice,
    onEvent: (EntryEditEvent) -> Unit,
    modifier: Modifier = Modifier,
    onPick: () -> Unit = {},
) {
    // As J2K, a size the service leaves out is read from the picture once it shows.
    val report by rememberUpdatedState(onEvent)

    SideEffect(cover.url) {
        if (cover.width == null) report(EntryEditEvent.CoverSizeNeeded(cover.url))
    }

    CoverCell(
        model = cover.url,
        label = coverLabel(cover),
        info = coverInfo(cover),
        detail = listOfNotNull(cover.service.ifEmpty { null }, cover.note).joinToString(" · "),
        isSelected = state.pickedCoverUrl == cover.url,
        isLoading = state.loadingCoverUrl == cover.url,
        onClick = {
            onEvent(EntryEditEvent.CoverChosen(cover.url))
            onPick()
        },
        modifier = modifier,
    )
}

// The strip's last cell, as big as the others.
@Composable
private fun SeeAllCell(
    count: Int,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.small,
        color = MaterialTheme.colorScheme.secondaryContainer,
        modifier = Modifier.width(ThumbnailWidth).aspectRatio(COVER_RATIO),
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            Text(text = count.toString(), style = MaterialTheme.typography.titleMedium)
            Text(
                text = stringResource(R.string.entry_edit_cover_see_all),
                style = MaterialTheme.typography.labelSmall,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
@ReadOnlyComposable
private fun coverOutline(isSelected: Boolean): BorderStroke =
    if (isSelected) {
        BorderStroke(width = 2.dp, color = MaterialTheme.colorScheme.primary)
    } else {
        BorderStroke(width = 1.dp, color = MaterialTheme.colorScheme.outlineVariant)
    }

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Suppress("LongParameterList") // A cell is its picture and three captions.
@Composable
private fun CoverCell(
    model: Any?,
    label: String,
    info: String,
    detail: String,
    isSelected: Boolean,
    isLoading: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = MaterialTheme.shapes.medium

    Column(
        modifier =
            modifier
                .selectable(selected = isSelected, role = Role.RadioButton, onClick = onClick),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Box(contentAlignment = Alignment.Center) {
            CoverImage(
                model = model,
                contentDescription = null,
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .aspectRatio(COVER_RATIO)
                        .clip(shape)
                        .border(coverOutline(isSelected), shape),
            )

            if (isLoading) TachiLoadingIndicator(modifier = Modifier.size(40.dp))
        }

        Text(text = label, style = MaterialTheme.typography.labelMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)

        // Language and size take a second line when a large font leaves no room for both.
        if (info.isNotEmpty()) Text(info, style = MaterialTheme.typography.labelSmall, maxLines = 2)

        if (detail.isNotEmpty()) {
            Text(
                text = detail,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
@ReadOnlyComposable
private fun coverLabel(cover: EntryCoverChoice): String {
    val index = cover.index

    return when {
        cover.type == "volume" && index != null -> stringResource(R.string.entry_edit_cover_volume, index)
        cover.type == "season" && index != null -> stringResource(R.string.entry_edit_cover_season, index)
        else -> stringResource(R.string.entry_edit_cover_other)
    }
}

// A small picture has room for the volume's number, not for the whole word in a large font.
@Composable
@ReadOnlyComposable
private fun shortCoverLabel(cover: EntryCoverChoice): String =
    cover.index
        ?.takeIf { cover.type == "volume" }
        ?.let { index -> stringResource(R.string.entry_edit_cover_volume_short, index) }
        ?: coverLabel(cover)

@Composable
@ReadOnlyComposable
private fun coverInfo(cover: EntryCoverChoice): String {
    val width = cover.width
    val size =
        when {
            width == null -> "…"
            width == 0 -> stringResource(R.string.entry_edit_cover_size_unknown)
            else -> "$width×${cover.height ?: width}"
        }

    return listOfNotNull(cover.language?.uppercase(), size).joinToString(" · ")
}

internal val CoverProblem.message: Int
    get() =
        when (this) {
            CoverProblem.TOO_LARGE -> R.string.entry_edit_cover_too_large
            CoverProblem.UNREADABLE -> R.string.entry_edit_cover_unreadable
            CoverProblem.NOT_LOADED -> R.string.entry_edit_cover_not_loaded
        }
