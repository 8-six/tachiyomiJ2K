package eu.kanade.tachiyomi.feature.manga.screens

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.plus
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.LocalTachiSpacing
import eu.kanade.tachiyomi.core.designsystem.theme.scaled
import eu.kanade.tachiyomi.core.ui.components.TachiVerticalDivider
import eu.kanade.tachiyomi.core.ui.components.rememberFold
import eu.kanade.tachiyomi.feature.manga.components.EntryCoverActions
import eu.kanade.tachiyomi.feature.manga.components.EntryHeaderItem
import eu.kanade.tachiyomi.feature.manga.components.EntrySectionGap
import eu.kanade.tachiyomi.feature.manga.state.EntrySuggestions
import eu.kanade.tachiyomi.feature.manga.state.EntryUiState

const val ENTRY_HEADER_PANE_TAG = "entry_header_pane"

// J2K's tablet: a smallest side of 600 dp. The header takes 40 percent of the width.
private val TabletMinSide = 600.dp
private const val HEADER_PANE_WEIGHT = 0.4f

// With the margin beside a row, at any density, the scroller's 48 dp handle stays off the filter and download buttons.
private val ScrollerGutter = 42.dp

/** Whether the window has room for J2K's tablet layout: a tablet, or as large a window, wider than tall. */
@Composable
@ReadOnlyComposable
internal fun isEntryTwoPane(): Boolean {
    val size = LocalWindowInfo.current.containerSize

    return size.width > size.height && with(LocalDensity.current) { size.height.toDp() } >= TabletMinSide
}

/** The header over its chapters, or beside them, each with its own scroll, when [isTwoPane]. */
@Suppress("LongParameterList") // The inputs of the two panes.
@Composable
internal fun EntryPanes(
    state: EntryUiState,
    actions: EntryActions,
    suggestions: EntrySuggestions,
    isTwoPane: Boolean,
    listState: LazyListState,
    headerState: LazyListState,
    barSpace: PaddingValues,
    cover: EntryCoverActions,
    filter: @Composable () -> Unit,
    /** What the selection's bar covers. */
    bottomSpace: PaddingValues = PaddingValues(),
    onTitlePlace: (bottom: Int) -> Unit = {},
    scrollToChapterPath: String? = null,
    onScrollToChapterReady: () -> Unit = {},
) {
    val stage = rememberRevealStage(listState = listState, isLoading = state.isLoading)
    val header = @Composable {
        EntryHeaderItem(
            state = state,
            actions = actions,
            cover = cover,
            isBodyShown = stage >= REVEAL_ROWS,
            isPane = isTwoPane,
            topSpace = barSpace,
            onTitlePlace = onTitlePlace,
        )
    }

    if (isTwoPane) {
        val fold = rememberFold()

        Row(modifier = fold.modifier.fillMaxSize()) {
            HeaderPane(
                state = state,
                actions = actions,
                suggestions = suggestions.takeIf { stage >= REVEAL_ALL },
                listState = headerState,
                bottomSpace = bottomSpace,
                // J2K widens the divider to a hinge: the header ends where the hinge starts.
                modifier = fold.sides?.let { Modifier.width(it.first) } ?: Modifier.weight(HEADER_PANE_WEIGHT),
                header = header,
            )
            fold.sides?.let { Spacer(modifier = Modifier.width(it.gap)) }
            TachiVerticalDivider()
            ChapterList(
                state = state,
                actions = actions,
                suggestions = null,
                listState = listState,
                stage = stage,
                barSpace = barSpace,
                modifier = Modifier.weight(1f - HEADER_PANE_WEIGHT),
                contentPadding = barSpace + bottomSpace + PaddingValues(end = ScrollerGutter),
                bottomSpace = bottomSpace,
                filter = filter,
                scrollToChapterPath = scrollToChapterPath,
                onScrollToChapterReady = onScrollToChapterReady,
            )
        }
    } else {
        ChapterList(
            state = state,
            actions = actions,
            suggestions = suggestions,
            listState = listState,
            stage = stage,
            barSpace = barSpace,
            contentPadding = bottomSpace,
            bottomSpace = bottomSpace,
            header = header,
            filter = filter,
            scrollToChapterPath = scrollToChapterPath,
            onScrollToChapterReady = onScrollToChapterReady,
        )
    }
}

// J2K keeps the read button and the related works with the header, above and apart from the chapters.
@Suppress("LongParameterList") // The pane's content and its scroll.
@Composable
private fun HeaderPane(
    state: EntryUiState,
    actions: EntryActions,
    suggestions: EntrySuggestions?,
    listState: LazyListState,
    bottomSpace: PaddingValues,
    modifier: Modifier = Modifier,
    header: @Composable () -> Unit,
) {
    val spacing = LocalTachiSpacing.current

    LazyColumn(
        state = listState,
        modifier = modifier.fillMaxHeight().testTag(ENTRY_HEADER_PANE_TAG),
        contentPadding = bottomSpace + PaddingValues(bottom = spacing.medium),
    ) {
        item(key = "header", contentType = "header") { header() }

        state.readingTarget?.let { target ->
            item(key = "read", contentType = "read") {
                HeaderReadButton(
                    target = target,
                    actions = actions,
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .padding(
                                start = spacing.scaled(16.dp),
                                top = spacing.scaled(EntrySectionGap),
                                end = spacing.scaled(16.dp),
                                bottom = spacing.small,
                            ),
                )
            }
        }

        if (suggestions != null) {
            suggestionRows(state = state, suggestions = suggestions, actions = actions)
        }
    }
}
