package eu.kanade.tachiyomi.feature.browse.screens

import androidx.compose.runtime.Stable
import eu.kanade.tachiyomi.domain.browse.BrowseSource
import eu.kanade.tachiyomi.feature.browse.state.BrowseEvent

/**
 * What a source row can ask for: opening goes to the app, pins and hiding go to the ViewModel. [onSettings] is null
 * when the app has no settings screen for sources.
 */
@Stable
internal data class BrowseListActions(
    val onEvent: (BrowseEvent) -> Unit,
    val onOpen: (source: BrowseSource, isLatest: Boolean) -> Unit,
    val onHide: (BrowseSource) -> Unit,
    /** Opens the site of a source that failed. */
    val onWebView: (source: BrowseSource, url: String) -> Unit,
    val onSettings: ((BrowseSource) -> Unit)? = null,
    /** Takes what is typed to the search across all sources. */
    val onGlobalSearch: ((String) -> Unit)? = null,
)
