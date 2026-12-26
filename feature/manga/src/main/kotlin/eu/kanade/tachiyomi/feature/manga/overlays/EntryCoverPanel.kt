package eu.kanade.tachiyomi.feature.manga.overlays

import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.LocalReduceMotion
import eu.kanade.tachiyomi.core.designsystem.theme.scaled
import eu.kanade.tachiyomi.core.ui.components.TachiHeadingText
import eu.kanade.tachiyomi.feature.manga.R
import eu.kanade.tachiyomi.feature.manga.components.ConnectedAction
import eu.kanade.tachiyomi.feature.manga.components.ConnectedActions
import eu.kanade.tachiyomi.feature.manga.components.CoverThumbnail
import eu.kanade.tachiyomi.feature.manga.components.FloatingPanelCorner
import eu.kanade.tachiyomi.feature.manga.components.FloatingPanelMaxWidth
import eu.kanade.tachiyomi.feature.manga.components.FloatingPanelPadding
import eu.kanade.tachiyomi.feature.manga.screens.message
import eu.kanade.tachiyomi.feature.manga.screens.shortCoverLabel
import eu.kanade.tachiyomi.feature.manga.state.EntryCoverEvent
import eu.kanade.tachiyomi.feature.manga.state.EntryCoverOffers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

const val ENTRY_COVER_STRIP_TAG = "entry_cover_strip"

/** Under the full cover: J2K's save, share and replace as one button group, and the trackers' covers to pick from. */
@Composable
internal fun EntryCoverPanel(
    model: Any,
    title: String,
    replacing: EntryCoverReplacing?,
    modifier: Modifier = Modifier,
) {
    val isReduced = LocalReduceMotion.current
    val offers = replacing?.offers ?: EntryCoverOffers()

    // The trackers are asked only once someone looks at the cover.
    SideEffect(Unit) { replacing?.run { onEvent(EntryCoverEvent.Opened) } }

    Surface(
        // A tap that misses a button must not close the cover behind it.
        modifier =
            modifier
                .widthIn(max = FloatingPanelMaxWidth)
                .fillMaxWidth()
                .pointerInput(Unit) { detectTapGestures {} },
        shape = RoundedCornerShape(FloatingPanelCorner),
        color = MaterialTheme.colorScheme.surfaceContainerHighest,
    ) {
        Column(modifier = Modifier.padding(vertical = scaled(FloatingPanelPadding))) {
            ConnectedActions(
                actions = coverActions(model = model, title = title, onReplace = replacing?.onReplace),
                modifier = Modifier.padding(horizontal = scaled(FloatingPanelPadding)),
            )

            offers.problem?.let { problem ->
                Text(
                    text = stringResource(problem.message),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.padding(start = scaled(16.dp), top = scaled(8.dp), end = scaled(16.dp)),
                )
            }

            AnimatedVisibility(
                visible = offers.covers.isNotEmpty(),
                enter = if (isReduced) EnterTransition.None else expandVertically() + fadeIn(),
            ) {
                if (replacing != null) CoverStrip(replacing)
            }
        }
    }
}

@Composable
private fun CoverStrip(replacing: EntryCoverReplacing) {
    val offers = replacing.offers

    Column(
        modifier = Modifier.padding(top = scaled(8.dp)),
        verticalArrangement = Arrangement.spacedBy(scaled(6.dp)),
    ) {
        TachiHeadingText(
            text = stringResource(R.string.entry_edit_cover_gallery),
            modifier = Modifier.padding(horizontal = scaled(16.dp)),
        )

        LazyRow(
            modifier = Modifier.fillMaxWidth().testTag(ENTRY_COVER_STRIP_TAG),
            contentPadding = PaddingValues(horizontal = scaled(16.dp)),
            horizontalArrangement = Arrangement.spacedBy(scaled(8.dp)),
        ) {
            item(key = "source") {
                CoverThumbnail(
                    model = replacing.sourceModel,
                    label = stringResource(R.string.entry_cover_original),
                    isSelected = replacing.isSourceShown,
                    isLoading = false,
                    onClick = { replacing.onEvent(EntryCoverEvent.Restored) },
                )
            }

            items(offers.covers, key = { cover -> cover.url }) { cover ->
                CoverThumbnail(
                    model = cover.url,
                    label = shortCoverLabel(cover),
                    isSelected = offers.pickedUrl == cover.url,
                    isLoading = offers.loadingUrl == cover.url,
                    onClick = { replacing.onEvent(EntryCoverEvent.Picked(cover.url)) },
                )
            }
        }
    }
}

// The result shows as a toast, since the cover hides the snackbar.
@Composable
private fun coverActions(
    model: Any,
    title: String,
    onReplace: (() -> Unit)?,
): List<ConnectedAction> {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val saved = stringResource(R.string.entry_cover_saved)
    val failed = stringResource(R.string.entry_cover_save_failed)
    val save =
        ConnectedAction(
            icon = painterResource(R.drawable.ic_file_download_24dp),
            label = stringResource(R.string.entry_cover_save),
            onClick = {
                scope.launch {
                    // Closing the viewer must not stop a save the user asked for.
                    val isSaved =
                        withContext(NonCancellable) {
                            EntryCoverExport.save(context = context, model = model, title = title)
                        }

                    Toast.makeText(context, if (isSaved) saved else failed, Toast.LENGTH_SHORT).show()
                }
            },
        )
    val share =
        ConnectedAction(
            icon = rememberVectorPainter(Icons.Filled.Share),
            label = stringResource(R.string.entry_cover_share),
            onClick = {
                scope.launch {
                    if (!EntryCoverExport.share(context = context, model = model, title = title)) {
                        Toast.makeText(context, failed, Toast.LENGTH_SHORT).show()
                    }
                }
            },
        )
    val replace =
        onReplace?.let { onClick ->
            ConnectedAction(
                icon = painterResource(R.drawable.ic_add_photo_24dp),
                label = stringResource(R.string.entry_cover_replace),
                onClick = onClick,
            )
        }

    return listOfNotNull(save, share, replace)
}
