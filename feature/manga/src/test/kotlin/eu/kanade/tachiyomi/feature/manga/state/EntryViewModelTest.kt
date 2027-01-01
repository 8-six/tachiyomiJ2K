package eu.kanade.tachiyomi.feature.manga.state

import eu.kanade.tachiyomi.core.data.ChapterRecord
import eu.kanade.tachiyomi.core.testing.MainDispatcherExtension
import eu.kanade.tachiyomi.domain.catalog.CatalogWebIssue
import eu.kanade.tachiyomi.domain.chapter.ChapterSortOrder
import eu.kanade.tachiyomi.domain.chapter.ChapterTriState
import eu.kanade.tachiyomi.domain.chapter.ScanlatorEdit
import eu.kanade.tachiyomi.domain.download.ChapterDownload
import eu.kanade.tachiyomi.domain.download.ChapterDownloadAction
import eu.kanade.tachiyomi.domain.download.ChapterDownloadStatus
import eu.kanade.tachiyomi.domain.library.SmartMergeMode
import eu.kanade.tachiyomi.domain.library.update.SourceChapter
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.RegisterExtension

private const val ACCENT = 0x336699

@OptIn(ExperimentalCoroutinesApi::class)
class EntryViewModelTest {
    @RegisterExtension
    @JvmField
    val main = MainDispatcherExtension()

    private val stored =
        listOf(
            StoredChapter(path = "/3", sourceOrder = 0L, number = 3.0),
            StoredChapter(path = "/2", sourceOrder = 1L, number = 2.0),
            StoredChapter(path = "/1", sourceOrder = 2L, number = 1.0),
        )

    @Test
    fun `opening a work without chapters fetches them from its source`() =
        runTest(main.testDispatcher) {
            withFixture(this) {
                source.chapters =
                    listOf(
                        SourceChapter(path = "/2", title = "Chapter 2", chapterNumber = 2.0),
                        SourceChapter(path = "/1", title = "Chapter 1", chapterNumber = 1.0),
                    )

                val viewModel = viewModel()
                val state = viewModel.state.value

                assertEquals(1, source.calls)
                assertFalse(state.isRefreshing)
                assertNull(state.message)
                assertEquals(listOf("/2", "/1"), state.chapters.map { it.path })
                assertEquals("/1", state.readingTarget?.chapterPath)
            }
        }

    @Test
    fun `a failed refresh keeps the list and says why`() =
        runTest(main.testDispatcher) {
            withFixture(this) {
                seeded()
                val viewModel = viewModel()

                source.failure = IllegalStateException("HTTP error 503: Service unavailable")
                viewModel.onWorkEvent(EntryWorkEvent.Refreshed)
                advanceUntilIdle()

                assertEquals(
                    EntryMessage.RefreshFailed(reason = "Service unavailable", hasWebView = true),
                    viewModel.state.value.message,
                )
                assertEquals(3, viewModel.state.value.chapters.size)

                viewModel.onWorkEvent(EntryWorkEvent.MessageShown)
                source.isInstalled = false
                viewModel.onWorkEvent(EntryWorkEvent.Refreshed)
                advanceUntilIdle()

                assertEquals(EntryMessage.SourceUnavailable, viewModel.state.value.message)
            }
        }

    @Test
    fun `a refresh the user asked for gets the picture again and follows the trackers`() =
        runTest(main.testDispatcher) {
            withFixture(this) {
                seeded()
                metadata.isFollowed = true

                val viewModel = viewModel()

                assertEquals(0, metadata.follows)
                assertTrue(reloadedCovers.isEmpty())

                source.chapters = listOf(SourceChapter(path = "/3", title = "Chapter 3", chapterNumber = 3.0))
                viewModel.onWorkEvent(EntryWorkEvent.Refreshed)
                advanceUntilIdle()

                assertEquals(1, metadata.follows)
                assertEquals(1, reloadedCovers.size)
                assertEquals(
                    1,
                    viewModel.state.value.header.cover
                        ?.sourceRevision,
                )
                assertFalse(viewModel.state.value.isAskingTrackers)

                source.failure = IllegalStateException("HTTP error 503: Service unavailable")
                viewModel.onWorkEvent(EntryWorkEvent.Refreshed)
                advanceUntilIdle()

                assertEquals(1, metadata.follows)
            }
        }

