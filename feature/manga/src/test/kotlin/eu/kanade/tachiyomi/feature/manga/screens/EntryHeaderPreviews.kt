package eu.kanade.tachiyomi.feature.manga.screens

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Shader
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalInspectionMode
import coil3.annotation.ExperimentalCoilApi
import coil3.asImage
import coil3.compose.AsyncImagePreviewHandler
import coil3.compose.LocalAsyncImagePreviewHandler
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.feature.manga.state.EntrySuggestions
import eu.kanade.tachiyomi.feature.manga.state.EntryUiState

private const val COVER_WIDTH = 200
private const val COVER_HEIGHT = 300
private const val COVER_TOP = 0xFF1E5AA8.toInt()
private const val COVER_BOTTOM = 0xFFE0A030.toInt()

/** Shows [state] with every cover drawn from a painted bitmap, so tests never reach the network. */
@OptIn(ExperimentalCoilApi::class)
@Composable
internal fun EntryWithCover(
    state: EntryUiState,
    actions: EntryActions = EntryActions(),
    darkTheme: Boolean = false,
    suggestions: EntrySuggestions = EntrySuggestions(),
) {
    WithPaintedCovers(darkTheme = darkTheme) {
        EntryContent(state = state, actions = actions, suggestions = suggestions)
    }
}

/** Shows [content] in the app's theme with every cover drawn from a painted bitmap. */
@OptIn(ExperimentalCoilApi::class)
@Composable
internal fun WithPaintedCovers(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit,
) {
    val cover = paintedCover().asImage()

    CompositionLocalProvider(
        LocalInspectionMode provides true,
        LocalAsyncImagePreviewHandler provides AsyncImagePreviewHandler { cover },
    ) {
        TachiTheme(darkTheme = darkTheme, dynamicColor = false, content = content)
    }
}

private fun paintedCover(): Bitmap {
    val bitmap = Bitmap.createBitmap(COVER_WIDTH, COVER_HEIGHT, Bitmap.Config.ARGB_8888)
    val paint =
        Paint().apply {
            shader =
                LinearGradient(
                    0f,
                    0f,
                    0f,
                    COVER_HEIGHT.toFloat(),
                    COVER_TOP,
                    COVER_BOTTOM,
                    Shader.TileMode.CLAMP,
                )
        }

    Canvas(bitmap).drawRect(0f, 0f, COVER_WIDTH.toFloat(), COVER_HEIGHT.toFloat(), paint)

    return bitmap
}
