package eu.kanade.tachiyomi.feature.downloads.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import eu.kanade.tachiyomi.core.ui.components.TachiIconButton
import eu.kanade.tachiyomi.core.ui.components.TachiTopBar
import eu.kanade.tachiyomi.feature.downloads.R
import eu.kanade.tachiyomi.feature.downloads.state.DownloadsEvent
import eu.kanade.tachiyomi.feature.downloads.state.DownloadsUiState
import eu.kanade.tachiyomi.core.ui.R as UiR

const val DOWNLOADS_STORAGE_TAG = "downloads_storage_action"
const val DOWNLOADS_MORE_TAG = "downloads_more_action"

/** Back, storage and J2K's queue menu: reorder, clear completed and cancel all. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun DownloadsTopBar(
    state: DownloadsUiState,
    onEvent: (DownloadsEvent) -> Unit,
    onBack: () -> Unit,
    onStorageClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val menu = DownloadsMenuEntry.forState(state)

    TachiTopBar(
        title = stringResource(R.string.downloads_title),
        navigationIcon = {
            TachiIconButton(
                icon = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = stringResource(UiR.string.ui_back),
                onClick = onBack,
            )
        },
        actions = {
            TachiIconButton(
                icon = ImageVector.vectorResource(R.drawable.ic_sd_storage_24dp),
                contentDescription = stringResource(R.string.downloads_storage),
                onClick = onStorageClick,
                modifier = Modifier.testTag(DOWNLOADS_STORAGE_TAG),
            )

            if (menu.isNotEmpty()) {
                DownloadOverflowMenu(
                    count = menu.size,
                    label = { index -> menu[index].label },
                    contentDescription = stringResource(UiR.string.ui_more_options),
                    onSelect = { index -> menu[index].event?.let(onEvent) },
                    modifier = Modifier.testTag(DOWNLOADS_MORE_TAG),
                    isHeading = { index -> menu[index].event == null },
                )
            }
        },
        modifier = modifier,
    )
}
