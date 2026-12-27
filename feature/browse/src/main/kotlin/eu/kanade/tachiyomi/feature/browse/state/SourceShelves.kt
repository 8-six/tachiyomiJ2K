package eu.kanade.tachiyomi.feature.browse.state

import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import eu.kanade.tachiyomi.domain.catalog.CatalogItem
import eu.kanade.tachiyomi.domain.catalog.CatalogLoad
import eu.kanade.tachiyomi.domain.catalog.CatalogSection
import eu.kanade.tachiyomi.domain.catalog.CatalogWebIssue
import eu.kanade.tachiyomi.feature.browse.BrowseClock
import eu.kanade.tachiyomi.feature.browse.BrowseDefaultDispatcher
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import java.util.logging.Level
import java.util.logging.Logger
import kotlin.time.Duration.Companion.minutes

/**
 * The covers Browse shows for the pinned sources: the latest works of each, or the popular ones where a source has no
 * latest. They are kept while the app runs, so coming back to Browse asks a source again only once they are old.
 */
@Inject
@SingleIn(AppScope::class)
class SourceShelves(
    private val catalogs: SourceCatalogs,
    private val clock: BrowseClock,
    @param:BrowseDefaultDispatcher private val dispatcher: CoroutineDispatcher,
) {
    private val _shelves = MutableStateFlow<Map<Long, SourceShelf>>(emptyMap())
    private val permits = Semaphore(PARALLEL_SOURCES)
    private val logger = Logger.getLogger(SourceShelves::class.java.name)

    /** What is known of each source, by its id. */
    val shelves: StateFlow<Map<Long, SourceShelf>> = _shelves.asStateFlow()

    /** Asks [sourceId] for its covers, unless it is being asked or, without [isForced], was asked a short time ago. */
    suspend fun load(
        sourceId: Long,
        isForced: Boolean = false,
    ) {
        val previous = _shelves.value[sourceId]
        val isEnough = !isForced && previous?.isFresh() == true

        if (previous?.isLoading == true || isEnough) return

        val catalog = catalogs.catalog(sourceId)
        val asked =
            SourceShelf(
                items = previous?.items,
                isLoading = true,
                webUrl = catalog?.webUrl,
                askedAt = clock.now(),
            )

        var result = previous

        put(sourceId = sourceId, shelf = asked)

        try {
            result = asked.answered(catalog).copy(isLoading = false)
        } finally {
            // Without an answer, because the screen left before it, the next screen asks again.
            put(sourceId = sourceId, shelf = result)
        }
    }

    private suspend fun SourceShelf.answered(catalog: SourceCatalog?): SourceShelf =
        try {
            // A source that is listed and not found is still being loaded, or it broke.
            if (catalog == null) failed() else copy(items = catalog.firstWorks())
        } catch (error: CancellationException) {
            throw error
        } catch (
            @Suppress("TooGenericExceptionCaught") error: Exception, // A source can throw anything.
        ) {
            logger.log(Level.WARNING, "The covers of source ${catalog?.name.orEmpty()} failed to load", error)
            failed(message = error.message.orEmpty(), webIssue = catalog?.webIssue(error))
        }

    private fun SourceShelf.failed(
        message: String = "",
        webIssue: CatalogWebIssue? = null,
    ): SourceShelf = copy(failure = CatalogLoad.Failed(page = 1, message = message, webIssue = webIssue))

    private suspend fun SourceCatalog.firstWorks(): List<CatalogItem> =
        permits.withPermit {
            withContext(dispatcher) {
                val section = if (hasLatest) CatalogSection.Latest else CatalogSection.Popular

                page(section = section, page = 1, filters = emptyList()).items.take(MAX_WORKS)
            }
        }

    private fun SourceShelf.isFresh(): Boolean {
        val life = if (failure == null) worksLife else failureLife

        return clock.now() - askedAt < life.inWholeMilliseconds
    }

    private fun put(
        sourceId: Long,
        shelf: SourceShelf?,
    ) {
        _shelves.update { shelves -> if (shelf == null) shelves - sourceId else shelves + (sourceId to shelf) }
    }

    private companion object {
        /** As many as a global search asks at once. */
        const val PARALLEL_SOURCES = 5
        const val MAX_WORKS = 20

        val worksLife = 30.minutes

        // Long enough that scrolling past a broken source does not ask it each time.
        val failureLife = 1.minutes
    }
}