    @Test
    fun `a refresh that drops a downloaded chapter asks, and the remembered answer is used next time`() =
        runTest(main.testDispatcher) {
            withFixture(this) {
                seeded()
                downloads.states.value =
                    mapOf(
                        "/2" to ChapterDownload(ChapterDownloadStatus.DOWNLOADED),
                        "/1" to ChapterDownload(ChapterDownloadStatus.DOWNLOADED),
                    )
                val viewModel = viewModel()

                source.chapters =
                    listOf(
                        SourceChapter(path = "/3", title = "Chapter 3", chapterNumber = 3.0),
                        SourceChapter(path = "/1", title = "Chapter 1", chapterNumber = 1.0),
                    )
                viewModel.onWorkEvent(EntryWorkEvent.Refreshed)
                advanceUntilIdle()

                assertEquals(
                    listOf("/2"),
                    viewModel.state.value.removedDownloads
                        ?.paths,
                )
                assertTrue(downloads.removed.isEmpty())

                viewModel.onWorkEvent(
                    EntryWorkEvent.RemovedDownloadsAnswered(isDeleted = true, isRemembered = true),
                )
                advanceUntilIdle()

                assertNull(viewModel.state.value.removedDownloads)
                assertEquals(listOf(listOf("/2")), downloads.removed)

                source.chapters = listOf(SourceChapter(path = "/3", title = "Chapter 3", chapterNumber = 3.0))
                viewModel.onWorkEvent(EntryWorkEvent.Refreshed)
                advanceUntilIdle()

                assertNull(viewModel.state.value.removedDownloads)
                assertEquals(listOf(listOf("/2"), listOf("/1")), downloads.removed)
            }
        }

    @Test
    fun `read marks cover one chapter or every one before it`() =
        runTest(main.testDispatcher) {
            withFixture(this) {
                seeded()
                val viewModel = viewModel()

                viewModel.onChapterEvent(EntryChapterEvent.ReadToggled("/3"))
                advanceUntilIdle()
                viewModel.onWorkEvent(EntryWorkEvent.MessageShown)
                advanceUntilIdle()

                assertEquals(setOf("/3"), readPaths())

                viewModel.onChapterEvent(EntryChapterEvent.PreviousMarked(path = "/3", isRead = true))
                advanceUntilIdle()

                assertEquals(setOf("/1", "/2", "/3"), readPaths())
                assertNull(viewModel.state.value.readingTarget)

                viewModel.onChapterEvent(EntryChapterEvent.PreviousMarked(path = "/2", isRead = false))
                advanceUntilIdle()

                assertEquals(setOf("/2", "/3"), readPaths())
                assertEquals(
                    "/1",
                    viewModel.state.value.readingTarget
                        ?.chapterPath,
                )
                // Only marks that make chapters read reach the trackers.
                assertEquals(listOf(listOf("/3"), listOf("/1", "/2")), tracking.markedRead)
            }
        }

    @Test
    fun `marking read deletes downloads when that setting is on, keeping bookmarked ones`() =
        runTest(main.testDispatcher) {
            withFixture(this) {
                seeded(bookmarked = "/2")
                preferences.removeAfterMarkedAsRead().set(true)
                downloads.states.value =
                    stored.associate { chapter ->
                        chapter.path to ChapterDownload(status = ChapterDownloadStatus.DOWNLOADED)
                    }

                val viewModel = viewModel()

                viewModel.onChapterEvent(EntryChapterEvent.PreviousMarked(path = "/3", isRead = true))
                advanceUntilIdle()

                assertEquals(listOf(listOf("/1") to ChapterDownloadAction.DELETE), downloads.runs)
            }
        }

    @Test
    fun `bookmarks keep their color and a color bookmarks the chapter`() =
        runTest(main.testDispatcher) {
            withFixture(this) {
                seeded()
                val viewModel = viewModel()

                viewModel.onChapterEvent(EntryChapterEvent.BookmarkColorSet(path = "/2", color = RED))
                advanceUntilIdle()

                assertEquals(true to RED, bookmark("/2"))
                assertEquals(
                    RED,
                    viewModel.state.value.chapters
                        .single { it.path == "/2" }
                        .bookmarkColor,
                )

                viewModel.onChapterEvent(EntryChapterEvent.BookmarkToggled("/2"))
                advanceUntilIdle()

                assertEquals(false to RED, bookmark("/2"))
            }
        }

