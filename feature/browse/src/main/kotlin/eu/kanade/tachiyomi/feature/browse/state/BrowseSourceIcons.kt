package eu.kanade.tachiyomi.feature.browse.state

import kotlinx.coroutines.flow.Flow

/** Icon URLs by source id. A source without one shows the first letter of its name. */
interface BrowseSourceIcons {
    val icons: Flow<Map<Long, String>>
}
