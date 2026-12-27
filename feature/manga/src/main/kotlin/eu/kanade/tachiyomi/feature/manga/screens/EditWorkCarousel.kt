package eu.kanade.tachiyomi.feature.manga.screens

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PageSize
import androidx.compose.foundation.pager.PagerDefaults
import androidx.compose.foundation.pager.PagerSnapDistance
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import eu.kanade.tachiyomi.core.data.CoverChange
import eu.kanade.tachiyomi.core.designsystem.theme.LocalReduceMotion
import eu.kanade.tachiyomi.core.designsystem.theme.scaled
import eu.kanade.tachiyomi.core.ui.components.TachiLoadingIndicator
import eu.kanade.tachiyomi.core.ui.cover.CoverImage
import eu.kanade.tachiyomi.feature.manga.R
import eu.kanade.tachiyomi.feature.manga.state.CoverSort
import eu.kanade.tachiyomi.feature.manga.state.EntryCoverChoice
import eu.kanade.tachiyomi.feature.manga.state.EntryEditEvent
import eu.kanade.tachiyomi.feature.manga.state.WorkEditState
import eu.kanade.tachiyomi.feature.manga.state.offeredCoverUrl
import eu.kanade.tachiyomi.feature.manga.state.ownCoverModel
import eu.kanade.tachiyomi.feature.manga.state.sortedBy
import kotlinx.coroutines.launch
import kotlin.math.absoluteValue

const val COVER_CAROUSEL_TAG = "cover_carousel"

private val CoverWidth = 168.dp
private const val COVER_RATIO = 2f / 3f

// The covers at the sides are smaller and dimmer than the one that will be saved.
private const val SIDE_SCALE = 0.83f
private const val SIDE_ALPHA = 0.55f
private const val COVERS_PER_FLING = 6

/**
 * The work's own cover and then the trackers' ones in the order of [sort], one at a time between its neighbors. The one
 * it stops at is the cover to save.
 */
