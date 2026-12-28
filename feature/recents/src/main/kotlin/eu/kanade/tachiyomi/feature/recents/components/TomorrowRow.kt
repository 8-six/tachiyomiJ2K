package eu.kanade.tachiyomi.feature.recents.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.data.recents.RecentsWork
import eu.kanade.tachiyomi.core.designsystem.theme.scaled
import eu.kanade.tachiyomi.core.ui.components.TachiCardDepth
import eu.kanade.tachiyomi.core.ui.components.TachiFoldArrow
import eu.kanade.tachiyomi.core.ui.components.TachiStackedCovers
import eu.kanade.tachiyomi.core.ui.components.tachiCardRow
import eu.kanade.tachiyomi.core.ui.components.tachiFold
import eu.kanade.tachiyomi.core.ui.cover.CoverImage
import eu.kanade.tachiyomi.core.ui.cover.sourceCover
import eu.kanade.tachiyomi.feature.recents.R
import eu.kanade.tachiyomi.feature.recents.state.UpcomingRelease

private const val NAMED_WORKS = 2
private val ArrowEnd = 12.dp
private val CoversEdge = 8.dp
private val CoversTop = 12.dp

@Suppress("ktlint:tachi:fixed-shape") // A shelf of covers, the same in every density.
private val ShelfCover = DpSize(width = 72.dp, height = 104.dp)

/** What is expected tomorrow in one row: the work itself, or how many there are, which opens to their covers. */
@Suppress("LongParameterList", "UnstableCollections") // The releases come from the state, which is immutable.
@Composable
internal fun TomorrowRow(
    releases: List<UpcomingRelease>,
    isOpen: Boolean,
    isOutlined: Boolean,
    onToggle: () -> Unit,
    onWorkClick: (RecentsWork) -> Unit,
    modifier: Modifier = Modifier,
) {
    val only = releases.singleOrNull()

    if (only == null) {
        RecentsWorkRow(
            title =
                pluralStringResource(
                    id = R.plurals.recents_releases_expected,
                    count = releases.size,
                    releases.size,
                ),
            line = names(releases),
            cover = { TachiStackedCovers(covers = releases.map { release -> release.work.cover() }) },
            modifier =
                modifier
                    .tachiCardRow(isFirst = true, isLast = !isOpen)
                    .tachiFold(isExpanded = isOpen, onExpandedChange = { onToggle() }),
        ) {
            TachiFoldArrow(isExpanded = isOpen, modifier = Modifier.padding(end = scaled(ArrowEnd)))
        }
    } else {
        UpcomingRow(
            release = only,
            isOutlined = isOutlined,
            onClick = { onWorkClick(only.work) },
            modifier = modifier.tachiCardRow(isFirst = true, isLast = true),
        )
    }
}

/** The covers under an open [TomorrowRow]. */
@Suppress("UnstableCollections") // As above.
@Composable
internal fun TomorrowCovers(
    releases: List<UpcomingRelease>,
    onWorkClick: (RecentsWork) -> Unit,
    modifier: Modifier = Modifier,
) {
    TachiCardDepth {
        LazyRow(
            modifier = modifier.fillMaxWidth().tachiCardRow(isFirst = false, isLast = true),
            contentPadding = PaddingValues(horizontal = scaled(CoversEdge), vertical = scaled(CoversTop)),
            horizontalArrangement = Arrangement.spacedBy(scaled(CoversEdge)),
        ) {
            items(items = releases, key = { release -> release.key }) { release ->
                ShelfWork(release = release, onClick = { onWorkClick(release.work) })
            }
        }
    }
}

@Composable
private fun ShelfWork(
    release: UpcomingRelease,
    onClick: () -> Unit,
) {
    Column(modifier = Modifier.width(ShelfCover.width).clickable(role = Role.Button, onClick = onClick)) {
        CoverImage(
            model = release.work.cover(),
            contentDescription = null,
            shape = MaterialTheme.shapes.small,
            modifier = Modifier.size(ShelfCover),
        )
        Text(
            text = release.work.title,
            style = MaterialTheme.typography.labelLarge,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = scaled(4.dp)),
        )
        Text(
            text = release.chapterText(),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Suppress("UnstableCollections") // As above.
@Composable
@ReadOnlyComposable
private fun names(releases: List<UpcomingRelease>): String {
    val named = releases.take(NAMED_WORKS).joinToString { release -> release.work.title }
    val others = releases.size - NAMED_WORKS

    return if (others > 0) {
        pluralStringResource(id = R.plurals.recents_names_and_more, count = others, named, others)
    } else {
        named
    }
}

private fun RecentsWork.cover(): Any? = sourceCover(sourceId = key.sourceId, url = coverUrl)
