package eu.kanade.tachiyomi.feature.manga.overlays

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.onLongClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil3.compose.AsyncImage
import eu.kanade.tachiyomi.core.ui.components.ImageZoom
import eu.kanade.tachiyomi.core.ui.components.TachiIconButton
import eu.kanade.tachiyomi.core.ui.components.zoomable
import eu.kanade.tachiyomi.feature.manga.R
import eu.kanade.tachiyomi.feature.manga.components.CoverMenu
import eu.kanade.tachiyomi.feature.manga.components.EntryCoverActions
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

const val ENTRY_COVER_VIEWER_TAG = "entry_cover_viewer"

private const val SCRIM_ALPHA = 0.92f

private const val PERCENT = 100

/** J2K's tap on the cover: the whole cover over a dark scrim; a tap anywhere, back or the close button leaves. */
@Composable
internal fun EntryCoverViewer(
    model: Any,
    title: String,
    onDismiss: () -> Unit,
    /** Picks another picture for the cover; null for a work outside the library. */
    onReplace: (() -> Unit)? = null,
    actions: EntryCoverActions = EntryCoverActions(),
) {
    // As J2K's full cover, it zooms; a single tap on it still closes.
    val zoom = remember(model) { mutableStateOf(ImageZoom()) }
    val zoomLabel = stringResource(R.string.entry_cover_zoom_level, (zoom.value.scale * PERCENT).toInt())

    var isMenuOpen by remember { mutableStateOf(false) }
    val optionsLabel = stringResource(R.string.entry_cover_options)

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Box(
            modifier =
                Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = SCRIM_ALPHA))
                    .testTag(ENTRY_COVER_VIEWER_TAG)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onDismiss,
                    ),
        ) {
            AsyncImage(
                model = model,
                contentDescription = stringResource(R.string.entry_cover_of, title),
                contentScale = ContentScale.Fit,
                modifier =
                    Modifier
                        .fillMaxSize()
                        .safeDrawingPadding()
                        .padding(16.dp)
                        .zoomable(zoom = zoom, onTap = onDismiss, onLongPress = { isMenuOpen = true })
                        .semantics {
                            stateDescription = zoomLabel
                            onLongClick(label = optionsLabel) {
                                isMenuOpen = true
                                true
                            }
                        },
            )

            // J2K's long press on the full cover: copy, and paste for a library work.
            Box(modifier = Modifier.align(Alignment.Center)) {
                CoverMenu(isOpen = isMenuOpen, actions = actions, onDismiss = { isMenuOpen = false })
            }

            CoverActions(
                model = model,
                title = title,
                onReplace = onReplace,
                modifier = Modifier.align(Alignment.BottomCenter).safeDrawingPadding().padding(16.dp),
            )

            TachiIconButton(
                icon = Icons.Filled.Close,
                contentDescription = stringResource(R.string.entry_close),
                onClick = onDismiss,
                modifier =
                    Modifier
                        .align(Alignment.TopEnd)
                        .safeDrawingPadding()
                        .padding(8.dp),
            )
        }
    }
}

// J2K's full cover offers save, share and replace; the result shows as a toast since the dialog covers the snackbar.
@Composable
private fun CoverActions(
    model: Any,
    title: String,
    onReplace: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val saved = stringResource(R.string.entry_cover_saved)
    val failed = stringResource(R.string.entry_cover_save_failed)

    FlowRow(modifier = modifier, horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)) {
        FilledTonalButton(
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
        ) {
            Icon(painter = painterResource(R.drawable.ic_file_download_24dp), contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text(stringResource(R.string.entry_cover_save))
        }

        FilledTonalButton(
            onClick = {
                scope.launch {
                    if (!EntryCoverExport.share(context = context, model = model, title = title)) {
                        Toast.makeText(context, failed, Toast.LENGTH_SHORT).show()
                    }
                }
            },
        ) {
            Icon(imageVector = Icons.Filled.Share, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text(stringResource(R.string.entry_cover_share))
        }

        onReplace?.let { replace ->
            FilledTonalButton(onClick = replace) {
                Icon(painter = painterResource(R.drawable.ic_add_photo_24dp), contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.entry_cover_replace))
            }
        }
    }
}
