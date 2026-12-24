package eu.kanade.tachiyomi.feature.manga.state

import androidx.compose.runtime.Immutable
import eu.kanade.tachiyomi.core.domain.WorkKey

/** What the screen that opened the work already showed of it, so the details' first frame has its cover and title. */
@Immutable
data class EntryPreview(
    val title: String,
    val coverUrl: String? = null,
    /** Set when the work has a custom cover, as [EntryCover.customRevision]. */
    val customCoverRevision: Long? = null,
    val isFavorite: Boolean = false,
)

/** The state before the stored work is read. The source comes with [key], so the buttons it decides show at once. */
internal fun openingState(
    key: WorkKey,
    preview: EntryPreview?,
    isCoverThemed: Boolean = false,
    accents: CoverAccents? = null,
): EntryUiState {
    val cover =
        preview?.let { shown ->
            EntryCover(key = key, url = shown.coverUrl, customRevision = shown.customCoverRevision)
        }

    return EntryUiState(
        title = preview?.title.orEmpty(),
        isFavorite = preview?.isFavorite == true,
        header =
            EntryHeader(
                cover = cover,
                isCoverThemed = isCoverThemed,
                isLocal = key.sourceId == LOCAL_SOURCE_ID,
            ),
        coverAccent = cover?.let { shown -> accents?.get(shown) },
    )
}
