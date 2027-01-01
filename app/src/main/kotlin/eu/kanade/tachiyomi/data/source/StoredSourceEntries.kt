package eu.kanade.tachiyomi.data.source

import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import eu.kanade.tachiyomi.core.data.ChapterRecord
import eu.kanade.tachiyomi.core.data.ChapterRepository
import eu.kanade.tachiyomi.core.data.LibraryRepository
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.domain.library.update.SourceWorkDetails
import eu.kanade.tachiyomi.extension.memoOf
import eu.kanade.tachiyomi.source.model.SChapter
import eu.kanade.tachiyomi.source.model.SManga
import eu.kanade.tachiyomi.source.model.UpdateStrategy

/** [SourceEntries] filled from the database, as J2K hands its stored manga and chapters to a source. */
@Inject
@ContributesBinding(AppScope::class)
class StoredSourceEntries(
    private val library: LibraryRepository,
    private val chapters: ChapterRepository,
) : SourceEntries {
    override suspend fun work(key: WorkKey): SManga {
        val stored = library.getSourceDetails(key)

        val manga = SManga.create()

        manga.url = key.path
        stored?.let(manga::fillFrom)

        return manga
    }

    override suspend fun chapter(
        key: WorkKey,
        chapterPath: String,
    ): SChapter {
        val stored = chapters.getChapter(key = key, chapterPath = chapterPath)

        val chapter = SChapter.create()

        chapter.url = chapterPath
        stored?.let(chapter::fillFrom)

        return chapter
    }
}

// Extensions read the title or the cover of the work, and some give the same object back as its details. genres stays
// empty: an older extension that gives the object back with a new genre would keep the stored genres.
@Suppress("DEPRECATION")
private fun SManga.fillFrom(stored: SourceWorkDetails) {
    title = stored.title
    author = stored.author
    artist = stored.artist
    description = stored.description
    genre = stored.genres.takeIf { it.isNotEmpty() }?.joinToString()
    status = stored.status
    thumbnail_url = stored.thumbnailUrl
    update_strategy = UpdateStrategy.entries[stored.updateStrategy.ordinal]
    memo = memoOf(stored.memo)
}

// Older extensions read chapter_number, with -1 for no number, and scanlator, so both forms are filled.
@Suppress("DEPRECATION")
private fun SChapter.fillFrom(stored: ChapterRecord) {
    name = stored.title
    number =
        stored.chapterNumber
            ?.toBigDecimal()
            ?.stripTrailingZeros()
            ?.toPlainString()
    chapter_number = stored.chapterNumber?.toFloat() ?: -1f
    scanlator = stored.scanlator
    scanlators = listOfNotNull(stored.scanlator)
    date_upload = stored.dateUpload
    memo = memoOf(stored.memo)
}
