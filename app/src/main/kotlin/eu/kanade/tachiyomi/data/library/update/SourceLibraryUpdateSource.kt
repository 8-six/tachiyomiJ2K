package eu.kanade.tachiyomi.data.library.update

import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.data.local.LocalKindLocks
import eu.kanade.tachiyomi.data.local.lockAwareLocalSource
import eu.kanade.tachiyomi.data.source.SourceEntries
import eu.kanade.tachiyomi.di.IoDispatcher
import eu.kanade.tachiyomi.domain.library.UpdateStrategy
import eu.kanade.tachiyomi.domain.library.update.LibraryUpdateSource
import eu.kanade.tachiyomi.domain.library.update.SourceChapter
import eu.kanade.tachiyomi.domain.library.update.SourceWorkDetails
import eu.kanade.tachiyomi.domain.library.update.SourceWorkUpdate
import eu.kanade.tachiyomi.extension.SourceRegistry
import eu.kanade.tachiyomi.extension.extensionCall
import eu.kanade.tachiyomi.extension.textOrNull
import eu.kanade.tachiyomi.source.Source
import eu.kanade.tachiyomi.source.UnmeteredSource
import eu.kanade.tachiyomi.source.local.LocalRoots
import eu.kanade.tachiyomi.source.local.LocalSource
import eu.kanade.tachiyomi.source.local.LocalSourceStrings
import eu.kanade.tachiyomi.source.model.SChapter
import eu.kanade.tachiyomi.source.model.SManga
import eu.kanade.tachiyomi.source.model.SMangaUpdate
import eu.kanade.tachiyomi.source.online.HttpSource
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/**
 * The installed sources as the library update reads them, plus the local source, which is not in [SourceRegistry]:
 * J2K's update rescans local folders as it asks online sources. `LibraryUpdateBindings` puts the merged source in
 * front of it. One for the whole app, so an update and a merged work take turns on the same locks.
 */
@Inject
@SingleIn(AppScope::class)
class SourceLibraryUpdateSource(
    private val registry: SourceRegistry,
    localRoots: LocalRoots,
    locks: LocalKindLocks,
    private val entries: SourceEntries,
    @param:IoDispatcher private val ioDispatcher: CoroutineDispatcher,
    private val localStrings: LocalSourceStrings = LocalSourceStrings(),
) : LibraryUpdateSource {
    // A locked work keeps its kind on each rescan: a book read as a comic gets its files as chapters, not sections.
    private val localSource by lazy {
        lockAwareLocalSource(
            roots = localRoots,
            ioDispatcher = ioDispatcher,
            locks = locks,
            strings = localStrings,
        )
    }

    // Extensions with their own getMangaUpdate throw when it runs twice at once for one work, which a library update
    // and an open entry can do. A fixed set, so it does not grow with the library; two works rarely share a lock.
    private val workLocks = List(LOCK_COUNT) { Mutex() }

    override fun isAvailable(sourceId: Long): Boolean = sourceId == LocalSource.ID || registry.get(sourceId) != null

    override fun isMetered(sourceId: Long): Boolean =
        sourceId != LocalSource.ID && registry.get(sourceId) !is UnmeteredSource

    override fun sourceName(sourceId: Long): String? =
        if (sourceId == LocalSource.ID) localSource.name else registry.get(sourceId)?.name

    @Suppress("DEPRECATION") // Source.lang is J2K's language code, which its source names show.
    override fun sourceLanguage(sourceId: Long): String? = registry.get(sourceId)?.lang

    // Through getMangaUpdate: newer extensions such as MangaDex override only it, and the old getMangaDetails and
    // getChapterList then fall back to parse methods they never implement. Its default still calls those two.
    override suspend fun details(key: WorkKey): SourceWorkDetails =
        withContext(ioDispatcher) { update(key = key, isChapters = false).manga().toUpdateDetails() }

    override suspend fun chapters(key: WorkKey): List<SourceChapter> =
        withContext(ioDispatcher) {
            update(key = key, isDetails = false).preparedChapters(source = source(key), manga = entries.work(key))
        }

    override suspend fun together(key: WorkKey): SourceWorkUpdate? =
        if (source(key).answersTogether()) {
            withContext(ioDispatcher) {
                val update = update(key = key)
                val manga = update.manga()

                SourceWorkUpdate(
                    details = manga.toUpdateDetails(),
                    chapters = update.preparedChapters(source = source(key), manga = manga),
                )
            }
        } else {
            null
        }

    private suspend fun update(
        key: WorkKey,
        isDetails: Boolean = true,
        isChapters: Boolean = true,
    ): SMangaUpdate {
        val source = source(key)

        return if (source.answersTogether()) {
            workLocks[key.hashCode().mod(LOCK_COUNT)].withLock { source.request(key, isDetails, isChapters) }
        } else {
            source.request(key, isDetails, isChapters)
        }
    }

    private suspend fun Source.request(
        key: WorkKey,
        isDetails: Boolean,
        isChapters: Boolean,
    ): SMangaUpdate {
        val manga = entries.work(key)

        return extensionCall {
            getMangaUpdate(
                manga = manga,
                chapters = emptyList(),
                fetchDetails = isDetails,
                fetchChapters = isChapters,
            )
        }
    }

    // Older HTTP sources take two requests either way, so the chapters can show before the details arrive.
    private fun Source.answersTogether(): Boolean = this !is HttpSource || overridesGetMangaUpdate

    private fun source(key: WorkKey): Source =
        if (key.sourceId == LocalSource.ID) {
            localSource
        } else {
            checkNotNull(registry.get(key.sourceId)) { "Source ${key.sourceId} is not installed" }
        }

    private companion object {
        const val LOCK_COUNT = 64
    }
}

