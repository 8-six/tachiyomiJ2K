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
) {
    /** The source's thumbnail, whatever the user picked. */
    val sourceModel: Any?
        get() = sourceCover(sourceId = key.sourceId, url = url)

    /** What Coil loads; null when there is nothing to show. */
    val model: Any?
        get() =
            customRevision?.let { revision -> CustomCover(key = key, revision = revision) }
                ?: sourceModel
}
