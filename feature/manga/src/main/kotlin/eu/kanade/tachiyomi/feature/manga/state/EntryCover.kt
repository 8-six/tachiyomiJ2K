package eu.kanade.tachiyomi.feature.manga.state

import androidx.compose.runtime.Immutable
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.core.ui.cover.CustomCover
import eu.kanade.tachiyomi.core.ui.cover.sourceCover

/** The cover the header shows: the user's own one when set, else the source's thumbnail. */
@Immutable
data class EntryCover(
    val key: WorkKey,
    val url: String? = null,
    /** Set when the user picked a cover; changes when they pick another, so the image cache reloads it. */
    val customRevision: Long? = null,
    /** Goes up when the user's refresh got the source's picture again, which may have changed at the same [url]. */
    val sourceRevision: Int = 0,
) {
    /** The source's thumbnail, whatever the user picked. */
    val sourceModel: Any?
        get() = sourceCover(sourceId = key.sourceId, url = url, revision = sourceRevision)

    /** What Coil loads; null when there is nothing to show. */
    val model: Any?
        get() =
            customRevision?.let { revision -> CustomCover(key = key, revision = revision) }
                ?: sourceModel
}
