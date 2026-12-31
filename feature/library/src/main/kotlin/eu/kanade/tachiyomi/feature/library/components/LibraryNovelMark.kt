// The mark is drawn on a cover, whose size does not follow the density.
@file:Suppress("ktlint:tachi:fixed-gap")

package eu.kanade.tachiyomi.feature.library.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.ui.R as UiR

private const val ICON_SHARE = 0.5f

/** How far the mark reaches past the corner of its cover. */
internal val NovelMarkOverhang = 5.dp
internal val NovelMarkSize = 32.dp
internal val SmallNovelMarkSize = 24.dp

/** The sign of a novel on the bottom end corner of its cover. The work it marks says so to a screen reader. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun LibraryNovelMark(
    size: Dp,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme

    Box(
        modifier = modifier.size(size).background(colors.primary, MaterialShapes.Cookie9Sided.toShape()),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painter = painterResource(UiR.drawable.ic_book_24dp),
            contentDescription = null,
            tint = colors.onPrimary,
            modifier = Modifier.size(size * ICON_SHARE),
        )
    }
}
