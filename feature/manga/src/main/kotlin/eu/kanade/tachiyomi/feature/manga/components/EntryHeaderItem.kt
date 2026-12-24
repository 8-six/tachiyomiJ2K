package eu.kanade.tachiyomi.feature.manga.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.LocalTachiSpacing
import eu.kanade.tachiyomi.core.designsystem.theme.scaled
import eu.kanade.tachiyomi.core.ui.components.TachiIconButton
import eu.kanade.tachiyomi.core.ui.components.TachiTooltip
import eu.kanade.tachiyomi.core.ui.components.tachiFadeIn
import eu.kanade.tachiyomi.feature.manga.R
import eu.kanade.tachiyomi.feature.manga.screens.EntryActions
import eu.kanade.tachiyomi.feature.manga.state.EntryUiState
import eu.kanade.tachiyomi.feature.manga.state.EntryWorkEvent
import eu.kanade.tachiyomi.feature.manga.state.missingChapters

const val ENTRY_HEADER_TAG = "entry_header"

// J2K's margins above the sections of `manga_header_item`: the tags sit closer to their description.
internal val EntrySectionGap = 12.dp
internal val EntryTagsGap = 8.dp

/**
 * J2K's `MangaHeaderHolder`: the first item of the chapter list. In a pane of its own ([isPane]) the description stays
 * open and the chapter count is left to the list.
 */
@Suppress("LongParameterList") // The list's own inputs.
@Composable
internal fun EntryHeaderItem(
    state: EntryUiState,
    actions: EntryActions,
    cover: EntryCoverActions,
    modifier: Modifier = Modifier,
    isBodyShown: Boolean = true,
    isPane: Boolean = false,
    topSpace: PaddingValues = PaddingValues(),
    onTitlePlace: (bottom: Int) -> Unit = {},
) {
    val header = state.header
    val onWorkEvent = actions.onWorkEvent
    // The cover's color is read only while the setting wants it, each time the cover loads.
    val onAccent: ((Int?) -> Unit)? =
        if (header.isCoverThemed) {
            { accent -> onWorkEvent(EntryWorkEvent.CoverAccentRead(accent)) }
        } else {
            null
        }

    Column(modifier = modifier.fillMaxWidth().testTag(ENTRY_HEADER_TAG)) {
        CompositionLocalProvider(LocalEntryLibrarySearch provides actions.onLibrarySearch) {
            EntryHeaderTop(
                title = state.title,
                header = header,
                isLoading = state.isLoading,
                cover = cover.copy(onAccent = onAccent),
                onGlobalSearch = { query -> actions.onGenreSearch(query, true) },
                topSpace = topSpace,
                onTitlePlace = onTitlePlace,
            )
        }

        EntryHeaderActions(
            isFavorite = state.isFavorite,
            isLocal = header.isLocal,
            hasCategories = header.hasCategories,
            onWorkEvent = onWorkEvent,
            tracking = actions.tracking,
        )

        // The opening frame draws only the cover, title and actions; the text below follows a frame later.
        if (isBodyShown) {
            HeaderBody(state = state, actions = actions, isPane = isPane)
        }
    }
}

@Composable
private fun HeaderBody(
    state: EntryUiState,
    actions: EntryActions,
    isPane: Boolean,
) {
    Column(modifier = Modifier.tachiFadeIn(Unit)) {
        EntryDescriptionBlock(
            header = state.header,
            isExpanded = isPane || state.isDescriptionExpanded,
            onToggle = { actions.onWorkEvent(EntryWorkEvent.DescriptionToggled) },
            onGenreSearch = actions.onGenreSearch,
            modifier = Modifier.padding(top = LocalTachiSpacing.current.scaled(EntrySectionGap)),
            isFoldable = !isPane,
            isPending = state.isLoading || state.isRefreshing,
        )
    }
}

// The count with J2K's filter button, which takes the primary color while a filter is on.
@Composable
internal fun ChapterCountRow(
    state: EntryUiState,
    onFilter: () -> Unit,
) {
    Row(
        modifier =
            Modifier.fillMaxWidth().padding(
                start = LocalTachiSpacing.current.scaled(16.dp),
                top = LocalTachiSpacing.current.scaled(EntrySectionGap),
                end = LocalTachiSpacing.current.scaled(8.dp),
            ),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = chapterCountText(state),
            style = MaterialTheme.typography.titleSmall,
            modifier = Modifier.weight(1f),
        )
        TachiTooltip(label = stringResource(R.string.entry_filter_and_sort)) {
            TachiIconButton(onClick = onFilter) {
                Icon(
                    painter = painterResource(R.drawable.ic_filter_list_24dp),
                    contentDescription = stringResource(R.string.entry_filter_and_sort),
                    tint =
                        if (state.listSettings.shown.hasFilter) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                )
            }
        }
    }
}

@Composable
private fun chapterCountText(state: EntryUiState): String {
    val count =
        pluralStringResource(id = R.plurals.entry_chapter_count, count = state.chapters.size, state.chapters.size)
    val missing = state.missingChapters

    return if (missing > 0) {
        stringResource(
            R.string.entry_count_with_missing,
            count,
            pluralStringResource(id = R.plurals.entry_missing_chapters, count = missing, missing),
        )
    } else {
        count
    }
}
