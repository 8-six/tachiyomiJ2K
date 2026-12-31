package eu.kanade.tachiyomi.core.data.update

import eu.kanade.tachiyomi.domain.library.update.LibraryUpdateRequest
import eu.kanade.tachiyomi.domain.library.update.LibraryUpdateSettings
import eu.kanade.tachiyomi.domain.library.update.LibraryUpdateSkip
import eu.kanade.tachiyomi.domain.library.update.LibraryUpdateSkipReason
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
                byCategory(candidates, request.categoryIds, settings)
            }

        // J2K only filters chapter updates; a manual pick of works skips the filters too.
        val isFiltered = request.target == LibraryUpdateTarget.CHAPTERS && request.keys.isEmpty()
        val reasons =
            picked.associateWith { candidate -> if (isFiltered) candidate.skipReason(settings) else null }

        val kept = picked.filter { candidate -> reasons[candidate] == null }
        val skips =
            picked.mapNotNull { candidate ->
                reasons[candidate]?.let { reason -> LibraryUpdateSkip(work = candidate.work, reason = reason) }
            }

        val skippedWorks = skips.sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { skip -> skip.work.title })

        return LibraryUpdatePlan(
            works =
                kept
                    .map { candidate -> candidate.work }
                    .sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { work -> work.title }),
            skipped = picked.size - kept.size,
            skippedWorks = skippedWorks,
        )
    }

    private fun byCategory(
        candidates: List<LibraryUpdateCandidate>,
        categoryIds: Set<Long>,
        settings: LibraryUpdateSettings,
    ): List<LibraryUpdateCandidate> {
        if (categoryIds.isNotEmpty()) {
            return candidates.filter { candidate -> candidate.categoryIds.any { id -> id in categoryIds } }
        }

        val included =
            if (settings.includedCategories.isEmpty()) {
                candidates
            } else {
                candidates.filter { candidate -> candidate.categoryIds.any { id -> id in settings.includedCategories } }
            }

        return included.filterNot { candidate -> candidate.categoryIds.any { id -> id in settings.excludedCategories } }
    }

    private fun LibraryUpdateCandidate.skipReason(settings: LibraryUpdateSettings): LibraryUpdateSkipReason? {
        val hasChapters = unreadCount + readCount > 0

        return when {
            settings.isSkippingCompleted && status == STATUS_COMPLETED -> LibraryUpdateSkipReason.COMPLETED
            settings.isSkippingWithUnread && unreadCount > 0 -> LibraryUpdateSkipReason.HAS_UNREAD
            settings.isSkippingNotStarted && hasChapters && readCount == 0L -> LibraryUpdateSkipReason.NOT_STARTED
            updateStrategy.isLibraryUpdateAllowed -> null
            else -> LibraryUpdateSkipReason.NOT_ALWAYS_UPDATED
        }
    }
}