private const val NO_NUMBER = -2f

// As in J2K, an extension may correct each chapter, its number above all, before the app stores it.
@Suppress("DEPRECATION")
private suspend fun SMangaUpdate.preparedChapters(
    source: Source,
    manga: SManga,
): List<SourceChapter> =
    extensionCall {
        chapters().map { chapter ->
            (source as? HttpSource)?.prepareNewChapter(chapter, manga)
            chapter.toSourceChapter()
        }
    }

@Suppress("DEPRECATION") // Older extensions fill genre and scanlator instead of genres and scanlators.
internal fun SManga.toUpdateDetails(): SourceWorkDetails {
    val splitGenres =
        genre
            .orEmpty()
            .split(',')
            .map { tag -> tag.trim() }
            .filter { tag -> tag.isNotEmpty() }

    return SourceWorkDetails(
        title = title.trim(),
        author = author.trimmedOrNull(),
        artist = artist.trimmedOrNull(),
        description = description.trimmedOrNull(),
        genres = genres.ifEmpty { splitGenres }.distinct(),
        status = status,
        thumbnailUrl = thumbnail_url.trimmedOrNull(),
        memo = memo.textOrNull(),
        updateStrategy = UpdateStrategy.fromStored(update_strategy.ordinal),
    )
}

@Suppress("DEPRECATION") // Older extensions fill scanlator instead of scanlators.
internal fun SChapter.toSourceChapter(): SourceChapter =
    SourceChapter(
        path = url,
        title = name.trim(),
        chapterNumber = sourceNumber(),
        dateUpload = date_upload,
        scanlator = scanlator.trimmedOrNull() ?: scanlators.joinToString(", ").ifEmpty { null },
        memo = memo.toString(),
    )

// Older extensions fill chapter_number, with -1 for no number and -2 for a chapter that has none, whatever its name
// says. It goes through its decimal text so 1.1f stays 1.1.
@Suppress("DEPRECATION")
private fun SChapter.sourceNumber(): Double? =
    number.trimmedOrNull()?.toDoubleOrNull()
        ?: chapter_number
            .takeIf { legacy -> legacy >= 0f || legacy == NO_NUMBER }
            ?.run { toString().toDouble() }

private fun String?.trimmedOrNull(): String? {
    val trimmed = this?.trim()

    return if (trimmed.isNullOrEmpty()) null else trimmed
}
