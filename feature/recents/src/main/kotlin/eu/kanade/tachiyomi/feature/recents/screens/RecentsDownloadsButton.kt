package eu.kanade.tachiyomi.feature.recents.screens

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import eu.kanade.tachiyomi.core.ui.components.TachiIconButton
import eu.kanade.tachiyomi.feature.recents.R

/** Test tag of the button that opens the download queue from the Recents tab. */
const val RECENTS_DOWNLOADS_TAG = "recents_downloads"

/** Opens the download queue, as J2K's Recents tab does. */
@Composable
internal fun RecentsDownloadsButton(onClick: () -> Unit) {
    TachiIconButton(
        icon = ImageVector.vectorResource(R.drawable.ic_file_download_24dp),
        contentDescription = stringResource(R.string.recents_download_queue),
        onClick = onClick,
        modifier = Modifier.testTag(RECENTS_DOWNLOADS_TAG),
    )
}
