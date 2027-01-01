package eu.kanade.tachiyomi.extension.migration

import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.domain.migration.MigrationOnlineCandidate
import eu.kanade.tachiyomi.domain.migration.MigrationOnlineChapter
import eu.kanade.tachiyomi.domain.migration.MigrationOnlineDestination
import eu.kanade.tachiyomi.domain.migration.MigrationOnlineSearchRequest
import eu.kanade.tachiyomi.domain.migration.MigrationOnlineSearchResult
import eu.kanade.tachiyomi.domain.migration.MigrationOnlineSource
import eu.kanade.tachiyomi.domain.migration.MigrationSourceOption
import eu.kanade.tachiyomi.extension.SourceRegistry
import eu.kanade.tachiyomi.extension.extensionCall
import eu.kanade.tachiyomi.extension.memoOf
import eu.kanade.tachiyomi.extension.novel.NovelPluginSource
import eu.kanade.tachiyomi.extension.textOrNull
import eu.kanade.tachiyomi.source.Source
import eu.kanade.tachiyomi.source.model.SChapter
import eu.kanade.tachiyomi.source.model.SManga
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.supervisorScope
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

/**
 * Searches every installed source of the same media kind (manga extensions for manga, LNReader plugins for novels)
 * and fetches a destination's details and chapters on demand. One source that fails or times out never blocks the
 * others: the result only counts it in [MigrationOnlineSearchResult.failedSources].
 */
