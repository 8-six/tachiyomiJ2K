package eu.kanade.tachiyomi.feature.manga.screens

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTokens
import eu.kanade.tachiyomi.core.designsystem.theme.scaled
import eu.kanade.tachiyomi.core.ui.components.TachiDropdownMenu
import eu.kanade.tachiyomi.core.ui.components.TachiLoadingIndicator
import eu.kanade.tachiyomi.core.ui.components.TachiMenuItem
import eu.kanade.tachiyomi.core.ui.components.TachiTextButton
import eu.kanade.tachiyomi.core.ui.cover.CoverImage
import eu.kanade.tachiyomi.feature.manga.R
import eu.kanade.tachiyomi.feature.manga.components.coverOutline
import eu.kanade.tachiyomi.feature.manga.state.CoverProblem
import eu.kanade.tachiyomi.feature.manga.state.CoverSort
import eu.kanade.tachiyomi.feature.manga.state.EntryCoverChoice
import eu.kanade.tachiyomi.feature.manga.state.EntryEditEvent
import eu.kanade.tachiyomi.feature.manga.state.EntryLookup
import eu.kanade.tachiyomi.feature.manga.state.WorkEditState
import eu.kanade.tachiyomi.feature.manga.state.offeredCoverUrl
import eu.kanade.tachiyomi.core.ui.R as UiR

private const val COVER_RATIO = 2f / 3f

internal val CoverSort.label: Int
    get() =
        when (this) {
            CoverSort.VOLUME -> R.string.entry_edit_cover_sort_volume
            CoverSort.LANGUAGE -> R.string.entry_edit_cover_sort_language
            CoverSort.SOURCE -> R.string.entry_edit_cover_sort_source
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
        modifier = Modifier.fillMaxWidth().padding(start = scaled(16.dp), end = scaled(8.dp)),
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
        TachiTextButton(onClick = onRetry) { Text(stringResource(UiR.string.ui_retry)) }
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
                    .padding(horizontal = scaled(8.dp)),
            horizontalArrangement = Arrangement.spacedBy(scaled(4.dp)),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_sort_24dp),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp),
            )
            Text(
                text = stringResource(sort.label),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
            )
        }

        TachiDropdownMenu(expanded = isOpen, onDismissRequest = { isOpen = false }) {
            CoverSort.entries.forEach { option ->
                val isSelected = option == sort

                TachiMenuItem(
                    text = {
                        Text(
                            text = stringResource(option.label),
                            color =
                                if (isSelected) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                },
                        )
                    },
                    modifier =
                        Modifier.semantics {
                            role = Role.RadioButton
                            selected = isSelected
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

/** As J2K, a size the service leaves out is read from the picture once it shows. */
@Composable
internal fun AskForSize(
    cover: EntryCoverChoice,
    onEvent: (EntryEditEvent) -> Unit,
) {
    val report by rememberUpdatedState(onEvent)

    SideEffect(cover.url) {
        if (cover.width == null) report(EntryEditEvent.CoverSizeNeeded(cover.url))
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
    AskForSize(cover = cover, onEvent = onEvent)
    CoverCell(
        model = cover.url,
        label = coverLabel(cover),
        info = coverInfo(cover),
        detail = cover.note.orEmpty(),
        isSelected = state.offeredCoverUrl == cover.url,
        isLoading = state.loadingCoverUrl == cover.url,
        onClick = {
            onEvent(EntryEditEvent.CoverChosen(cover.url))
            onPick()
        },
        modifier = modifier,
    )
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

        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )

        // Language and size take a second line when a large font leaves no room for both.
        if (info.isNotEmpty()) {
            Text(
                text = info,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
            )
        }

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
internal fun coverLabel(cover: EntryCoverChoice): String {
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
internal fun shortCoverLabel(cover: EntryCoverChoice): String =
    cover.index
        ?.takeIf { cover.type == "volume" }
        ?.let { index -> stringResource(R.string.entry_edit_cover_volume_short, index) }
        ?: coverLabel(cover)

@Composable
@ReadOnlyComposable
internal fun coverInfo(cover: EntryCoverChoice): String {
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
