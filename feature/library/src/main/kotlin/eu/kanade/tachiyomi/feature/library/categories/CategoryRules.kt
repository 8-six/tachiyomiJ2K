package eu.kanade.tachiyomi.feature.library.categories

import androidx.compose.runtime.Immutable

/**
 * The library-wide rules a category can join: Download new chapters with its include and exclude
 * lists, and the global update's interval with its own lists. Ids are category ids.
 */
@Immutable
data class CategoryRules(
    val isDownloadingNew: Boolean = false,
    val downloadIncluded: Set<Long> = emptySet(),
    val downloadExcluded: Set<Long> = emptySet(),
    val updateInterval: Int = 0,
    val updateIncluded: Set<Long> = emptySet(),
    val updateExcluded: Set<Long> = emptySet(),
)

/**
 * The boxes J2K's Manage category shows for [id] (null while creating one). Download new chapters is
 * hidden while it already covers every category, and the global update box shows only while
 * automatic updates run and the update is limited to some categories.
 */
internal fun CategoryRules.flagsFor(id: Long?): CategoryFlags {
    val isDownloadShown = !isDownloadingNew || downloadIncluded.isNotEmpty()
    val isUpdateShown = updateInterval > 0 && (updateIncluded.isNotEmpty() || updateExcluded.isNotEmpty())

    return CategoryFlags(
        download =
            when {
                !isDownloadShown -> null
                !isDownloadingNew -> CategoryFlag.DEFAULT
                else -> flagOf(id = id, included = downloadIncluded, excluded = downloadExcluded)
            },
        update = flagOf(id = id, included = updateIncluded, excluded = updateExcluded).takeIf { isUpdateShown },
    )
}

/**
 * The rules after [id]'s boxes moved from [before] to [after]. Only a box that changed is written,
 * so saving a new name leaves the lists alone. Including a category turns Download new chapters on,
 * and dropping the last included one turns it off rather than widening it to every category; the
 * global update stops its automatic runs the same way, as J2K does.
 */
internal fun CategoryRules.applied(
    id: Long,
    before: CategoryFlags,
    after: CategoryFlags,
): CategoryRules {
    val download = after.download?.takeIf { flag -> flag != before.download }
    val update = after.update?.takeIf { flag -> flag != before.update }
    val withDownload =
        download?.let { flag ->
            val included = downloadIncluded.placed(id = id, isIn = flag == CategoryFlag.INCLUDED)
            val isStillDownloading = isDownloadingNew && included.isNotEmpty()

            copy(
                isDownloadingNew = flag == CategoryFlag.INCLUDED || isStillDownloading,
                downloadIncluded = included,
                downloadExcluded = downloadExcluded.placed(id = id, isIn = flag == CategoryFlag.EXCLUDED),
            )
        } ?: this

    return update?.let { flag ->
        val included = updateIncluded.placed(id = id, isIn = flag == CategoryFlag.INCLUDED)

        withDownload.copy(
            updateInterval = if (included.isEmpty() && updateIncluded.isNotEmpty()) 0 else updateInterval,
            updateIncluded = included,
            updateExcluded = updateExcluded.placed(id = id, isIn = flag == CategoryFlag.EXCLUDED),
        )
    } ?: withDownload
}

private fun flagOf(
    id: Long?,
    included: Set<Long>,
    excluded: Set<Long>,
): CategoryFlag =
    when {
        id == null -> CategoryFlag.DEFAULT
        id in included -> CategoryFlag.INCLUDED
        id in excluded -> CategoryFlag.EXCLUDED
        else -> CategoryFlag.DEFAULT
    }

private fun Set<Long>.placed(
    id: Long,
    isIn: Boolean,
): Set<Long> = if (isIn) this + id else this - id
