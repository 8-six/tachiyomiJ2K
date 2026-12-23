package eu.kanade.tachiyomi.feature.manga.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTokens
import eu.kanade.tachiyomi.core.ui.cover.CoverImage
import eu.kanade.tachiyomi.feature.manga.R
import eu.kanade.tachiyomi.feature.manga.overlays.EntryCoverClipboard
import eu.kanade.tachiyomi.feature.manga.state.CoverProblem
import eu.kanade.tachiyomi.feature.manga.state.CoverSort
import eu.kanade.tachiyomi.feature.manga.state.EntryCoverChoice
import eu.kanade.tachiyomi.feature.manga.state.EntryEditEvent
import eu.kanade.tachiyomi.feature.manga.state.EntryLookup
import eu.kanade.tachiyomi.feature.manga.state.WorkEditState
import eu.kanade.tachiyomi.feature.manga.state.coverModel
import eu.kanade.tachiyomi.feature.manga.state.isCoverResettable
import eu.kanade.tachiyomi.feature.manga.state.sortedBy

private val CoverWidth = 92.dp
private const val COVER_RATIO = 2f / 3f

private const val SEE_ALL_ABOVE = 3

const val COVER_ROW_TAG = "cover_row"

internal val CoverSort.label: Int
    get() =
        when (this) {
            CoverSort.VOLUME -> R.string.entry_edit_cover_sort_volume
            CoverSort.LANGUAGE -> R.string.entry_edit_cover_sort_language
            CoverSort.SOURCE -> R.string.entry_edit_cover_sort_source
        }

