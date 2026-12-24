package eu.kanade.tachiyomi.feature.manga.components

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import coil3.compose.AsyncImage
import coil3.compose.LocalPlatformContext
import coil3.compose.asPainter
import coil3.request.ImageRequest
import coil3.request.allowHardware
import coil3.toBitmap
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTokens
import eu.kanade.tachiyomi.core.ui.cover.CoverPalette
import eu.kanade.tachiyomi.core.ui.cover.coverCacheKey
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import eu.kanade.tachiyomi.core.ui.R as UiR

/**
 * The cover picture over a placeholder. With [onAccent] set the picture loads as a software bitmap so its color can
 * be read, as J2K reads the cover's palette for `theme_manga_details`.
 */
@Suppress("LongParameterList") // How the one picture is shown and read.
@Composable
internal fun EntryCoverArt(
    model: Any?,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop,
    onAccent: ((Int?) -> Unit)? = null,
    isBackdrop: Boolean = false,
    /** A cover whose color may be read, now or once the setting is known: it loads as a readable bitmap. */
    isAccentSource: Boolean = false,
    /** The work on the page: a picture of one is never kept for another. */
    work: Any? = null,
) {
    val context = LocalPlatformContext.current
    val report by rememberUpdatedState(onAccent)
    val isReadingAccent = onAccent != null
    // Coil does not load again when only the bitmap's kind changes, so the picture is kept and read when asked.
    var picture by remember(model) { mutableStateOf<coil3.Image?>(null) }
    // Outlives a change of model, so a picture on screen is not traded for the placeholder while the next one loads.
    // A work left without a cover forgets it.
    var lastShown by remember(key1 = work, key2 = model == null) { mutableStateOf<coil3.Image?>(null) }
    val request =
        remember(context, model, isAccentSource, isBackdrop) {
            ImageRequest
                .Builder(context)
                .data(model)
                .allowHardware(!isAccentSource)
                .cachedAs(model = model, isBackdrop = isBackdrop)
                .build()
        }

    LaunchedEffect(picture, isReadingAccent) {
        val shown = picture

        if (isReadingAccent && shown != null) {
            val accent = accentOf(shown.toBitmap())

            report?.invoke(accent)
        }
    }

    Box(modifier = modifier.background(MaterialTheme.colorScheme.surfaceContainerHigh)) {
        Icon(
            painter = painterResource(UiR.drawable.ic_book_24dp),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.align(Alignment.Center).size(TachiTokens.Icon),
        )

        // Under the next picture until that one draws, and for good when it fails.
        val kept = lastShown

        if (kept != null && picture == null) {
            Image(
                painter = remember(key1 = kept, key2 = context) { kept.asPainter(context) },
                contentDescription = null,
                contentScale = contentScale,
                modifier = Modifier.fillMaxSize(),
            )
        }

        if (model != null) {
            AsyncImage(
                model = request,
                contentDescription = null,
                contentScale = contentScale,
                modifier = Modifier.fillMaxSize(),
                onSuccess = { success ->
                    picture = success.result.image
                    lastShown = success.result.image
                },
            )
        }
    }
}

// The backdrop's small decode must not take the place of the cover's picture in the cache.
private fun ImageRequest.Builder.cachedAs(
    model: Any?,
    isBackdrop: Boolean,
): ImageRequest.Builder =
    if (isBackdrop) {
        size(BACKDROP_PIXELS, BACKDROP_PIXELS)
    } else {
        memoryCacheKey(coverCacheKey(model)).placeholderMemoryCacheKey(coverCacheKey(model))
    }

// A composable has no injected dispatcher; the palette scales the whole bitmap, which must stay off the main thread.
@Suppress("InjectDispatcher")
private suspend fun accentOf(bitmap: Bitmap): Int? = withContext(Dispatchers.Default) { CoverPalette.accentOf(bitmap) }

// The backdrop sits under a blur, so a small decode looks the same and costs less memory and time.
private const val BACKDROP_PIXELS = 200
