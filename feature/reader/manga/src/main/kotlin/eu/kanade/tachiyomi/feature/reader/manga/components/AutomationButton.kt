package eu.kanade.tachiyomi.feature.reader.manga.components

import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import eu.kanade.tachiyomi.core.ui.components.TachiIconButton
import eu.kanade.tachiyomi.core.ui.components.TachiTooltip
import eu.kanade.tachiyomi.feature.reader.manga.R
import eu.kanade.tachiyomi.feature.reader.manga.state.MangaReaderEvent
import eu.kanade.tachiyomi.feature.reader.manga.state.MangaReaderUiState

const val MANGA_READER_AUTOMATION_TAG = "manga_reader_automation"

/** J2K's auto-scroll toolbar action: starts hands-free reading on a loaded chapter, or stops it. */
@Composable
internal fun AutomationButton(
    state: MangaReaderUiState,
    onEvent: (MangaReaderEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val isRunning = state.isAutomationRunning
    val isReady = !state.isLoading && state.error == null && state.pages.isNotEmpty()
    val label =
        stringResource(if (isRunning) R.string.manga_reader_automation_stop else R.string.manga_reader_automation_start)

    TachiTooltip(label = label, modifier = modifier) {
        TachiIconButton(
            onClick = { onEvent(MangaReaderEvent.AutomationToggled) },
            modifier = Modifier.testTag(MANGA_READER_AUTOMATION_TAG),
            enabled = isRunning || isReady,
        ) {
            Icon(
                painter = painterResource(if (isRunning) R.drawable.ic_pause_24dp else R.drawable.ic_play_arrow_24dp),
                contentDescription = label,
            )
        }
    }
}