/** The cover card: the current cover and the trackers' covers in one row, with a sort, paste and the gallery picker. */
@Composable
internal fun EditCovers(
    state: WorkEditState,
    picker: CoverPickerState,
    onPickCover: () -> Unit,
    onEvent: (EntryEditEvent) -> Unit,
) {
    val lookup = state.lookup
    val sort = picker.sort
    val covers = remember(lookup, sort) { lookup?.covers.orEmpty().sortedBy(sort, lookup?.coverLanguages.orEmpty()) }

    EditCard(
        title = stringResource(R.string.entry_edit_cover),
        contentPadding = PaddingValues(),
        actions = {
            if (covers.size > 1) SortButton(sort = sort, onSort = { picker.sort = it })
            CoverButtons(onPickCover = onPickCover, onPaste = { uri -> onEvent(EntryEditEvent.CoverPicked(uri)) })
        },
    ) {
        LazyRow(
            modifier = Modifier.testTag(COVER_ROW_TAG),
            contentPadding = PaddingValues(horizontal = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item(key = "current") { CurrentCover(state = state, onReset = { onEvent(EntryEditEvent.CoverReset) }) }
            items(covers, key = { cover -> cover.url }) { cover ->
                OfferedCoverCell(
                    state = state,
                    cover = cover,
                    onEvent = onEvent,
                    modifier = Modifier.animateItem().width(CoverWidth),
                )
            }

            if (covers.size > SEE_ALL_ABOVE) {
                item(key = "see_all") { SeeAllCell(count = covers.size, onClick = { picker.isGalleryOpen = true }) }
            }

            if (lookup == null) item(key = "loading") { LoadingCell() }
        }

        state.coverProblem?.let { problem ->
            Text(
                text = stringResource(problem.message),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.padding(horizontal = 12.dp),
            )
        }

        LookupProblem(lookup = lookup, onRetry = { onEvent(EntryEditEvent.LookupRetried) })
    }
}

// The search for covers holds nothing back: what failed is named, and the rest of the editor works.
@Composable
private fun LookupProblem(
    lookup: EntryLookup?,
    onRetry: () -> Unit,
) {
    val hasProblem = lookup != null && (lookup.isFailed || lookup.failures.isNotEmpty())

    if (lookup == null || !hasProblem) return

    Row(
        modifier = Modifier.fillMaxWidth().padding(start = 12.dp, end = 4.dp),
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
        TextButton(onClick = onRetry) { Text(stringResource(R.string.entry_edit_retry)) }
    }
}

@Composable
private fun LoadingCell() {
    val description = stringResource(R.string.entry_edit_covers_loading)

    Box(
        modifier = Modifier.width(CoverWidth).aspectRatio(COVER_RATIO),
        contentAlignment = Alignment.Center,
    ) {
        CircularProgressIndicator(
            modifier = Modifier.size(24.dp).semantics { contentDescription = description },
            strokeWidth = 2.dp,
        )
    }
}

@Composable
private fun RowScope.CoverButtons(
    onPickCover: () -> Unit,
    onPaste: (uri: String) -> Unit,
) {
    val context = LocalContext.current
    // The clipboard may change while another app has the focus. This is the sheet's own window, not the page's.
    val isFocused = LocalWindowInfo.current.isWindowFocused
    val hasPicture = remember(isFocused) { EntryCoverClipboard.hasPicture(context) }

    if (hasPicture) {
        IconButton(onClick = { EntryCoverClipboard.picture(context)?.let { uri -> onPaste(uri.toString()) } }) {
            Icon(
                painter = painterResource(R.drawable.ic_content_paste_24dp),
                contentDescription = stringResource(R.string.entry_cover_paste),
            )
        }
    }

    IconButton(onClick = onPickCover) {
        Icon(
            painter = painterResource(R.drawable.ic_add_photo_24dp),
            contentDescription = stringResource(R.string.entry_edit_cover_from_gallery),
        )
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

        DropdownMenu(expanded = isOpen, onDismissRequest = { isOpen = false }) {
            CoverSort.entries.forEach { option ->
                DropdownMenuItem(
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

@Composable
private fun CurrentCover(
    state: WorkEditState,
    onReset: () -> Unit,
) {
    Box {
        CoverCell(
            model = state.coverModel,
            label = stringResource(R.string.entry_edit_current_cover),
            info = "",
            detail = "",
            isSelected = state.pickedCoverUrl == null,
            isLoading = false,
            onClick = null,
            modifier = Modifier.width(CoverWidth),
        )

        if (state.isCoverResettable) {
            FilledTonalIconButton(onClick = onReset, modifier = Modifier.align(Alignment.TopEnd).size(32.dp)) {
                Icon(
                    painter = painterResource(R.drawable.ic_history_24dp),
                    contentDescription = stringResource(R.string.entry_edit_reset_cover),
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}

/** One of the trackers' covers, in the row or in the gallery; [onPick] runs after it was chosen. */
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

// The row's last cell, as big as a cover: every tracker cover in a grid.
@Composable
private fun SeeAllCell(
    count: Int,
    onClick: () -> Unit,
) {
    Column(modifier = Modifier.width(CoverWidth), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Surface(
            onClick = onClick,
            shape = MaterialTheme.shapes.medium,
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            contentColor = MaterialTheme.colorScheme.primary,
            modifier = Modifier.fillMaxWidth().aspectRatio(COVER_RATIO),
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null)
                Text(stringResource(R.string.entry_edit_cover_see_all), style = MaterialTheme.typography.labelLarge)
            }
        }

        Text(
            text = pluralStringResource(R.plurals.entry_edit_cover_count, count, count),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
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
    onClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val shape = MaterialTheme.shapes.medium
    val outline =
        if (isSelected) {
            BorderStroke(2.dp, MaterialTheme.colorScheme.primary)
        } else {
            BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        }

    Column(
        modifier =
            modifier
                .semantics { selected = isSelected }
                .then(if (onClick == null) Modifier else Modifier.clickable(role = Role.Button, onClick = onClick)),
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
                        .border(outline, shape),
            )

            if (isLoading) LoadingIndicator(modifier = Modifier.size(40.dp))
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

private val CoverProblem.message: Int
    get() =
        when (this) {
            CoverProblem.TOO_LARGE -> R.string.entry_edit_cover_too_large
            CoverProblem.UNREADABLE -> R.string.entry_edit_cover_unreadable
            CoverProblem.NOT_LOADED -> R.string.entry_edit_cover_not_loaded
        }
