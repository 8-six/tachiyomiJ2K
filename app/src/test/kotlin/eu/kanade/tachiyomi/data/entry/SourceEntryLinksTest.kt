package eu.kanade.tachiyomi.data.entry

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import eu.kanade.tachiyomi.core.data.MergeRepository
import eu.kanade.tachiyomi.core.data.merge.MergedChapterPath
import eu.kanade.tachiyomi.core.database.TachiDatabase
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.data.source.UnstoredSourceEntries
import eu.kanade.tachiyomi.extension.SourceRegistry
import eu.kanade.tachiyomi.feature.manga.state.EntryLinkChapter
import eu.kanade.tachiyomi.source.model.SChapter
import eu.kanade.tachiyomi.source.model.SManga
import eu.kanade.tachiyomi.source.online.HttpSource
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SourceEntryLinksTest {
    private val driver = openDriver()
    private val database = TachiDatabase(driver)
    private val dispatcher = UnconfinedTestDispatcher()
    private val merges = MergeRepository(database = database, ioDispatcher = dispatcher)
    private val first = WorkKey(sourceId = 1L, path = "/first")
    private val second = WorkKey(sourceId = 2L, path = "/second")
    private val links =
        SourceEntryLinks(
            entries = UnstoredSourceEntries,
            registry =
                SourceRegistry().apply {
                    replace(owner = "pkg", sources = listOf(SiteSource(id = 1L), SiteSource(id = 2L)))
                },
            merges = merges,
            ioDispatcher = dispatcher,
        )

    @AfterEach
    fun close() {
        driver.close()
    }

    @Test
    fun `a merged work opens on the source its details come from`() =
        runTest {
            val merged = merged()

            assertEquals("https://1.example/first", links.workUrl(merged))

            val members = merges.getMembers(merged)

            merges.replaceMembers(
                mergeKey = merged,
                members = members.map { member -> member.copy(isInfo = member.memberKey == second) },
            )

            assertEquals("https://2.example/second", links.workUrl(merged))
            assertEquals("https://1.example/first", links.workUrl(first))
        }

    @Test
    fun `a merged chapter opens on the source that has it`() =
        runTest {
            val chapter =
                EntryLinkChapter(
                    path = MergedChapterPath.encode(memberKey = second, chapterPath = "/c1"),
                    title = "Chapter 1",
                    chapterNumber = 1.0,
                )

            assertEquals("https://2.example/c1", links.chapterUrl(key = merged(), chapter = chapter))
        }

    private suspend fun merged(): WorkKey {
        listOf(first, second).forEach { key ->
            database.libraryQueries.insertWork(
                source_id = key.sourceId,
                path = key.path,
                title = "Work",
                kind = "MANGA",
                favorite = true,
                artist = null,
                author = null,
                description = null,
                status = 0,
                thumbnail_url = null,
                date_added = 0,
                chapter_flags = 0,
                viewer_flags = 0,
            )
        }

        return checkNotNull(merges.merge(baseKey = first, otherKey = second))
    }

    // Another class loader of the test run may have taken the driver's registration.
    private fun openDriver(): JdbcSqliteDriver {
        Class.forName("org.sqlite.JDBC")

        return JdbcSqliteDriver(url = JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema)
    }

    private class SiteSource(
        override val id: Long,
    ) : HttpSource() {
        override val name: String = "Site"

        @Suppress("OVERRIDE_DEPRECATION") // Abstract all the same.
        override val lang: String = "en"
        override val language: String = "en"
        override val supportsLatest: Boolean = false
        override val baseUrl: String = "https://$id.example"

        override fun getMangaUrl(manga: SManga): String = baseUrl + manga.url

        override fun getChapterUrl(chapter: SChapter): String = baseUrl + chapter.url
    }
}
