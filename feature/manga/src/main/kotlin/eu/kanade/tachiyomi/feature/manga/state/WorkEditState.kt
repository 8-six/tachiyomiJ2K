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
    val coverProblem: CoverProblem? = null,
    /** The picked picture while the user frames it; it is no cover yet. */
    val framing: CoverFile.Read? = null,
    /** Null until the trackers answered. */
    val lookup: EntryLookup? = null,
    /** The offered cover that was picked, outlined in the row. */
    val pickedCoverUrl: String? = null,
    val isCoverLoading: Boolean = false,
    /** The offered cover that is being loaded, marked in the row. */
    val loadingCoverUrl: String? = null,
)

/** The cover part of the edit is not saved yet. */
val WorkEditState.isCoverChanged: Boolean
    get() = cover != CoverChange.Keep || isCoverLoading

private val WorkEditState.sourceThumbnail: Any?
    get() = sourceCover(sourceId = key.sourceId, url = thumbnailUrl)

/** What the dialog's cover shows: a picked file, the stored custom cover or the source thumbnail. */
val WorkEditState.coverModel: Any?
    get() =
        when (val change = cover) {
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

/** Reset is offered while there is a picked file or a stored custom cover to drop. */
val WorkEditState.isCoverResettable: Boolean
    get() =
        when (cover) {
            is CoverChange.Replace -> true
            CoverChange.Keep -> hasCustomCover
            CoverChange.Remove -> false
        }