    @Test
    fun `download actions go to the download queue and its states reach the rows`() =
        runTest(main.testDispatcher) {
            withFixture(this) {
                seeded()
                val viewModel = viewModel()

                viewModel
                    .onChapterEvent(
                        EntryChapterEvent.DownloadRequested(path = "/1", action = ChapterDownloadAction.DOWNLOAD),
                    )
                downloads.states.value = mapOf("/1" to ChapterDownload(ChapterDownloadStatus.QUEUED))
                advanceUntilIdle()

                assertEquals(listOf(listOf("/1") to ChapterDownloadAction.DOWNLOAD), downloads.runs)
                assertEquals(
                    ChapterDownloadStatus.QUEUED,
                    viewModel.state.value.chapters
                        .single { it.path == "/1" }
                        .download
                        ?.status,
                )
            }
        }

    @Test
    fun `a refresh the webview can fix opens the work's page and refreshes once on return`() =
        runTest(main.testDispatcher) {
            withFixture(this) {
                seeded()
                val viewModel = viewModel()
                val opened = source.calls

                source.failure = IllegalStateException("HTTP error 403: Forbidden")
                webIssue = CatalogWebIssue.CLOUDFLARE
                viewModel.onWorkEvent(EntryWorkEvent.Refreshed)
                advanceUntilIdle()

                assertEquals(
                    EntryMessage.RefreshFailed(
                        reason = "Forbidden",
                        webIssue = CatalogWebIssue.CLOUDFLARE,
                        hasWebView = true,
                    ),
                    viewModel.state.value.message,
                )

                viewModel.onWorkEvent(EntryWorkEvent.MessageShown)
                viewModel.onWorkEvent(EntryWorkEvent.RefreshWebViewOpened)
                advanceUntilIdle()

                assertEquals(
                    EntryLink(url = "https://example.org/blue", isShare = false, isWebView = true),
                    viewModel.state.value.link,
                )

                source.failure = null
                viewModel.onWorkEvent(EntryWorkEvent.LinkHandled)
                viewModel.onEvent(EntryEvent.Resumed)
                advanceUntilIdle()

                assertEquals(opened + 2, source.calls)
                assertNull(viewModel.state.value.message)

                viewModel.onEvent(EntryEvent.Resumed)
                advanceUntilIdle()

                assertEquals(opened + 2, source.calls)
            }
        }

    @Test
    fun `showing the screen again without the webview does not refresh`() =
        runTest(main.testDispatcher) {
            withFixture(this) {
                seeded()
                val viewModel = viewModel()
                val calls = source.calls

                viewModel.onEvent(EntryEvent.Resumed)
                advanceUntilIdle()

                assertEquals(calls, source.calls)
            }
        }

    @Test
    fun `a refresh without a connection offers no webview, which would fail too`() =
        runTest(main.testDispatcher) {
            withFixture(this) {
                seeded()
                val viewModel = viewModel()

                source.failure = IllegalStateException("Failed to connect to example.org/203.0.113.7:443")
                webIssue = CatalogWebIssue.NETWORK
                viewModel.onWorkEvent(EntryWorkEvent.Refreshed)
                advanceUntilIdle()

                assertEquals(
                    EntryMessage.RefreshFailed(
                        reason = "Failed to connect to example.org/203.0.113.7:443",
                        webIssue = CatalogWebIssue.NETWORK,
                    ),
                    viewModel.state.value.message,
                )
            }
        }

    @Test
    fun `a local work's failed refresh offers no webview`() =
        runTest(main.testDispatcher) {
            withFixture(this, sourceId = 0L) {
                seeded()
                val viewModel = viewModel()

                source.failure = IllegalStateException("broken folder")
                viewModel.onWorkEvent(EntryWorkEvent.Refreshed)
                advanceUntilIdle()

                assertEquals(EntryMessage.RefreshFailed(reason = "broken folder"), viewModel.state.value.message)
            }
        }

