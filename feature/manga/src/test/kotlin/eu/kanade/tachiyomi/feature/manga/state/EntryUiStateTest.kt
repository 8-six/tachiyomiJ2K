package eu.kanade.tachiyomi.feature.manga.state

import eu.kanade.tachiyomi.core.domain.Chapter
import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.core.domain.ReadingPosition
import eu.kanade.tachiyomi.core.domain.Work
import eu.kanade.tachiyomi.core.domain.WorkChapters
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.domain.chapter.ChapterFlags
import eu.kanade.tachiyomi.domain.chapter.ChapterListSettings
import eu.kanade.tachiyomi.domain.chapter.ChapterSortOrder
import eu.kanade.tachiyomi.domain.chapter.ChapterTriState
import eu.kanade.tachiyomi.domain.chapter.ScanlatorSettings
import eu.kanade.tachiyomi.domain.download.ChapterDownload
import eu.kanade.tachiyomi.domain.download.ChapterDownloadAction
import eu.kanade.tachiyomi.domain.download.ChapterDownloadStatus
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertSame
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class EntryUiStateTest {
    private val work =
        Work(
            key = WorkKey(sourceId = 1L, path = "/w"),
            title = "Blue Period",
            kind = MediaKind.MANGA,
            isFavorite = true,
        )
    private val newest = chapter(path = "/3", sourceOrder = 0L, number = 3.0)
    private val middle = chapter(path = "/2", sourceOrder = 1L, number = 2.0, isRead = true)
    private val oldest = chapter(path = "/1", sourceOrder = 2L, number = 1.0, position = ReadingPosition.Page(4))

    @Test
    fun `loaded entry lists the newest chapter first with its progress`() {
        val state = loaded(chapters = listOf(middle, newest, oldest))

        assertEquals(false, state.isLoading)
        assertEquals("Blue Period", state.title)
        assertTrue(state.isFavorite)
        assertEquals(
            listOf(
                EntryChapterRow(path = "/3", title = "Chapter 3", isRead = false, position = 0, number = "3"),
                EntryChapterRow(path = "/2", title = "Chapter 2", isRead = true, position = 0, number = "2"),
                EntryChapterRow(path = "/1", title = "Chapter 1", isRead = false, position = 4, number = "1"),
            ),
            state.chapters,
        )
        assertEquals(EntryListSettings(), state.listSettings)
    }

    @Test
    fun `the reading target is the first unread chapter in reading order`() {
        val state = loaded(chapters = listOf(middle, newest, oldest))

        // Chapter 1 stopped on page 5, so the button continues it rather than starting chapter 3.
        assertEquals(EntryReadingTarget(chapterPath = "/1", number = "1", isResume = true), state.readingTarget)

        val untouched = loaded(chapters = listOf(newest, oldest.copy(position = ReadingPosition.Page(0))))

        assertEquals(
            EntryReadingTarget(chapterPath = "/1", number = "1", isResume = false, isFirst = true),
            untouched.readingTarget,
        )
        assertNull(loaded(chapters = listOf(middle)).readingTarget)
    }

    @Test
    fun `the work's own sort and filter flags shape the list`() {
        val sorted =
            ChapterFlags.withSort(
                flags = 0,
                sort = ChapterSortOrder.NUMBER,
                isDescending = false,
                defaults = ChapterListSettings(),
            )
        val flags =
            ChapterFlags.withFilters(
                flags = sorted,
                unread = ChapterTriState.INCLUDE,
                downloaded = ChapterTriState.ANY,
                bookmarked = ChapterTriState.ANY,
                defaults = ChapterListSettings(),
            )
        val state = loaded(chapters = listOf(middle, newest, oldest), flags = flags)

        assertEquals(listOf("/1", "/3"), state.chapters.map { it.path })
        assertTrue(state.listSettings.isLocalSort)
        assertTrue(state.listSettings.isLocalFilter)
        assertEquals(ChapterTriState.INCLUDE, state.listSettings.shown.unread)
    }

    @Test
    fun `global defaults apply while the work has no flags of its own`() {
        val defaults = ChapterListSettings(isDescending = false, isTitleHidden = true)
        val state = loaded(chapters = listOf(middle, newest, oldest), defaults = defaults)

        assertEquals(listOf("/1", "/2", "/3"), state.chapters.map { it.path })
        assertTrue(state.listSettings.shown.isTitleHidden)
        assertFalse(state.listSettings.isLocalSort)
    }

    @Test
    fun `hidden scanlators leave the list and the sheet lists groups by priority`() {
        val alpha = newest.copy(scanlator = "Alpha")
        val beta = middle.copy(scanlator = "Beta")
        val state =
            loaded(
                chapters = listOf(alpha, beta, oldest.copy(scanlator = "Alpha")),
                scanlators = ScanlatorSettings(hidden = setOf("Alpha"), priority = listOf("Beta")),
            )

        assertEquals(listOf("/2"), state.chapters.map { it.path })
        assertEquals(listOf("Beta", "Alpha"), state.scanlators.order)
        assertEquals(setOf("Alpha"), state.scanlators.hidden)
        assertEquals(2, state.filteredOut)
    }

    @Test
    fun `download states reach the rows and the downloaded filter`() {
        val flags =
            ChapterFlags.withFilters(
                flags = 0,
                unread = ChapterTriState.ANY,
                downloaded = ChapterTriState.INCLUDE,
                bookmarked = ChapterTriState.ANY,
                defaults = ChapterListSettings(),
            )
        val downloaded = ChapterDownload(status = ChapterDownloadStatus.DOWNLOADED)
        val state =
            loaded(chapters = listOf(middle, newest, oldest), flags = flags)
                .reduce(EntryEvent.DownloadsChanged(mapOf("/2" to downloaded)))

        assertEquals(listOf("/2"), state.chapters.map { it.path })
        assertEquals(downloaded, state.chapters.single().download)
        assertEquals(listOf(ChapterDownloadAction.DELETE), downloaded.actions)
    }

    @Test
    fun `a download's progress replaces only its own row`() {
        val running = { progress: Float ->
            mapOf("/2" to ChapterDownload(status = ChapterDownloadStatus.DOWNLOADING, progress = progress))
        }

        val before =
            loaded(chapters = listOf(middle, newest, oldest)).reduce(EntryEvent.DownloadsChanged(running(0.1f)))

        val after = before.reduce(EntryEvent.DownloadsChanged(running(0.2f)))

        assertEquals(running(0.2f)["/2"], after.chapters.single { row -> row.path == "/2" }.download)
        before.chapters.zip(after.chapters).filter { (row, _) -> row.path != "/2" }.forEach { (old, new) ->
            assertSame(old, new)
        }

        assertSame(after.chapters, after.reduce(EntryEvent.DownloadsChanged(running(0.2f))).chapters)
    }

    @Test
    fun `a list built before the latest progress takes the current download states`() {
        val state = loaded(chapters = listOf(newest))
        val source = checkNotNull(state.source)
        val stale = buildChapterList(source, emptyMap())
        val running = mapOf(newest.path to ChapterDownload(ChapterDownloadStatus.DOWNLOADING, progress = 0.5f))

        val after =
            state
                .reduce(EntryEvent.DownloadsChanged(running))
                .reduce(EntryEvent.Loaded(source = source, list = stale))

        assertEquals(running[newest.path], after.chapters.single().download)
    }

    @Test
    fun `an edited title replaces the source one`() {
        val state =
            EntryUiState().reduce(
                EntryEvent.Loaded(EntrySource(entry = WorkChapters(work = work, chapters = emptyList()), title = "Ao")),
            )

        assertEquals("Ao", state.title)
    }

    @Test
    fun `one-time events show and clear`() {
        val base = loaded(chapters = listOf(newest))
        val pick = EntryCategoryPick(names = listOf("Reading"))
        val link = EntryLink(url = "https://example.org", isShare = true)

        val refreshing = base.reduce(EntryEvent.RefreshStarted())

        assertTrue(refreshing.isRefreshing)

        val failed = refreshing.reduce(EntryEvent.RefreshFinished(EntryMessage.SourceUnavailable))

        assertFalse(failed.isRefreshing)
        assertEquals(EntryMessage.SourceUnavailable, failed.message)
        assertNull(failed.reduce(EntryEvent.MessageShown).message)

        assertEquals(pick, base.reduce(EntryEvent.CategoryPickOpened(pick)).categoryPick)
        assertNull(base.reduce(EntryEvent.CategoryPickOpened(pick)).reduce(EntryEvent.CategoryPickClosed).categoryPick)
        assertEquals(link, base.reduce(EntryEvent.LinkReady(link)).link)
        assertNull(base.reduce(EntryEvent.LinkReady(link)).reduce(EntryEvent.LinkHandled).link)
    }

    @Test
    fun `missing entry and resume events update the state`() {
        val loaded = loaded(chapters = listOf(newest))

        assertEquals(EntryUiState(isLoading = false, isMissing = true), loaded.reduce(EntryEvent.Missing))
        assertEquals(loaded, loaded.reduce(EntryEvent.Resumed))
        assertEquals(EntryUiState(), EntryUiState().reduce(EntryEvent.Resumed))
    }

    private fun loaded(
        chapters: List<Chapter>,
        flags: Int = 0,
        defaults: ChapterListSettings = ChapterListSettings(),
        scanlators: ScanlatorSettings = ScanlatorSettings(),
    ): EntryUiState =
        EntryUiState().reduce(
            EntryEvent.Loaded(
                EntrySource(
                    entry = WorkChapters(work = work, chapters = chapters),
                    chapterFlags = flags,
                    scanlators = scanlators,
                    defaults = defaults,
                ),
            ),
        )

    private fun chapter(
        path: String,
        sourceOrder: Long,
        number: Double,
        isRead: Boolean = false,
        position: ReadingPosition = ReadingPosition.Page(0),
    ): Chapter =
        Chapter(
            path = path,
            title = "Chapter ${path.removePrefix("/")}",
            sourceOrder = sourceOrder,
            position = position,
            isRead = isRead,
            isBookmarked = false,
            chapterNumber = number,
        )
}
