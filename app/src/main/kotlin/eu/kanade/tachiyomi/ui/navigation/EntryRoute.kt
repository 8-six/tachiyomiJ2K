package eu.kanade.tachiyomi.ui.navigation

import androidx.navigation3.runtime.NavKey
import eu.kanade.tachiyomi.core.data.recents.RecentsWork
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.domain.catalog.CatalogEntry
import eu.kanade.tachiyomi.domain.library.LibraryEntry
import eu.kanade.tachiyomi.feature.manga.state.EntryPreview
import kotlinx.serialization.Serializable

/**
 * The details of a work. [title], [coverUrl] and the rest are what the opening screen already showed, for the page's
 * first frame; two routes to one work are the same page whatever they carry, see [isFor].
 */
@Serializable
data class EntryRoute(
    val sourceId: Long,
    val path: String,
    val title: String? = null,
    val coverUrl: String? = null,
    val customCoverRevision: Long? = null,
    val isFavorite: Boolean = false,
    /** Where the tapped cover was, which the header's cover moves from and back to. */
    val coverOrigin: String? = null,
) : NavKey

internal fun EntryRoute.key(): WorkKey = WorkKey(sourceId = sourceId, path = path)

internal fun NavKey.isFor(work: WorkKey): Boolean = this is EntryRoute && key() == work

internal fun EntryRoute.preview(): EntryPreview? =
    title?.let { shown ->
        EntryPreview(
            title = shown,
            coverUrl = coverUrl,
            customCoverRevision = customCoverRevision,
            isFavorite = isFavorite,
        )
    }

/** The route to [key], with what [entry] shows of it when the opening screen still has it. */
internal fun entryRoute(
    key: WorkKey,
    entry: LibraryEntry?,
    coverOrigin: String? = null,
): EntryRoute {
    val cover = entry?.run { details.cover }

    return EntryRoute(
        sourceId = key.sourceId,
        path = key.path,
        title = entry?.run { work.title },
        coverUrl = cover?.thumbnailUrl,
        customCoverRevision = cover?.run { customCoverRevision.takeIf { hasCustomCover } },
        isFavorite = entry != null,
        coverOrigin = coverOrigin,
    )
}

/** The route to [key], with what the source's result [found] shows of it. */
internal fun entryRoute(
    key: WorkKey,
    found: CatalogEntry?,
    coverOrigin: String? = null,
): EntryRoute =
    EntryRoute(
        sourceId = key.sourceId,
        path = key.path,
        title = found?.run { item.title },
        coverUrl = found?.run { item.thumbnailUrl },
        isFavorite = found?.isInLibrary == true,
        coverOrigin = coverOrigin,
    )

/** The route to [work], with what a Recents row shows of it. */
internal fun entryRoute(
    work: RecentsWork,
    coverOrigin: String? = null,
): EntryRoute =
    EntryRoute(
        sourceId = work.key.sourceId,
        path = work.key.path,
        title = work.title,
        coverUrl = work.coverUrl,
        isFavorite = work.isFavorite,
        coverOrigin = coverOrigin,
    )
