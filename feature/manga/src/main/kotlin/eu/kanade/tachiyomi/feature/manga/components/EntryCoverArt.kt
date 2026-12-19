package eu.kanade.tachiyomi.feature.manga.components

import android.graphics.Bitmap
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import coil3.compose.AsyncImage
import coil3.compose.LocalPlatformContext
import coil3.request.ImageRequest
import coil3.request.allowHardware
import coil3.toBitmap
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTokens
import eu.kanade.tachiyomi.core.ui.cover.CoverPalette
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import eu.kanade.tachiyomi.core.ui.R as UiR

/**
 * The cover picture over a placeholder. With [onAccent] set the picture loads as a software bitmap so its color can
 * be read, as J2K reads the cover's palette for `theme_manga_details`.
 */
@Composable
internal fun EntryCoverArt(
    model: Any?,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop,
    onAccent: ((Int?) -> Unit)? = null,
    isBackdrop: Boolean = false,
) {
    val context = LocalPlatformContext.current
    val scope = rememberCoroutineScope()
    val report by rememberUpdatedState(onAccent)
    val isReadingAccent = onAccent != null
    val request =
        remember(context, model, isReadingAccent, isBackdrop) {
            ImageRequest
                .Builder(context)
                .data(model)
                .allowHardware(!isReadingAccent)
                .apply { if (isBackdrop) size(BACKDROP_PIXELS, BACKDROP_PIXELS) }
                .build()
        }

    Box(modifier = modifier.background(MaterialTheme.colorScheme.surfaceContainerHigh)) {
        Icon(
            painter = painterResource(UiR.drawable.ic_book_24dp),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.align(Alignment.Center).size(TachiTokens.Icon),
        )

        if (model != null) {
            AsyncImage(
                model = request,
                contentDescription = null,
                contentScale = contentScale,
                modifier = Modifier.fillMaxSize(),
                onSuccess = { success ->
                    report?.let { callback ->
                        val bitmap = success.result.image.toBitmap()

                        scope.launch { callback(accentOf(bitmap)) }
                    }
                },
            )
        }
    }
}

// A composable has no injected dispatcher; the palette scales the whole bitmap, which must stay off the main thread.
@Suppress("InjectDispatcher")
private suspend fun accentOf(bitmap: Bitmap): Int? = withContext(Dispatchers.Default) { CoverPalette.accentOf(bitmap) }

// A backdrop is a blur of the cover, so a tiny decode scaled up is enough and costs no blur pass on the render thread.
private const val BACKDROP_PIXELS = 48
