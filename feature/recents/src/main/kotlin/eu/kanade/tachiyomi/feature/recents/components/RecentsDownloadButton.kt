package eu.kanade.tachiyomi.feature.recents.components

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTokens
import eu.kanade.tachiyomi.core.ui.components.TachiDropdownMenu
import eu.kanade.tachiyomi.core.ui.components.TachiIconButton
import eu.kanade.tachiyomi.core.ui.components.TachiMenuItem
import eu.kanade.tachiyomi.core.ui.components.TachiProgressRing
import eu.kanade.tachiyomi.core.ui.components.TachiTooltip
import eu.kanade.tachiyomi.feature.recents.R
import eu.kanade.tachiyomi.feature.recents.state.RecentsChapterDownload
import eu.kanade.tachiyomi.feature.recents.state.RecentsDownloadAction
import eu.kanade.tachiyomi.feature.recents.state.RecentsDownloadStatus
import kotlin.math.roundToInt

private val IndicatorSize = 22.dp
private val ArrowSize = 14.dp
private val RingWidth = 2.dp
private const val PERCENT = 100

/**
 * J2K's chapter download button (`DownloadButton`) in Material 3: an arrow to download, a ring while the chapter
 * waits or downloads, a check once it is on the device and a warning after a failure. Downloading and retrying
 * happen on tap; the other states open J2K's small menu first, so nothing is cancelled or deleted by a stray tap.
 */
@Composable
internal fun RecentsDownloadButton(
    download: RecentsChapterDownload,
    onAction: (RecentsDownloadAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    var isMenuShown by remember { mutableStateOf(false) }
    val description = downloadDescription(download)

    Box(modifier = modifier) {
        TachiTooltip(label = description) {
            TachiIconButton(
                onClick = {
                    val action = download.tapAction

                    if (action == null) isMenuShown = true else onAction(action)
                },
                modifier = Modifier.size(TachiTokens.TouchTarget).semantics { contentDescription = description },
            ) {
                DownloadIndicator(download = download)
            }
        }

        TachiDropdownMenu(expanded = isMenuShown, onDismissRequest = { isMenuShown = false }) {
            download.menuActions.forEach { action ->
                TachiMenuItem(
                    text = { Text(text = stringResource(action.labelRes())) },
                    onClick = {
                        isMenuShown = false
                        onAction(action)
                    },
                )
            }
        }
    }
}

@Composable
private fun DownloadIndicator(download: RecentsChapterDownload) {
    val colors = MaterialTheme.colorScheme

    when (download.status) {
        RecentsDownloadStatus.NOT_DOWNLOADED -> {
            Box(
                modifier = Modifier.size(IndicatorSize).border(width = RingWidth, color = colors.outline, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                DownloadArrow(tint = colors.onSurfaceVariant)
            }
        }

        RecentsDownloadStatus.QUEUED -> {
            Box(contentAlignment = Alignment.Center) {
                TachiProgressRing(
                    modifier = Modifier.size(IndicatorSize),
                    color = colors.outline,
                    strokeWidth = RingWidth,
                )
                DownloadArrow(tint = colors.onSurfaceVariant)
            }
        }

        RecentsDownloadStatus.DOWNLOADING -> {
            Box(contentAlignment = Alignment.Center) {
                DownloadingRing(progress = download.progress)
                DownloadArrow(tint = colors.primary)
            }
        }

        RecentsDownloadStatus.DOWNLOADED -> {
            Icon(
                imageVector = Icons.Default.CheckCircle,
                contentDescription = null,
                tint = colors.primary,
                modifier = Modifier.size(TachiTokens.Icon),
            )
        }

        RecentsDownloadStatus.ERROR -> {
            Icon(
                imageVector = Icons.Default.Warning,
                contentDescription = null,
                tint = colors.error,
                modifier = Modifier.size(TachiTokens.Icon),
            )
        }
    }
}

// The first pages can take a while to report a size, so no progress yet spins instead of showing an empty ring.
@Composable
private fun DownloadingRing(progress: Float) {
    if (progress > 0f) {
        TachiProgressRing(
            progress = { progress },
            modifier = Modifier.size(IndicatorSize),
            color = MaterialTheme.colorScheme.primary,
            strokeWidth = RingWidth,
            trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
        )
    } else {
        TachiProgressRing(
            modifier = Modifier.size(IndicatorSize),
            color = MaterialTheme.colorScheme.primary,
            strokeWidth = RingWidth,
        )
    }
}

@Composable
private fun DownloadArrow(tint: Color) {
    Icon(
        imageVector = ImageVector.vectorResource(R.drawable.ic_arrow_downward_24dp),
        contentDescription = null,
        tint = tint,
        modifier = Modifier.size(ArrowSize),
    )
}

@Composable
@ReadOnlyComposable
private fun downloadDescription(download: RecentsChapterDownload): String =
    when (download.status) {
        RecentsDownloadStatus.NOT_DOWNLOADED -> {
            stringResource(R.string.recents_download)
        }

        RecentsDownloadStatus.QUEUED -> {
            stringResource(R.string.recents_download_queued)
        }

        RecentsDownloadStatus.DOWNLOADING -> {
            stringResource(R.string.recents_download_progress, (download.progress * PERCENT).roundToInt())
        }

        RecentsDownloadStatus.DOWNLOADED -> {
            stringResource(R.string.recents_downloaded)
        }

        RecentsDownloadStatus.ERROR -> {
            stringResource(R.string.recents_download_failed)
        }
    }

private fun RecentsDownloadAction.labelRes(): Int =
    when (this) {
        RecentsDownloadAction.DOWNLOAD -> R.string.recents_download
        RecentsDownloadAction.START_NOW -> R.string.recents_download_start_now
        RecentsDownloadAction.CANCEL -> R.string.recents_cancel
        RecentsDownloadAction.DELETE -> R.string.recents_delete
        RecentsDownloadAction.RETRY -> R.string.recents_download
    }
