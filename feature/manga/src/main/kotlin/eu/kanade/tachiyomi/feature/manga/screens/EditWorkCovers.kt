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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.ui.cover.CoverImage
import eu.kanade.tachiyomi.feature.manga.R
import eu.kanade.tachiyomi.feature.manga.state.CoverProblem
import eu.kanade.tachiyomi.feature.manga.state.EntryCoverChoice
import eu.kanade.tachiyomi.feature.manga.state.EntryEditEvent
import eu.kanade.tachiyomi.feature.manga.state.WorkEditState
import eu.kanade.tachiyomi.feature.manga.state.coverModel
import eu.kanade.tachiyomi.feature.manga.state.isCoverResettable

private val CoverWidth = 100.dp
private const val COVER_RATIO = 2f / 3f

internal enum class CoverSort(
    val label: Int,
) {
    VOLUME(R.string.entry_edit_cover_sort_volume),
    LANGUAGE(R.string.entry_edit_cover_sort_language),
    SOURCE(R.string.entry_edit_cover_sort_source),
}

// The series cover, which has no type, stays first; "Source" keeps the trackers' own order.
internal fun List<EntryCoverChoice>.sortedBy(sort: CoverSort): List<EntryCoverChoice> {
    val byVolume =
        compareBy<EntryCoverChoice>(
            { it.type != null },
            { it.index?.toDoubleOrNull() ?: Double.MAX_VALUE },
            { it.language.orEmpty() },
        )

    return when (sort) {
        CoverSort.VOLUME -> sortedWith(byVolume)
        CoverSort.LANGUAGE -> sortedWith(compareBy<EntryCoverChoice> { it.language.orEmpty() }.then(byVolume))
        CoverSort.SOURCE -> this
    }
}

/** The cover card: the current cover and the trackers' covers in one row, with a sort and the gallery picker. */
@Composable
internal fun EditCovers(
    state: WorkEditState,
    onPickCover: () -> Unit,
    onEvent: (EntryEditEvent) -> Unit,
) {
    var sort by rememberSaveable { mutableStateOf(CoverSort.VOLUME) }
    val lookup = state.lookup
    val covers = remember(lookup, sort) { lookup?.covers.orEmpty().sortedBy(sort) }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        CoversHeading(sort = sort, onSort = { sort = it }, onPickCover = onPickCover)
        LazyRow(
            contentPadding = PaddingValues(horizontal = 24.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item(key = "current") { CurrentCover(state = state, onReset = { onEvent(EntryEditEvent.CoverReset) }) }
            items(covers, key = { cover -> cover.url }) { cover ->
                CoverCell(
                    model = cover.url,
                    label = coverLabel(cover),
                    info = coverInfo(cover),
                    detail = listOfNotNull(cover.service.ifEmpty { null }, cover.note).joinToString(" · "),
                    isSelected = state.pickedCoverUrl == cover.url,
                    onClick = { onEvent(EntryEditEvent.CoverChosen(cover.url)) },
                    modifier = Modifier.animateItem(),
                )
            }

            if (lookup == null || state.isCoverLoading) {
                item(key = "loading") {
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
            }
        }

        val problems =
            listOfNotNull(state.coverProblem?.let { stringResource(it.message) }) + lookup?.failures.orEmpty()

        problems.forEach { problem ->
            Text(
                text = problem,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 24.dp),
            )
        }
    }
}

@Composable
private fun CoversHeading(
    sort: CoverSort,
    onSort: (CoverSort) -> Unit,
    onPickCover: () -> Unit,
) {
    var isOpen by remember { mutableStateOf(false) }

    Row(
        modifier = Modifier.fillMaxWidth().padding(start = 24.dp, end = 16.dp, top = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = stringResource(R.string.entry_edit_cover),
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.weight(1f),
        )
        Box {
            val description = stringResource(R.string.entry_edit_cover_sort)

            Row(
                modifier =
                    Modifier
                        .clip(MaterialTheme.shapes.small)
                        .clickable(onClickLabel = description, role = Role.Button) { isOpen = true }
                        .padding(horizontal = 8.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(stringResource(sort.label), style = MaterialTheme.typography.labelLarge)
                Icon(
                    painter = painterResource(R.drawable.ic_sort_24dp),
                    contentDescription = null,
                    modifier = Modifier.size(20.dp),
                )
            }

            DropdownMenu(expanded = isOpen, onDismissRequest = { isOpen = false }) {
                CoverSort.entries.forEach { option ->
                    DropdownMenuItem(
                        text = { Text(stringResource(option.label)) },
                        onClick = {
                            isOpen = false
                            onSort(option)
                        },
                    )
                }
            }
        }

        IconButton(onClick = onPickCover) {
            Icon(
                painter = painterResource(R.drawable.ic_add_photo_24dp),
                contentDescription = stringResource(R.string.entry_edit_cover_from_gallery),
            )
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
            onClick = null,
        )

        if (state.isCoverResettable) {
            FilledTonalIconButton(onClick = onReset, modifier = Modifier.align(Alignment.TopEnd)) {
                Icon(
                    painter = painterResource(R.drawable.ic_history_24dp),
                    contentDescription = stringResource(R.string.entry_edit_reset_cover),
                )
            }
        }
    }
}

@Suppress("LongParameterList") // A cell is its picture and three captions.
@Composable
private fun CoverCell(
    model: Any?,
    label: String,
    info: String,
    detail: String,
    isSelected: Boolean,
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
                .width(CoverWidth)
                .semantics { selected = isSelected }
                .then(if (onClick == null) Modifier else Modifier.clickable(role = Role.Button, onClick = onClick)),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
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
        Text(text = label, style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)

        if (info.isNotEmpty()) Text(info, style = MaterialTheme.typography.labelSmall, maxLines = 1)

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

private fun coverInfo(cover: EntryCoverChoice): String {
    val size = if (cover.width != null && cover.height != null) "${cover.width}×${cover.height}" else null

    return listOfNotNull(cover.language?.uppercase(), size).joinToString(" · ")
}

private val CoverProblem.message: Int
    get() =
        when (this) {
            CoverProblem.TOO_LARGE -> R.string.entry_edit_cover_too_large
            CoverProblem.UNREADABLE -> R.string.entry_edit_cover_unreadable
        }
