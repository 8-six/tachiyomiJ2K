package eu.kanade.tachiyomi.data.source

import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import eu.kanade.tachiyomi.core.data.ChapterRecord
import eu.kanade.tachiyomi.core.data.ChapterRepository
import eu.kanade.tachiyomi.core.data.LibraryRepository
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.extension.memoOf
import eu.kanade.tachiyomi.source.model.SChapter
import eu.kanade.tachiyomi.source.model.SManga

/** [SourceEntries] filled from the database, as J2K hands its stored manga and chapters to a source. */
@Inject
@ContributesBinding(AppScope::class)
class StoredSourceEntries(
    private val library: LibraryRepository,
    private val chapters: ChapterRepository,
) : SourceEntries {
    override suspend fun work(key: WorkKey): SManga {
        val stored = library.getWorkMetadata(key)

        return SManga.create().also { manga ->
            manga.url = key.path
            manga.memo = memoOf(stored?.memo)
        }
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