class ExtensionMigrationSource(
    private val registry: SourceRegistry,
    private val ioDispatcher: CoroutineDispatcher,
    private val searchTimeoutMillis: Long = SEARCH_TIMEOUT_MILLIS,
    private val fetchTimeoutMillis: Long = FETCH_TIMEOUT_MILLIS,
) : MigrationOnlineSource {
    override suspend fun search(
        title: String,
        author: String?,
        kind: MediaKind,
        excludedSourceId: Long,
    ): MigrationOnlineSearchResult =
        search(
            MigrationOnlineSearchRequest(
                query = title,
                author = author,
                kind = kind,
                excludedSourceId = excludedSourceId,
            ),
        )

    override suspend fun search(request: MigrationOnlineSearchRequest): MigrationOnlineSearchResult {
        val picked = request.sourceIds
        val excluded = if (request.isOwnSourceSearched) NO_SOURCE else request.excludedSourceId
        val sources =
            eligibleSources(kind = request.kind, excludedSourceId = excluded).filter { source ->
                picked == null || source.id in picked
            }

        if (sources.isEmpty()) return MigrationOnlineSearchResult(candidates = emptyList(), failedSources = 0)

        val outcomes =
            supervisorScope {
                val tasks =
                    sources.map { source ->
                        async { searchSource(source = source, title = request.query, kind = request.kind) }
                    }

                tasks.awaitAll()
            }

        return MigrationOnlineSearchResult(
            candidates = outcomes.flatMap { found -> found.orEmpty() },
            failedSources = outcomes.count { found -> found == null },
        )
    }

    override fun sources(kind: MediaKind): List<MigrationSourceOption> =
        eligibleSources(kind = kind, excludedSourceId = NO_SOURCE).map { source ->
            MigrationSourceOption(id = source.id, name = source.name, language = source.language)
        }

    override suspend fun fetch(candidate: MigrationOnlineCandidate): MigrationOnlineDestination? {
        val source = registry.get(candidate.key.sourceId)

        if (source == null || !supportsKind(source = source, kind = candidate.kind)) return null

        return withTimeoutOrNull(fetchTimeoutMillis) { fetchSource(source = source, candidate = candidate) }
    }

    private fun eligibleSources(
        kind: MediaKind,
        excludedSourceId: Long,
    ): List<Source> {
        val seen = mutableSetOf<Long>()
        val eligible = mutableListOf<Source>()

        for (source in registry.sources.sortedBy { candidate -> candidate.name.lowercase() }) {
            val isEligible =
                source.id != excludedSourceId && supportsKind(source = source, kind = kind) && seen.add(source.id)

            if (isEligible) eligible += source
        }

        return eligible
    }

    @Suppress("TooGenericExceptionCaught") // Extension code may throw any runtime exception on malformed pages.
    private suspend fun searchSource(
        source: Source,
        title: String,
        kind: MediaKind,
    ): List<MigrationOnlineCandidate>? =
        withTimeoutOrNull(searchTimeoutMillis) {
            try {
                withContext(ioDispatcher) {
                    val page =
                        extensionCall {
                            source.getSearchManga(page = 1, query = title.trim(), filters = source.getFilterList())
                        }

                    page.mangas
                        .mapNotNull { manga -> onlineCandidate(source = source, manga = manga, kind = kind) }
                        .distinctBy { candidate -> candidate.key }
                }
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                null
            }
        }

    @Suppress("TooGenericExceptionCaught") // Extension code may throw any runtime exception on malformed pages.
    private suspend fun fetchSource(
        source: Source,
        candidate: MigrationOnlineCandidate,
    ): MigrationOnlineDestination? =
        try {
            withContext(ioDispatcher) {
                val entry =
                    SManga.create().also { manga ->
                        manga.url = candidate.key.path
                        manga.title = candidate.title
                        manga.author = candidate.author
                        manga.memo = memoOf(candidate.memo)
                    }

                val update =
                    extensionCall {
                        source.getMangaUpdate(
                            manga = entry,
                            chapters = emptyList(),
                            fetchDetails = true,
                            fetchChapters = true,
                        )
                    }

                val details = update.manga()
                val chapters = update.chapters()

                MigrationOnlineDestination(
                    title = details.title.trim().ifEmpty { candidate.title },
                    author = details.author.trimmedOrNull() ?: candidate.author,
                    artist = details.artist.trimmedOrNull(),
                    description = details.description.trimmedOrNull(),
                    status = details.status,
                    thumbnailUrl = details.thumbnail_url.trimmedOrNull(),
                    genres = genresOf(details),
                    chapters = chaptersOf(chapters),
                    memo = details.memo.textOrNull(),
                )
            }
        } catch (error: CancellationException) {
            throw error
        } catch (_: Exception) {
            null
        }

    private fun onlineCandidate(
        source: Source,
        manga: SManga,
        kind: MediaKind,
    ): MigrationOnlineCandidate? {
        val path = manga.url.trim()
        val title = manga.title.trim()

        if (path.isEmpty() || title.isEmpty()) return null

        return MigrationOnlineCandidate(
            key = WorkKey(sourceId = source.id, path = path),
            sourceName = source.name,
            title = title,
            author = manga.author.trimmedOrNull(),
            kind = kind,
            coverUrl = manga.thumbnail_url.trimmedOrNull(),
            memo = manga.memo.textOrNull(),
        )
    }

    @Suppress("DEPRECATION") // Older extensions fill genre instead of genres.
    private fun genresOf(manga: SManga): List<String> {
        val parsed = mutableListOf<String>()

        for (value in manga.genre.orEmpty().split(',')) {
            val trimmed = value.trim()

            if (trimmed.isNotEmpty()) parsed += trimmed
        }

        return manga.genres.ifEmpty { parsed }.distinct()
    }

    @Suppress("DEPRECATION") // Older extensions fill scanlator instead of scanlators.
    private fun chaptersOf(chapters: List<SChapter>): List<MigrationOnlineChapter> =
        chapters.mapIndexedNotNull { index, chapter ->
            val path = chapter.url.trim()

            if (path.isEmpty()) {
                null
            } else {
                MigrationOnlineChapter(
                    path = path,
                    title = chapter.name.trim().ifEmpty { path },
                    sourceOrder = index.toLong(),
                    dateUpload = chapter.date_upload,
                    chapterNumber = chapter.sourceNumber(),
                    scanlator =
                        chapter.scanlator.trimmedOrNull() ?: chapter.scanlators.joinToString(", ").ifEmpty { null },
                    memo = chapter.memo.toString(),
                )
            }
        }

    private fun supportsKind(
        source: Source,
        kind: MediaKind,
    ): Boolean =
        when (kind) {
            MediaKind.MANGA -> source !is NovelPluginSource
            MediaKind.NOVEL -> source is NovelPluginSource
        }

    companion object {
        private const val SEARCH_TIMEOUT_MILLIS = 15_000L
        private const val FETCH_TIMEOUT_MILLIS = 30_000L

        // No installed source has this id, so the source picker lists them all.
        private const val NO_SOURCE = Long.MIN_VALUE
    }
}

private const val NO_NUMBER = -2f

// Older extensions fill chapter_number, with -1 for no number and -2 for a chapter that has none, whatever its name
// says. It goes through its decimal text so 1.1f stays 1.1.
@Suppress("DEPRECATION")
private fun SChapter.sourceNumber(): Double? =
    number.trimmedOrNull()?.toDoubleOrNull()
        ?: chapter_number
            .takeIf { legacy -> legacy >= 0f || legacy == NO_NUMBER }
            ?.run { toString().toDouble() }

private fun String?.trimmedOrNull(): String? {
    val trimmed = this?.trim() ?: return null

    return trimmed.ifEmpty { null }
}
