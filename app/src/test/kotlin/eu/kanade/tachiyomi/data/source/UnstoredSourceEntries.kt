package eu.kanade.tachiyomi.data.source

import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.source.model.SChapter
import eu.kanade.tachiyomi.source.model.SManga

/** [SourceEntries] for tests whose works are not in a database: each one carries only its path. */
internal object UnstoredSourceEntries : SourceEntries {
    override suspend fun work(key: WorkKey): SManga = SManga.create().also { manga -> manga.url = key.path }

    override suspend fun chapter(
        key: WorkKey,
        chapterPath: String,
    ): SChapter = SChapter.create().also { chapter -> chapter.url = chapterPath }
}
