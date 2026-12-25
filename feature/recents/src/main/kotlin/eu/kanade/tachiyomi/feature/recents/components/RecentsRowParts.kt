package eu.kanade.tachiyomi.feature.recents.components

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTokens
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.core.ui.components.TachiIconButton
import eu.kanade.tachiyomi.core.ui.cover.CoverImage
import eu.kanade.tachiyomi.core.ui.cover.CoverOrigins
import eu.kanade.tachiyomi.core.ui.cover.SharedCoverKey
import eu.kanade.tachiyomi.core.ui.cover.tileSharedCover
import eu.kanade.tachiyomi.core.ui.cover.touchesSharedCover
import eu.kanade.tachiyomi.feature.recents.R

internal val RecentsCoverWidth = 60.dp
internal val RecentsCoverHeight = 80.dp
internal val RecentsSmallCover = 40.dp
internal val RecentsCoverGap = 12.dp
internal val RecentsRowHorizontal = 16.dp
private val RecentsCoverOutlineWidth = 1.dp
private const val MAX_EXTRA_CHAPTERS = 20

// J2K greys read chapters out (`ChapterUtil.readColor`).
@Composable
@ReadOnlyComposable
internal fun recentsChapterColor(isRead: Boolean): Color =
    if (isRead) MaterialTheme.colorScheme.outline else MaterialTheme.colorScheme.onSurface

/**
 * J2K keeps long folds short (`shorterList`): past twenty chapters, the first and last ten stay
 * around a null that stands for the "and N more" line. The second value is how many were left out.
 */
internal fun <T> foldedChapters(chapters: List<T>): Pair<List<T?>, Int> =
    if (chapters.size > MAX_EXTRA_CHAPTERS + 1) {
        val kept = chapters.take(MAX_EXTRA_CHAPTERS / 2) + null + chapters.takeLast(MAX_EXTRA_CHAPTERS / 2)

        kept to chapters.size - MAX_EXTRA_CHAPTERS
    } else {
        chapters to 0
    }

/** J2K's row cover: a uniform 60x80 crop, or the cover's own shape fitted to the same height. */
@Suppress("LongParameterList") // The model, description, both cover options and the small-row mode.
@Composable
internal fun RecentsRowCover(
    model: Any?,
    contentDescription: String?,
    isUniform: Boolean,
    isOutlined: Boolean,
    modifier: Modifier = Modifier,
    isSmall: Boolean = false,
    shared: SharedCoverKey? = null,
) {
    val shape = MaterialTheme.shapes.small
    val sizeModifier =
        when {
            isSmall -> Modifier.size(RecentsSmallCover)
            isUniform -> Modifier.size(width = RecentsCoverWidth, height = RecentsCoverHeight)
            else -> Modifier.height(RecentsCoverHeight).widthIn(min = TachiTokens.TouchTarget)
        }

    val outlineModifier =
        if (isOutlined) {
            Modifier.border(RecentsCoverOutlineWidth, MaterialTheme.colorScheme.outlineVariant, shape)
        } else {
            Modifier
        }

    CoverImage(
        model = model,
        contentDescription = contentDescription,
        shape = shape,
        modifier = modifier.movingRowCover(shared = shared, shape = shape).then(sizeModifier).then(outlineModifier),
        contentScale = if (isSmall || isUniform) ContentScale.Crop else ContentScale.Fit,
    )
}

/** One row's cover: the same work shows in several rows. */
internal fun recentsCoverKey(
    work: WorkKey,
    row: String,
): SharedCoverKey = SharedCoverKey(work = work, origin = "${CoverOrigins.RECENTS}:$row")

/** The cover's own place in the transition to the details, which a finger on it picks. */
@Composable
internal fun Modifier.movingRowCover(
    shared: SharedCoverKey?,
    shape: Shape,
): Modifier =
    if (shared == null) {
        this
    } else {
        touchesSharedCover(work = shared.work, origin = shared.origin)
            .tileSharedCover(work = shared.work, origin = shared.origin, shape = shape)
    }

@Composable
internal fun RecentsExpandButton(
    isExpanded: Boolean,
    onClick: () -> Unit,
) {
    TachiIconButton(
        icon = if (isExpanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
        contentDescription = stringResource(if (isExpanded) R.string.recents_show_less else R.string.recents_show_more),
        onClick = onClick,
    )
}
