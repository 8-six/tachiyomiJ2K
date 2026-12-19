package eu.kanade.tachiyomi.feature.browse.state

import eu.kanade.tachiyomi.domain.catalog.CatalogSection
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import java.util.logging.Level
import java.util.logging.Logger

/**
 * J2K's GlobalSearchPresenter search: every source is asked for its first search page, at most [PARALLEL_SOURCES] at a
 * time, and each answer arrives as soon as its source is done. Unlike J2K, a source that throws reports its error
 * instead of an empty row, so the screen can offer a retry.
 */
class GlobalSearchCoordinator(
    private val dispatcher: CoroutineDispatcher,
) {
    // Shared by a search and its retries, so a retry waits its turn like any other source.
    private val permits = Semaphore(PARALLEL_SOURCES)
    private val logger = Logger.getLogger(GlobalSearchCoordinator::class.java.name)

    /** Each source's answer as it arrives; cancelling the collection cancels the sources not done yet. */
    fun search(
        targets: List<GlobalSearchTarget>,
        request: GlobalSearchRequest,
    ): Flow<GlobalSearchResult> =
        channelFlow {
            targets.forEach { target -> launch { send(search(target = target, request = request)) } }
        }

    suspend fun search(
        target: GlobalSearchTarget,
        request: GlobalSearchRequest,
    ): GlobalSearchResult = permits.withPermit { withContext(dispatcher) { ask(target = target, request = request) } }

    private suspend fun ask(
        target: GlobalSearchTarget,
        request: GlobalSearchRequest,
    ): GlobalSearchResult {
        val sourceId = target.source.id
        val defaults = target.catalog.defaultFilters()
        val (filters, filterResult) =
            if (request.filters.isEmpty()) {
                defaults to null
            } else {
                request.filters.applyTo(filters = defaults, isStrict = sourceId == request.filtersSourceId)
            }

        if (request.query.isBlank() && filterResult == FilterApplyResult.NONE) {
            return GlobalSearchResult(sourceId = sourceId, outcome = GlobalSearchOutcome.Skipped, filterResult = null)
        }

        val outcome =
            try {
                val page =
                    target.catalog.page(section = CatalogSection.Search(request.query), page = 1, filters = filters)

                GlobalSearchOutcome.Found(page.items.take(MAX_RESULTS))
            } catch (error: CancellationException) {
                throw error
            } catch (
                @Suppress("TooGenericExceptionCaught") error: Exception, // A source can throw anything.
            ) {
                logger.log(Level.WARNING, "Global search of source $sourceId failed", error)
                GlobalSearchOutcome.Failed(message = error.message.orEmpty(), webIssue = target.catalog.webIssue(error))
            }

        return GlobalSearchResult(sourceId = sourceId, outcome = outcome, filterResult = filterResult)
    }

    companion object {
        /** J2K's `Semaphore(5)`: enough to keep the screen moving without opening dozens of connections at once. */
        const val PARALLEL_SOURCES = 5

        /** J2K shows the first ten results of each source. */
        const val MAX_RESULTS = 10
    }
}