@Composable
internal fun CoverCarousel(
    state: WorkEditState,
    sort: CoverSort,
    onEvent: (EntryEditEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val lookup = state.lookup
    val covers =
        remember(lookup, sort) { lookup?.covers.orEmpty().sortedBy(sort, lookup?.coverLanguages.orEmpty()) }

    val selected = covers.indexOfFirst { cover -> cover.url == state.offeredCoverUrl } + 1
    val pager = rememberPagerState(initialPage = selected) { covers.size + 1 }

    FollowSelection(pager = pager, selected = selected)
    ReportSettledPage(pager = pager, selected = selected) { page ->
        val cover = covers.getOrNull(page - 1)

        onEvent(if (cover == null) EntryEditEvent.CoverKept else EntryEditEvent.CoverChosen(cover.url))
    }

    covers.getOrNull(pager.settledPage - 1)?.let { cover -> AskForSize(cover = cover, onEvent = onEvent) }

    Column(modifier = modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        BoxWithConstraints {
            HorizontalPager(
                state = pager,
                contentPadding = PaddingValues(horizontal = ((maxWidth - CoverWidth) / 2).coerceAtLeast(0.dp)),
                pageSize = PageSize.Fixed(CoverWidth),
                beyondViewportPageCount = 1,
                flingBehavior =
                    PagerDefaults.flingBehavior(
                        state = pager,
                        pagerSnapDistance = PagerSnapDistance.atMost(COVERS_PER_FLING),
                    ),
                key = { page -> covers.getOrNull(page - 1)?.url ?: OWN_COVER_KEY },
                modifier = Modifier.testTag(COVER_CAROUSEL_TAG),
            ) { page ->
                CarouselCover(state = state, cover = covers.getOrNull(page - 1), page = page, pager = pager)
            }
        }

        CoverCaption(
            state = state,
            cover = covers.getOrNull(pager.currentPage - 1),
            position = pager.currentPage + 1,
            count = covers.size + 1,
        )
    }
}

private const val OWN_COVER_KEY = "own"

// A picked picture, a reset or a cover that failed to load moves the carousel; the user's own swipe is already there.
@Composable
private fun FollowSelection(
    pager: PagerState,
    selected: Int,
) {
    val isReduced = LocalReduceMotion.current

    LaunchedEffect(selected) {
        if (pager.currentPage != selected) {
            if (isReduced) pager.scrollToPage(selected) else pager.animateScrollToPage(selected)
        }
    }
}

@Composable
private fun ReportSettledPage(
    pager: PagerState,
    selected: Int,
    onSettle: (Int) -> Unit,
) {
    val report by rememberUpdatedState(onSettle)
    val current by rememberUpdatedState(selected)

    LaunchedEffect(pager) {
        snapshotFlow { pager.settledPage }.collect { page ->
            if (page != current) report(page)
        }
    }
}

@Composable
private fun CarouselCover(
    state: WorkEditState,
    cover: EntryCoverChoice?,
    page: Int,
    pager: PagerState,
) {
    val scope = rememberCoroutineScope()
    val isReduced = LocalReduceMotion.current
    val description =
        listOf(coverTitle(state, cover), coverDetails(cover = cover, position = page + 1, count = pager.pageCount))
            .filter(String::isNotEmpty)
            .joinToString()

    val goToCover: () -> Unit = {
        scope.launch { if (isReduced) pager.scrollToPage(page) else pager.animateScrollToPage(page) }
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier =
            Modifier
                .shrunkBeside(pager = pager, page = page)
                .fillMaxWidth()
                .aspectRatio(COVER_RATIO)
                .clip(MaterialTheme.shapes.medium)
                .selectable(selected = page == pager.currentPage, role = Role.RadioButton, onClick = goToCover)
                .semantics { contentDescription = description },
    ) {
        CoverImage(
            model = if (cover == null) state.ownCoverModel else cover.url,
            contentDescription = null,
            modifier = Modifier.matchParentSize(),
        )

        if (cover != null && cover.url == state.loadingCoverUrl) {
            TachiLoadingIndicator(modifier = Modifier.size(40.dp))
        }
    }
}

// The covers say the same to a screen reader, so the text is only for the eyes.
@Composable
private fun CoverCaption(
    state: WorkEditState,
    cover: EntryCoverChoice?,
    position: Int,
    count: Int,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier =
            Modifier
                .padding(start = scaled(16.dp), top = scaled(8.dp), end = scaled(16.dp))
                .clearAndSetSemantics {},
    ) {
        Text(text = coverTitle(state, cover), style = MaterialTheme.typography.titleMedium, maxLines = 1)
        Text(
            // The line stays while a work has one cover, so nothing moves when the trackers answer.
            text = coverDetails(cover = cover, position = position, count = count),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
@ReadOnlyComposable
private fun coverTitle(
    state: WorkEditState,
    cover: EntryCoverChoice?,
): String =
    when {
        cover != null -> coverLabel(cover)
        state.ownCover is CoverChange.Replace -> stringResource(R.string.entry_edit_cover_picked)
        state.ownCover == CoverChange.Keep && state.hasCustomCover -> stringResource(R.string.entry_edit_cover_current)
        else -> stringResource(R.string.entry_cover_original)
    }

@Composable
@ReadOnlyComposable
private fun coverDetails(
    cover: EntryCoverChoice?,
    position: Int,
    count: Int,
): String {
    val place = stringResource(R.string.entry_edit_cover_position, position, count).takeIf { count > 1 }

    return listOfNotNull(
        cover?.run { service.ifEmpty { null } },
        cover?.let { coverInfo(it) },
        place,
    ).joinToString(" · ")
}

// A cover away from the middle of the carousel is smaller and dimmer.
private fun Modifier.shrunkBeside(
    pager: PagerState,
    page: Int,
): Modifier =
    graphicsLayer {
        val distance = pager.getOffsetDistanceInPages(page).absoluteValue.coerceAtMost(1f)
        val scale = lerp(start = 1f, stop = SIDE_SCALE, fraction = distance)

        scaleX = scale
        scaleY = scale
        alpha = lerp(start = 1f, stop = SIDE_ALPHA, fraction = distance)
    }
