package eu.kanade.tachiyomi.feature.browse.screens

import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalResources
import eu.kanade.tachiyomi.domain.browse.BrowseSource
import eu.kanade.tachiyomi.feature.browse.R
import eu.kanade.tachiyomi.feature.browse.state.BrowseEvent
import kotlinx.coroutines.launch
import eu.kanade.tachiyomi.core.ui.R as UiR

/** A swipe hides the source at once and offers to show it again, as J2K's `hideCatalogue` does. */
@Composable
internal fun rememberBrowseSourceHiding(
    host: SnackbarHostState,
    onEvent: (BrowseEvent) -> Unit,
): (BrowseSource) -> Unit {
    val scope = rememberCoroutineScope()
    val resources = LocalResources.current

    return remember(host, onEvent, resources) {
        { source ->
            onEvent(BrowseEvent.SourceHidden(source.id))
            scope.launch {
                host.currentSnackbarData?.dismiss()

                val result =
                    host.showSnackbar(
                        message = resources.getString(R.string.browse_source_hidden),
                        actionLabel = resources.getString(UiR.string.ui_undo),
                        duration = SnackbarDuration.Long,
                    )

                if (result == SnackbarResult.ActionPerformed) {
                    onEvent(BrowseEvent.SourceUnhidden(source.id))
                }
            }
        }
    }
}
