package eu.kanade.tachiyomi.feature.browse.components

import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalResources
import eu.kanade.tachiyomi.feature.browse.R
import eu.kanade.tachiyomi.feature.browse.state.SourceNotice
import eu.kanade.tachiyomi.core.ui.R as UiR

/**
 * Shows [notice] in [snackbar]; a removal offers J2K's Undo. [onShow] comes once it is gone: the caller then drops the
 * notice, which ends this effect and would take the snackbar with it. A new [removals] count shows the message again.
 */
@Composable
internal fun SourceNoticeEffect(
    notice: SourceNotice,
    snackbar: SnackbarHostState,
    onShow: () -> Unit,
    onUndo: () -> Unit,
    removals: Int = 0,
) {
    val resources = LocalResources.current
    val latestOnShow by rememberUpdatedState(onShow)
    val latestOnUndo by rememberUpdatedState(onUndo)

    LaunchedEffect(notice, removals) {
        val message =
            when (notice) {
                SourceNotice.ADDED -> R.string.source_added
                SourceNotice.REMOVED -> R.string.source_removed
                SourceNotice.CATEGORIES_SET -> R.string.source_categories_set
                SourceNotice.SOME_FILTERS_NOT_APPLIED -> R.string.source_some_filters
                SourceNotice.NO_FILTERS_APPLIED -> R.string.source_no_filters
            }

        val action = resources.getString(UiR.string.ui_undo).takeIf { notice == SourceNotice.REMOVED }
        val result =
            snackbar.showSnackbar(
                message = resources.getString(message),
                actionLabel = action,
                duration = SnackbarDuration.Short,
            )

        if (result == SnackbarResult.ActionPerformed) latestOnUndo()

        latestOnShow()
    }
}