    @Test
    fun `share and open in browser hand the source's address to the screen once`() =
        runTest(main.testDispatcher) {
            withFixture(this) {
                seeded()
                links.chapterUrls["/1"] = "https://example.org/blue/1"
                val viewModel = viewModel()

                viewModel.onWorkEvent(EntryWorkEvent.Shared)
                advanceUntilIdle()

                assertEquals(EntryLink(url = "https://example.org/blue", isShare = true), viewModel.state.value.link)

                // The work's own page opens in the WebView, as J2K's header button does.
                viewModel.onWorkEvent(EntryWorkEvent.LinkHandled)
                viewModel.onWorkEvent(EntryWorkEvent.OpenedInBrowser)
                advanceUntilIdle()

                assertEquals(
                    EntryLink(url = "https://example.org/blue", isShare = false, isWebView = true),
                    viewModel.state.value.link,
                )

                viewModel.onWorkEvent(EntryWorkEvent.LinkHandled)
                viewModel.onChapterEvent(EntryChapterEvent.OpenedInBrowser("/1"))
                advanceUntilIdle()

                assertEquals(
                    EntryLink(url = "https://example.org/blue/1", isShare = false, isWebView = true),
                    viewModel.state.value.link,
                )

                viewModel.onWorkEvent(EntryWorkEvent.LinkHandled)
                viewModel.onChapterEvent(EntryChapterEvent.Shared("/2"))
                advanceUntilIdle()

                assertNull(viewModel.state.value.link)
                assertEquals(EntryMessage.LinkUnavailable, viewModel.state.value.message)
            }
        }

    @Test
    fun `removing from the library can be undone`() =
        runTest(main.testDispatcher) {
            withFixture(this) {
                seeded()
                val viewModel = viewModel()

                viewModel.onWorkEvent(EntryWorkEvent.FavoriteToggled)
                advanceUntilIdle()

                assertFalse(viewModel.state.value.isFavorite)
                assertEquals(EntryMessage.RemovedFromLibrary, viewModel.state.value.message)

                viewModel.onWorkEvent(EntryWorkEvent.RemovalUndone)
                advanceUntilIdle()

                assertTrue(viewModel.state.value.isFavorite)
            }
        }

    @Test
    fun `adding goes to the default category or asks for one`() =
        runTest(main.testDispatcher) {
            withFixture(this) {
                seeded()
                insertCategory(name = "Reading", order = 0L)
                insertCategory(name = "Later", order = 1L)
                val viewModel = viewModel()

                viewModel.onWorkEvent(EntryWorkEvent.FavoriteToggled)
                viewModel.onWorkEvent(EntryWorkEvent.MessageShown)
                advanceUntilIdle()
                preferences.defaultCategory().set(categoryId("Later").toInt())
                viewModel.onWorkEvent(EntryWorkEvent.FavoriteToggled)
                advanceUntilIdle()

                assertTrue(viewModel.state.value.isFavorite)
                assertEquals(listOf("Later"), categoryNames())

                viewModel.onWorkEvent(EntryWorkEvent.FavoriteToggled)
                advanceUntilIdle()
                preferences.defaultCategory().set(-1)
                viewModel.onWorkEvent(EntryWorkEvent.FavoriteToggled)
                advanceUntilIdle()

                assertEquals(
                    listOf("Reading", "Later"),
                    viewModel.state.value.categoryPick
                        ?.names,
                )
                assertFalse(viewModel.state.value.isFavorite)

                viewModel.onWorkEvent(EntryWorkEvent.CategoriesPicked(setOf("Reading")))
                advanceUntilIdle()

                assertNull(viewModel.state.value.categoryPick)
                assertTrue(viewModel.state.value.isFavorite)
                assertEquals(listOf("Reading"), categoryNames())
            }
        }

    @Test
    fun `the read button stays where it was dragged, for every work`() =
        runTest(main.testDispatcher) {
            withFixture(this) {
                seeded()
                val viewModel = viewModel()

                assertEquals(ReadButtonSide.END, viewModel.state.value.readButtonSide)

                viewModel.onListEvent(EntryListEvent.ReadButtonMoved(ReadButtonSide.START))
                advanceUntilIdle()

                assertEquals(ReadButtonSide.START, viewModel.state.value.readButtonSide)
                assertEquals(ReadButtonSide.START, viewModel().state.value.readButtonSide)
            }
        }

