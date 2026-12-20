package eu.kanade.tachiyomi.feature.manga.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.feature.manga.R
import eu.kanade.tachiyomi.feature.manga.screens.EntryActions
import eu.kanade.tachiyomi.feature.manga.state.EntryUiState
import eu.kanade.tachiyomi.feature.manga.state.EntryWorkEvent
import eu.kanade.tachiyomi.feature.manga.state.missingChapters

const val ENTRY_HEADER_TAG = "entry_header"

/** J2K's `MangaHeaderHolder`: the first item of the chapter list. */
@Composable
internal fun EntryHeaderItem(
    state: EntryUiState,
    actions: EntryActions,
    onCoverClick: () -> Unit,
    modifier: Modifier = Modifier,
    isBodyShown: Boolean = true,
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
                onCoverClick = onCoverClick,
                onAccent = onAccent,
                onGlobalSearch = { query -> actions.onGenreSearch(query, true) },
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
            EntryDescriptionBlock(
                header = header,
                isExpanded = state.isDescriptionExpanded,
                onToggle = { onWorkEvent(EntryWorkEvent.DescriptionToggled) },
                onGenreSearch = actions.onGenreSearch,
                modifier = Modifier.padding(top = 4.dp),
            )
            Text(
                text = chapterCountText(state),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 4.dp),
            )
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
