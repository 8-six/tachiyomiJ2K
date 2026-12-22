package eu.kanade.tachiyomi.feature.reader.manga.components

import android.graphics.Bitmap
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.core.graphics.get
import eu.kanade.tachiyomi.feature.reader.manga.state.MangaReaderUiState
import eu.kanade.tachiyomi.feature.reader.manga.state.ReaderBackground
import eu.kanade.tachiyomi.feature.reader.manga.state.smartBackground
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** The colour behind the pager [item]'s page when a smart background reader colour reads it from the page. */
@Composable
internal fun rememberSmartBackground(
    state: MangaReaderUiState,
    item: Int,
): Color {
    val background = state.settings.background
    val isSmart = background == ReaderBackground.SMART_PAGE || background == ReaderBackground.SMART_THEME
    val page = state.viewerPages.getOrNull(item - 1)?.page
    val image = if (isSmart && page != null) state.pageImages[page] else null
    val color by produceState<Int?>(initialValue = null, image) {
        // A composable has no injected dispatcher; Default keeps the pixel reads off the main thread.
        @Suppress("InjectDispatcher")
        value =
            withContext(Dispatchers.Default) {
                val bitmap = image?.readable()

                bitmap?.let { smartBackground(width = it.width, height = it.height) { x, y -> it[x, y] } }
            }
    }

    return color?.let(::Color) ?: Color.Transparent
}

// A hardware bitmap cannot be read pixel by pixel, so its page keeps the plain background.
private fun ImageBitmap.readable(): Bitmap? = asAndroidBitmap().takeIf { it.config != Bitmap.Config.HARDWARE }
