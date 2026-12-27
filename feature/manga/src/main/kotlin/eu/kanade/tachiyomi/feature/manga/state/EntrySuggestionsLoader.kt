package eu.kanade.tachiyomi.feature.manga.state

import dev.zacsweers.metro.Inject
import eu.kanade.tachiyomi.core.preferences.Preferences
import kotlinx.coroutines.CancellationException
import java.util.logging.Level
import java.util.logging.Logger

/**
 * Where suggestions come from, as J2K's `SuggestionsLoader`: words of the work's title searched in its own source,
 * one search at a time, at most [MAX_SUGGESTIONS] works; the trackers' recommendations; and the trackers' related
 * works. J2K's settings pick the details row's origin and when it may use the network.
 */
@Inject
class EntrySuggestionsLoader(
    private val search: EntrySuggestionSearch,
    private val trackers: EntryTrackerSuggestions,
    private val cache: EntrySourceSuggestionsCache,
    private val preferences: Preferences,
) {
    private val logger = Logger.getLogger(EntrySuggestionsLoader::class.java.name)

    /** J2K's setting: 0 never shows the row, 1 searches only on Wi-Fi, 2 on any network. */
    val isRowEnabled: Boolean
        get() = preferences.mangaSuggestions().get() != MODE_NEVER

    /** The filter menu's switch: on is J2K's default of searching on Wi-Fi only. */
    fun setRowEnabled(isEnabled: Boolean) {
        preferences.mangaSuggestions().set(if (isEnabled) MODE_UNMETERED else MODE_NEVER)
    }

    /** J2K's related row follows the Wi-Fi rule of the setting even when the suggestions row is off. */
    fun isNetworkAllowed(): Boolean =
        search.isNetworkAllowed(isUnmeteredOnly = preferences.mangaSuggestions().get() != MODE_ANY)

    /** The details row: the trackers' recommendations when the setting picks them and have some, else the source. */
    suspend fun row(
        work: SuggestedWork,
        isNetworkAllowed: Boolean,
    ): List<EntrySuggestion>? {
        val fromTrackers =
            if (preferences.mangaSuggestionsSource().get() == ORIGIN_TRACKERS) {
                trackers.allRecommendations(work = work, isNetworkAllowed = isNetworkAllowed)
            } else {
                null
            }

        return fromTrackers?.takeIf { found -> found.isNotEmpty() } ?: fromSource(work, isNetworkAllowed)
    }

    /** The source's search results, from this run's cache when the work was searched before. */
    suspend fun fromSource(
        work: SuggestedWork,
        isNetworkAllowed: Boolean,
    ): List<EntrySuggestion>? {
        val cached = cache.get(work.key)

        return when {
            cached != null -> cached
            isNetworkAllowed -> searchSource(work)?.also { found -> remember(work, found) }
            else -> emptyList()
        }
    }

    suspend fun trackers(work: SuggestedWork): List<SuggestionTracker> =
        trackers.trackers(work = work, isNetworkAllowed = true)

    suspend fun fromTracker(
        work: SuggestedWork,
        trackerId: Int,
    ): List<EntrySuggestion>? = trackers.recommendations(work = work, trackerId = trackerId, isNetworkAllowed = true)

    /** J2K skips merged works and follows its own switch for the related row. */
    suspend fun relations(
        work: SuggestedWork,
        isNetworkAllowed: Boolean,
    ): List<EntrySuggestion>? =
        if (work.isMerged || !preferences.mangaRelations().get()) {
            emptyList()
        } else {
            trackers.relations(work = work, isNetworkAllowed = isNetworkAllowed)
        }

    private fun remember(
        work: SuggestedWork,
        found: List<EntrySuggestion>,
    ) {
        // An empty answer may be a passing error, so only what was found is kept.
        if (found.isNotEmpty()) cache.put(work.key, found)
    }

    // Null when searching failed before anything was found; empty when the source has nothing, or is local or missing.
    private suspend fun searchSource(work: SuggestedWork): List<EntrySuggestion>? {
        val found = LinkedHashMap<String, EntrySuggestion>()
        val keywords = suggestionKeywords(work.titles).iterator()
        var isStopped = false
        var isFailed = false

        while (!isStopped && keywords.hasNext() && found.size < MAX_SUGGESTIONS) {
            val result = searchOnce(work, keywords.next())
            val page = result.getOrNull()

            // J2K stops at the first failure: the source is likely limiting requests.
            isFailed = result.isFailure && found.isEmpty()
            isStopped = page == null
            page
                .orEmpty()
                .filterNot { item -> item.isWork(work) }
                .forEach { item -> found.putIfAbsent(item.id, item) }
        }

        return if (isFailed) null else found.values.take(MAX_SUGGESTIONS)
    }

    @Suppress("TooGenericExceptionCaught") // An extension can throw anything; the row only shows a retry.
    private suspend fun searchOnce(
        work: SuggestedWork,
        keyword: String,
    ): Result<List<EntrySuggestion>?> =
        try {
            Result.success(search.search(sourceId = work.key.sourceId, query = keyword))
        } catch (error: CancellationException) {
            throw error
        } catch (error: Exception) {
            logger.log(Level.WARNING, "Suggestions search of ${work.key.sourceId} failed", error)
            Result.failure(error)
        }

    private fun EntrySuggestion.isWork(work: SuggestedWork): Boolean =
        (target as? EntrySuggestionTarget.Work)?.key == work.key

    companion object {
        const val MAX_SUGGESTIONS = 30
        private const val MODE_NEVER = 0
        private const val MODE_UNMETERED = 1
        private const val MODE_ANY = 2
        private const val ORIGIN_TRACKERS = 1
    }
}
