package eu.kanade.tachiyomi.core.ui.cover

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import coil3.compose.LocalPlatformContext
import coil3.compose.SubcomposeAsyncImage
import coil3.compose.SubcomposeAsyncImageContent
import coil3.request.ImageRequest
import coil3.request.crossfade
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTokens
import eu.kanade.tachiyomi.core.ui.R

private const val DEFAULT_CROSSFADE_MILLIS = 150

internal const val COVER_ERROR_TAG = "cover_error"

internal const val COVER_SUCCESS_TAG = "cover_success"

// Image options mirror Coil crop, crossfade and shape configuration.
@Suppress("LongParameterList")
@Composable
fun CoverImage(
    model: Any?,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop,
    crossfadeMillis: Int = DEFAULT_CROSSFADE_MILLIS,
    shape: Shape = MaterialTheme.shapes.medium,
    onLoad: () -> Unit = {},
) {
    val context = LocalPlatformContext.current
    // Previews and screenshots draw the final cover at once; Coil's crossfade runs on the wall clock.
    val fadeMillis = if (LocalInspectionMode.current) 0 else crossfadeMillis
    val request =
        remember(key1 = context, key2 = model, key3 = fadeMillis) {
            if (model is ImageRequest) {
                model
            } else {
                ImageRequest
                    .Builder(context)
                    .data(model)
                    .memoryCacheKey(coverCacheKey(model))
                    .placeholderMemoryCacheKey(coverCacheKey(model))
                    .crossfade(fadeMillis)
                    .build()
            }
        }

    val semanticsModifier =
        if (contentDescription != null) {
            Modifier.semantics {
                this.contentDescription = contentDescription
                role = Role.Image
            }
        } else {
            Modifier
        }

    SubcomposeAsyncImage(
        model = request,
        contentDescription = null,
        modifier = modifier.clip(shape).then(semanticsModifier),
        contentScale = contentScale,
        onSuccess = { onLoad() },
        loading = { state ->
            // A picture kept in memory shows while the request runs.
            if (state.painter != null) {
                SubcomposeAsyncImageContent(modifier = Modifier.fillMaxSize())
            } else {
                CoverLoadingPlaceholder()
            }
        },
        success = {
            SubcomposeAsyncImageContent(
                modifier = Modifier.fillMaxSize().testTag(COVER_SUCCESS_TAG),
                contentDescription = null,
            )
        },
        error = { CoverErrorPlaceholder() },
    )
}

@Composable
private fun CoverLoadingPlaceholder() {
    Box(
        modifier =
            Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.surfaceContainerHighest),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_book_24dp),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(TachiTokens.Icon),
        )
    }
}

// Most works that reach this have no cover file, so it stays as quiet as the loading one.
@Composable
private fun CoverErrorPlaceholder() {
    Box(
        modifier =
            Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                .testTag(COVER_ERROR_TAG),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_book_24dp),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(TachiTokens.Icon),
        )
    }
}
