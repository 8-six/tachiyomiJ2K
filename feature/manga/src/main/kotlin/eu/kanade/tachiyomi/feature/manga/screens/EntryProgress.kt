package eu.kanade.tachiyomi.feature.manga.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import eu.kanade.tachiyomi.core.designsystem.theme.tachiFoldExit
import eu.kanade.tachiyomi.core.designsystem.theme.tachiUnfoldEnter
import eu.kanade.tachiyomi.core.ui.components.TachiLinearProgress
import eu.kanade.tachiyomi.feature.manga.R
import eu.kanade.tachiyomi.feature.manga.state.EntryUiState

// An EPUB export and the trackers take their time; an indeterminate bar under the toolbar runs until the snackbar.
@Composable
internal fun EntryProgress(
    state: EntryUiState,
    modifier: Modifier = Modifier,
) {
    val label =
        stringResource(if (state.isExportingEpub) R.string.entry_epub_exporting else R.string.entry_asking_trackers)

    AnimatedVisibility(
        visible = state.isExportingEpub || state.isAskingTrackers,
        modifier = modifier,
        enter = tachiUnfoldEnter(),
        exit = tachiFoldExit(),
    ) {
        TachiLinearProgress(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .semantics { contentDescription = label },
        )
    }
}
