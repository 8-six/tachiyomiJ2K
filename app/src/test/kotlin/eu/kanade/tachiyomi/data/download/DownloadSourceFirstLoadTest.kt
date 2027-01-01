package eu.kanade.tachiyomi.data.download

import android.app.Application
import eu.kanade.tachiyomi.core.download.ChapterContentSource
import eu.kanade.tachiyomi.core.download.DownloadChapter
import eu.kanade.tachiyomi.core.download.DownloadSource
import eu.kanade.tachiyomi.core.download.DownloadTarget
import eu.kanade.tachiyomi.core.download.DownloadWork
import eu.kanade.tachiyomi.data.source.UnstoredSourceEntries
import eu.kanade.tachiyomi.extension.SourceRegistry
import eu.kanade.tachiyomi.extension.novel.NovelTextSource
import eu.kanade.tachiyomi.network.NetworkHelper
import eu.kanade.tachiyomi.source.Source
import eu.kanade.tachiyomi.source.model.FilterList
import eu.kanade.tachiyomi.source.model.MangasPage
import eu.kanade.tachiyomi.source.model.SChapter
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
class DownloadSourceFirstLoadTest {
    private val application = RuntimeEnvironment.getApplication() as Application

    @Test
    fun `a download waits for the extensions that are still loading`() =
        runTest {
            val registry = SourceRegistry()
            val downloads =
                AppChapterDownloadSource(
                    entries = UnstoredSourceEntries,
                    application = application,
                    sources = registry,
                    networkHelper = NetworkHelper(application),
                    sourcesReady = { registry.replace("test", listOf(TextSource)) },
                    ioDispatcher = UnconfinedTestDispatcher(testScheduler),
                )
            val target =
                DownloadTarget(
                    work = DownloadWork(source = DownloadSource(TextSource.id, "Source"), path = "/w", title = "Work"),
                    chapter = DownloadChapter(path = "/c", title = "Chapter", scanlator = null, sourceOrder = 1L),
                )

            assertTrue(downloads.resolveContent(target) is ChapterContentSource.Novel)
        }

    private object TextSource : Source, NovelTextSource {
        override val id = 9_001L
        override val name = "Text"

        @Suppress("OVERRIDE_DEPRECATION") // Source.lang stays abstract in the extension ABI.
        override val lang = "en"
        override val supportsLatest = false

        override suspend fun getPopularManga(page: Int) = MangasPage(emptyList(), false)

        override suspend fun getLatestUpdates(page: Int) = MangasPage(emptyList(), false)

        override suspend fun getSearchManga(
            page: Int,
            query: String,
            filters: FilterList,
        ) = MangasPage(emptyList(), false)

        override suspend fun getChapterText(chapter: SChapter) = "<p>Text</p>"
    }
}
