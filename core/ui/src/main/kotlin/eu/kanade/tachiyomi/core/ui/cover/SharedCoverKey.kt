package eu.kanade.tachiyomi.core.ui.cover

import eu.kanade.tachiyomi.core.domain.WorkKey

/**
 * One cover on screen: the work and the place it shows in. The details page opened from a tile carries the tile's
 * [origin], so only that tile and the page share it, even while another tile shows the same work.
 */
data class SharedCoverKey(
    val work: WorkKey,
    val origin: String,
)
