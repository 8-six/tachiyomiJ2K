package eu.kanade.tachiyomi.feature.manga.state

import eu.kanade.tachiyomi.core.data.WorkCustomInfo
import eu.kanade.tachiyomi.core.data.WorkMetadata
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.core.ui.markup.MarkupParser
import eu.kanade.tachiyomi.domain.library.PublicationStatus

internal const val LOCAL_SOURCE_ID = 0L

/** What the header needs beside the stored metadata: the user's edits, the source and the settings. */
internal data class HeaderInputs(
    val custom: WorkCustomInfo?,
    /** Set when the user picked a cover; read apart from [custom] so each reload skips the picture's bytes. */
    val coverRevision: Long?,
    val sourceName: String?,
    val hasCategories: Boolean,
    val isCoverThemed: Boolean,
    val isShowingImages: Boolean,
    val isLocalEpub: Boolean = false,
    val sourceCoverRevision: Int = 0,
)

/** J2K's header with the user's edits over the source's values, as its `Manga` getters apply custom info. */
internal fun buildHeader(
    key: WorkKey,
    metadata: WorkMetadata,
    inputs: HeaderInputs,
): EntryHeader {
    val custom = inputs.custom
    val author = (custom?.author ?: metadata.author)?.run { trim().takeIf(String::isNotEmpty) }
    val artist = (custom?.artist ?: metadata.artist)?.run { trim().takeIf(String::isNotEmpty) }
    val status = custom?.status ?: metadata.status

    return EntryHeader(
        cover =
            EntryCover(
                key = key,
                url = metadata.thumbnailUrl,
                customRevision = inputs.coverRevision,
                sourceRevision = inputs.sourceCoverRevision,
            ),
        author = listOfNotNull(author, artist).distinct().joinToString(", ").ifEmpty { null },
        status = PublicationStatus.entries.getOrNull(status) ?: PublicationStatus.UNKNOWN,
        sourceName = inputs.sourceName,
        genres = (custom?.genres ?: metadata.genres).mapNotNull { genre -> genre.trim().ifEmpty { null } }.distinct(),
        description =
            MarkupParser
                .parse(raw = custom?.description ?: metadata.description, withImages = inputs.isShowingImages),
        isLocal = key.sourceId == LOCAL_SOURCE_ID,
        isSourceMissing = inputs.sourceName == null && key.sourceId != LOCAL_SOURCE_ID,
        isLocalEpub = key.sourceId == LOCAL_SOURCE_ID && inputs.isLocalEpub,
        hasCategories = inputs.hasCategories,
        isCoverThemed = inputs.isCoverThemed,
    )
}