    @Test
    fun `sort and filters stay with the work until set as default`() =
        runTest(main.testDispatcher) {
            withFixture(this) {
                seeded()
                val viewModel = viewModel()

                viewModel.onListEvent(EntryListEvent.SortChanged(sort = ChapterSortOrder.NUMBER, isDescending = false))
                advanceUntilIdle()

                assertEquals(
                    listOf("/1", "/2", "/3"),
                    viewModel.state.value.chapters
                        .map { it.path },
                )
                assertTrue(viewModel.state.value.listSettings.isLocalSort)

                viewModel.onListEvent(EntryListEvent.SortSetAsDefault)
                advanceUntilIdle()

                assertFalse(viewModel.state.value.listSettings.isLocalSort)
                assertFalse(preferences.chaptersDescAsDefault().get())
                assertEquals(
                    listOf("/1", "/2", "/3"),
                    viewModel.state.value.chapters
                        .map { it.path },
                )

                viewModel.onChapterEvent(EntryChapterEvent.ReadToggled("/1"))
                viewModel
                    .onListEvent(
                        EntryListEvent
                            .FilterChanged(filter = EntryChapterFilter.UNREAD, state = ChapterTriState.INCLUDE),
                    )
                advanceUntilIdle()

                assertEquals(
                    listOf("/2", "/3"),
                    viewModel.state.value.chapters
                        .map { it.path },
                )

                viewModel.onListEvent(EntryListEvent.FiltersReset)
                advanceUntilIdle()

                assertEquals(3, viewModel.state.value.chapters.size)
                assertFalse(viewModel.state.value.listSettings.isLocalFilter)
            }
        }

    @Test
    fun `scanlator choices are stored with the work`() =
        runTest(main.testDispatcher) {
            withFixture(this) {
                insertChapter(StoredChapter(path = "/a", sourceOrder = 0L, number = 1.0, scanlator = "Alpha"))
                insertChapter(StoredChapter(path = "/b", sourceOrder = 1L, number = 2.0, scanlator = "Beta"))
                markInitialized()
                val viewModel = viewModel()

                viewModel.onListEvent(
                    EntryListEvent.ScanlatorsSaved(
                        ScanlatorEdit(
                            mergeMode = SmartMergeMode.DISABLED,
                            priority = listOf("Beta", "Alpha"),
                            hidden = setOf("Alpha"),
                        ),
                    ),
                )
                advanceUntilIdle()

                val scanlators = viewModel.state.value.scanlators
                val metadata = checkNotNull(library.getWorkMetadata(key))

                assertEquals(
                    listOf("/b"),
                    viewModel.state.value.chapters
                        .map { it.path },
                )
                assertEquals(
                    EntryScanlators(
                        order = listOf("Beta", "Alpha"),
                        hidden = setOf("Alpha"),
                        mergeMode = SmartMergeMode.DISABLED,
                    ),
                    scanlators,
                )
                assertEquals("Alpha", metadata.filteredScanlators)
            }
        }

    private fun EntryFixture.seeded(bookmarked: String? = null) {
        stored.forEach { chapter -> insertChapter(chapter.copy(isBookmarked = chapter.path == bookmarked)) }
        markInitialized()
    }

    private suspend fun EntryFixture.readPaths(): Set<String> =
        chapters.getChapters(key).filter(ChapterRecord::isRead).mapTo(mutableSetOf()) { it.path }

    private suspend fun EntryFixture.bookmark(path: String): Pair<Boolean, Int> {
        val chapter = checkNotNull(chapters.getChapter(key = key, chapterPath = path))

        return chapter.isBookmarked to chapter.bookmarkColor
    }

    @Test
    fun `a work opened again has its cover color from the first frame`() =
        runTest(main.testDispatcher) {
            withFixture(this) {
                markInitialized()
                val preview = EntryPreview(title = "Blue Period", coverUrl = "cover://blue")

                viewModel(preview).onWorkEvent(EntryWorkEvent.CoverAccentRead(ACCENT))

                assertEquals(ACCENT, viewModel(preview).state.value.coverAccent)
            }
        }

    private companion object {
        const val RED = 0xFFE53935.toInt()
    }
}
