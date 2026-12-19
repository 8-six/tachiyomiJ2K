package eu.kanade.tachiyomi.core.data.update

import eu.kanade.tachiyomi.domain.library.update.LibraryUpdateRequest
import eu.kanade.tachiyomi.domain.library.update.LibraryUpdateSettings
import eu.kanade.tachiyomi.domain.library.update.LibraryUpdateTarget

/** Picks the works of a run as J2K's getMangaToUpdate and filterMangaToUpdate do. */
internal object LibraryUpdateSelector {
    // SManga.COMPLETED in the extension API.
    private const val STATUS_COMPLETED = 2L

    fun select(
        candidates: List<LibraryUpdateCandidate>,
        request: LibraryUpdateRequest,
        settings: LibraryUpdateSettings,
    ): LibraryUpdatePlan {
        val picked =
            if (request.keys.isNotEmpty()) {
                candidates.filter { candidate -> candidate.work.key in request.keys }
            } else {
                byCategory(candidates, request.categoryId, settings)
            }

        // J2K only filters chapter updates; a manual pick of works skips the filters too.
        val isFiltered = request.target == LibraryUpdateTarget.CHAPTERS && request.keys.isEmpty()
        val kept = if (isFiltered) picked.filterNot { candidate -> candidate.isSkipped(settings) } else picked

        return LibraryUpdatePlan(
            works =
                kept
                    .map { candidate -> candidate.work }
                    .sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { work -> work.title }),
            skipped = picked.size - kept.size,
        )
    }

    private fun byCategory(
        candidates: List<LibraryUpdateCandidate>,
        categoryId: Long?,
        settings: LibraryUpdateSettings,
    ): List<LibraryUpdateCandidate> {
        if (categoryId != null) {
            return candidates.filter { candidate -> categoryId in candidate.categoryIds }
        }

        val included =
            if (settings.includedCategories.isEmpty()) {
                candidates
            } else {
                candidates.filter { candidate -> candidate.categoryIds.any { id -> id in settings.includedCategories } }
            }

        return included.filterNot { candidate -> candidate.categoryIds.any { id -> id in settings.excludedCategories } }
    }

    private fun LibraryUpdateCandidate.isSkipped(settings: LibraryUpdateSettings): Boolean {
        val hasChapters = unreadCount + readCount > 0

        return when {
            settings.isSkippingCompleted && status == STATUS_COMPLETED -> true
            settings.isSkippingWithUnread && unreadCount > 0 -> true
            settings.isSkippingNotStarted && hasChapters && readCount == 0L -> true
            else -> !updateStrategy.isLibraryUpdateAllowed
        }
    }
}
