package eu.kanade.tachiyomi.ui.manga

import eu.kanade.tachiyomi.data.database.DatabaseHelper
import eu.kanade.tachiyomi.data.database.models.Manga
import eu.kanade.tachiyomi.data.database.models.Track
import eu.kanade.tachiyomi.data.track.TrackService
import eu.kanade.tachiyomi.source.CatalogueSource
import eu.kanade.tachiyomi.source.model.SManga
import timber.log.Timber

// 8SIX -->

/**
 * Finds related manga for a series, one place at a time: words of its title searched in its own source, or one
 * tracker's recommendations. Shared by the manga page's suggestions row and the full suggestions screen.
 */
object SuggestionsLoader {
    const val MAX_SUGGESTIONS = 30

    /** Words of the title searched in the manga's own source, one request at a time. */
    suspend fun fromSource(
        manga: Manga,
        catalogue: CatalogueSource,
    ): List<SuggestionsCache.Entry> {
        val found = LinkedHashMap<String, SManga>()
        for (keyword in MangaDetailsPresenter.suggestionKeywords(manga.title, manga.originalTitle)) {
            if (found.size >= MAX_SUGGESTIONS) break
            val page =
                runCatching { catalogue.getSearchManga(1, keyword, catalogue.getFilterList()).mangas }
                    .onFailure { Timber.w(it, "Could not search suggestions for $keyword") }
                    .getOrNull() ?: break // stop on the first failure, the source is likely limiting us
            page.filter { it.url != manga.url }.forEach { found.putIfAbsent(it.url, it) }
        }
        return found.values.take(MAX_SUGGESTIONS).map { SuggestionsCache.Entry(it.url, it.title, it.thumbnail_url) }
    }

    /** What one tracker recommends, without the manga itself or repeats. Empty when the tracker can't be reached. */
    suspend fun fromTracker(
        manga: Manga,
        track: Track,
        service: TrackService,
    ): List<SuggestionsCache.Entry> {
        val seen = hashSetOf(normalized(manga.title), normalized(manga.originalTitle))
        return runCatching { service.getRecommendations(track) }
            .onFailure { Timber.w(it, "Could not get recommendations from ${service.id}") }
            .getOrNull()
            .orEmpty()
            .filter { seen.add(normalized(it.title)) }
            .take(MAX_SUGGESTIONS)
            .map { SuggestionsCache.Entry(it.tracking_url.ifBlank { it.title }, it.title, it.cover_url.ifBlank { null }) }
    }

    /** Takes from each list in turn, so no single tracker fills the row, skipping titles already taken. */
    fun interleave(lists: List<List<SuggestionsCache.Entry>>): List<SuggestionsCache.Entry> {
        val seen = hashSetOf<String>()
        val result = ArrayList<SuggestionsCache.Entry>()
        val longest = lists.maxOfOrNull { it.size } ?: 0
        for (i in 0 until longest) {
            for (list in lists) {
                val entry = list.getOrNull(i) ?: continue
                if (result.size < MAX_SUGGESTIONS && seen.add(normalized(entry.title))) result += entry
            }
        }
        return result
    }

    /** A source's result as a library-database entry, like global search results, so it opens and badges the same. */
    fun sourceManga(
        db: DatabaseHelper,
        entry: SuggestionsCache.Entry,
        sourceId: Long,
    ): Manga {
        val local = db.getManga(entry.url, sourceId).executeAsBlocking()
        if (local != null) {
            if (!local.favorite) local.title = entry.title
            return local
        }
        return Manga.create(entry.url, entry.title, sourceId).also {
            it.thumbnail_url = entry.thumbnail
            it.id = db.insertManga(it).executeAsBlocking().insertedId()
        }
    }

    /** A tracker's recommendation, which is in no source: opening it searches every source for its title. */
    fun trackerManga(entry: SuggestionsCache.Entry): Manga =
        MangaDetailsPresenter.trackerSuggestionManga(entry.url, entry.title, entry.thumbnail)

    private fun normalized(title: String?) = title.orEmpty().lowercase().filter { it.isLetterOrDigit() }
}
// 8SIX <--
