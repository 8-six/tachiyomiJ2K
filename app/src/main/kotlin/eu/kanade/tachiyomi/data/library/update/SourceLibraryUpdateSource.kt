package eu.kanade.tachiyomi.data.library.update

import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.di.IoDispatcher
import eu.kanade.tachiyomi.domain.library.update.LibraryUpdateSource
import eu.kanade.tachiyomi.domain.library.update.SourceChapter
import eu.kanade.tachiyomi.domain.library.update.SourceWorkDetails
import eu.kanade.tachiyomi.extension.SourceRegistry
import eu.kanade.tachiyomi.source.Source
import eu.kanade.tachiyomi.source.model.SChapter
import eu.kanade.tachiyomi.source.model.SManga
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext

/**
 * The installed sources as the library update reads them. The local source is not in [SourceRegistry], so its works
 * read as unavailable: J2K's update also only asks online sources.
 */
@Inject
@ContributesBinding(AppScope::class)
class SourceLibraryUpdateSource(
    private val registry: SourceRegistry,
    @param:IoDispatcher private val ioDispatcher: CoroutineDispatcher,
) : LibraryUpdateSource {
    override fun isAvailable(sourceId: Long): Boolean = registry.get(sourceId) != null

    override fun sourceName(sourceId: Long): String? = registry.get(sourceId)?.name

    override suspend fun details(key: WorkKey): SourceWorkDetails =
        withContext(ioDispatcher) { source(key).getMangaDetails(key.toSManga()).toUpdateDetails() }

    override suspend fun chapters(key: WorkKey): List<SourceChapter> =
        withContext(ioDispatcher) {
            source(key).getChapterList(key.toSManga()).map { chapter -> chapter.toSourceChapter() }
        }

    private fun source(key: WorkKey): Source =
        checkNotNull(registry.get(key.sourceId)) { "Source ${key.sourceId} is not installed" }
}

private fun WorkKey.toSManga(): SManga = SManga.create().also { manga -> manga.url = path }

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
    )

// Older extensions fill chapter_number, with -1 for no number. It goes through its decimal text so 1.1f stays 1.1.
@Suppress("DEPRECATION")
private fun SChapter.sourceNumber(): Double? =
    number.trimmedOrNull()?.toDoubleOrNull()
        ?: chapter_number.takeIf { legacy -> legacy >= 0f }?.let { legacy -> legacy.toString().toDouble() }

private fun String?.trimmedOrNull(): String? {
    val trimmed = this?.trim()

    return if (trimmed.isNullOrEmpty()) null else trimmed
}
