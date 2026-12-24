package eu.kanade.tachiyomi.feature.reader.manga.components

import android.graphics.Bitmap
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.core.graphics.get
import eu.kanade.tachiyomi.feature.reader.manga.state.MangaReaderUiState
import eu.kanade.tachiyomi.feature.reader.manga.state.ReaderBackground
import eu.kanade.tachiyomi.feature.reader.manga.state.smartBackground
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** What is behind a pager item, and the colour of what is written on it. */
internal data class PageBackdrop(
    val color: Color,
    val content: Color,
    /** Read from the page, so the pager's item paints it itself, under the pages' filters as the page is. */
    val isSmart: Boolean = false,
)

/**
 * The backdrop of the pager's [item]. A smart background reads its colour from the page; while the page has no image
 * yet, or its pixels are being read, the theme's background shows, so no white comes before a dark page. A page that
 * gives no colour, or cannot be read, keeps the plain one, as a chapter's transition does. A composable has no injected
 * dispatcher; [reader] keeps the pixel reads off the main thread.
 */
@Suppress("InjectDispatcher")
@Composable
internal fun rememberPageBackdrop(
    state: MangaReaderUiState,
    item: Int,
    reader: CoroutineDispatcher = Dispatchers.Default,
): PageBackdrop {
    val background = state.settings.background
    val isSmart = background == ReaderBackground.SMART_PAGE || background == ReaderBackground.SMART_THEME
    val plain = PageBackdrop(color = background.color(), content = background.contentColor(), isSmart = isSmart)

    if (!isSmart) return plain

    val pending =
        plain.copy(color = MaterialTheme.colorScheme.background, content = MaterialTheme.colorScheme.onBackground)
    val page = state.viewerPages.getOrNull(item - 1)?.page
    val image = page?.let { state.pageImages[it] }
    val isTransition = page == null && state.pages.isNotEmpty() && !state.isLoading && state.error == null
    var read by remember(key1 = image, key2 = plain) { mutableStateOf<PageBackdrop?>(null) }

    LaunchedEffect(key1 = image, key2 = plain) {
        if (image != null) {
            read = withContext(reader) { image.smartColor()?.let { plain.copy(color = Color(it)) } ?: plain }
        }
    }

    return if (isTransition) plain else read ?: pending
}

@Composable
@ReadOnlyComposable
internal fun ReaderBackground.color(): Color =
    when (this) {
        ReaderBackground.WHITE -> Color.White
        ReaderBackground.BLACK -> Color.Black
        ReaderBackground.GRAY -> Color.DarkGray
        ReaderBackground.THEME, ReaderBackground.SMART_THEME -> MaterialTheme.colorScheme.background
        ReaderBackground.SMART_PAGE -> Color.White
    }

@Composable
@ReadOnlyComposable
internal fun ReaderBackground.contentColor(): Color =
    when (this) {
        ReaderBackground.WHITE -> Color.Black
        ReaderBackground.BLACK, ReaderBackground.GRAY -> Color.White
        ReaderBackground.THEME, ReaderBackground.SMART_THEME -> MaterialTheme.colorScheme.onBackground
        ReaderBackground.SMART_PAGE -> Color.Black
    }

// A hardware bitmap cannot be read pixel by pixel.
private fun ImageBitmap.smartColor(): Int? {
    val bitmap = asAndroidBitmap().takeIf { it.config != Bitmap.Config.HARDWARE } ?: return null

    return smartBackground(width = bitmap.width, height = bitmap.height) { x, y -> bitmap[x, y] }
}
