package eu.kanade.tachiyomi.feature.manga.state

import androidx.compose.runtime.Immutable
import eu.kanade.tachiyomi.core.data.CoverChange
import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.core.ui.cover.CustomCover
import eu.kanade.tachiyomi.core.ui.cover.sourceCover

/**
 * The open edit dialog. [current] fills the fields, [source] gives what each field falls back to, and
 * [cover] is the pending cover change, saved only with the rest.
 */
@Immutable
data class WorkEditState(
    val key: WorkKey,
    val current: WorkEditFields,
    val source: WorkEditFields,
    val thumbnailUrl: String? = null,
    val kind: MediaKind = MediaKind.MANGA,
    /** The source's name, which with the tags tells the series type. */
    val sourceName: String? = null,
    val hasCustomCover: Boolean = false,
    val coverRevision: Long = 0L,
    val cover: CoverChange = CoverChange.Keep,
    /** The cover without the services' ones: the stored one, a picked picture or none. A swipe goes back to it. */
    val ownCover: CoverChange = CoverChange.Keep,
    val coverProblem: CoverProblem? = null,
    /** The picked picture while the user frames it; it is no cover yet. */
    val framing: CoverFile.Read? = null,
    /** Null until the trackers answered. */
    val lookup: EntryLookup? = null,
    /** The offered cover that was picked. */
    val pickedCoverUrl: String? = null,
    val isCoverLoading: Boolean = false,
    /** The offered cover that is being loaded. */
    val loadingCoverUrl: String? = null,
)

/** The cover part of the edit is not saved yet. */
val WorkEditState.isCoverChanged: Boolean
    get() = cover != CoverChange.Keep || isCoverLoading

private val WorkEditState.sourceThumbnail: Any?
    get() = sourceCover(sourceId = key.sourceId, url = thumbnailUrl)

/** The cover to be saved, or the one on its way. */
val WorkEditState.coverModel: Any?
    get() = loadingCoverUrl ?: modelOf(cover)

/** What the first cover shows: a picked file, the stored custom cover or the source thumbnail. */
val WorkEditState.ownCoverModel: Any?
    get() = modelOf(ownCover)

/** The service's cover that is shown, picked or on its way; null while the work's own one is. */
val WorkEditState.offeredCoverUrl: String?
    get() = loadingCoverUrl ?: pickedCoverUrl

private fun WorkEditState.modelOf(change: CoverChange): Any? =
    when (change) {
        is CoverChange.Replace -> {
            change.bytes
        }

        CoverChange.Remove -> {
            sourceThumbnail
        }

        CoverChange.Keep -> {
            if (hasCustomCover) CustomCover(key = key, revision = coverRevision) else sourceThumbnail
        }
    }

/** Reset is offered while there is a picked cover, one on its way or a stored custom one to drop. */
val WorkEditState.isCoverResettable: Boolean
    get() =
        when (cover) {
            is CoverChange.Replace -> true
            CoverChange.Keep -> hasCustomCover || loadingCoverUrl != null
            CoverChange.Remove -> loadingCoverUrl != null
        }
