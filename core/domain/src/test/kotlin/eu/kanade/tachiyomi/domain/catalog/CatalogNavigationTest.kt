package eu.kanade.tachiyomi.domain.catalog

import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.core.domain.WorkKey
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.EnumSource

class CatalogNavigationTest {
    @ParameterizedTest
    @EnumSource(MediaKind::class)
    fun `popular, latest and search paginate with page one on request changes`(kind: MediaKind) {
        val popular = request(kind = kind, section = CatalogSection.Popular)
        val first = item(kind = kind, path = "/1", title = "One")
        val second = item(kind = kind, path = "/2", title = "Two")
        val third = item(kind = kind, path = "/3", title = "Three")

        val loading = CatalogState(request = popular).reduce(CatalogEvent.RequestChanged(popular))
        val pageOne =
            loading.reduce(
                CatalogEvent.PageLoaded(page = 1, result = CatalogPage(items = listOf(first, second), hasMore = true)),
            )
        val loadingNext = pageOne.reduce(CatalogEvent.NextPageRequested)
        val pageTwo =
            loadingNext.reduce(
                CatalogEvent.PageLoaded(page = 2, result = CatalogPage(items = listOf(third), hasMore = false)),
            )
        val latest = request(kind = kind, section = CatalogSection.Latest)
        val search =
            request(
                kind = kind,
                section = CatalogSection.Search(query = "title"),
                filters = listOf(CatalogFilter(id = "genre", value = "Action")),
            )
        val changedToLatest = pageTwo.reduce(CatalogEvent.RequestChanged(latest))
        val loadedPage =
            changedToLatest.reduce(
                CatalogEvent.PageLoaded(
                    page = 1,
                    result = CatalogPage(items = listOf(first), hasMore = true),
                ),
            )
        val changedToSearch = loadedPage.reduce(CatalogEvent.RequestChanged(search))

        assertEquals(CatalogLoad.Loading(page = 1), loading.load)
        assertEquals(listOf("/1", "/2"), pageOne.entries.map { it.item.key.path })
        assertEquals(CatalogLoad.Loading(page = 2), loadingNext.load)
        assertEquals(listOf("/1", "/2", "/3"), pageTwo.entries.map { it.item.key.path })
        assertTrue(pageTwo.isEndOfList)
        assertEquals(latest, changedToLatest.request)
        assertEquals(emptyList<CatalogEntry>(), changedToLatest.entries)
        assertEquals(CatalogLoad.Loading(page = 1), changedToLatest.load)
        assertEquals(search, changedToSearch.request)
        assertEquals(emptyList<CatalogEntry>(), changedToSearch.entries)
        assertEquals(CatalogLoad.Loading(page = 1), changedToSearch.load)
    }

    @ParameterizedTest
    @EnumSource(MediaKind::class)
    fun `changing only filters restarts pagination`(kind: MediaKind) {
        val initial =
            request(
                kind = kind,
                filters = listOf(CatalogFilter(id = "status", value = "ongoing")),
            )
        val state =
            CatalogState(request = initial)
                .reduce(CatalogEvent.RequestChanged(initial))
                .reduce(CatalogEvent.PageLoaded(1, CatalogPage(listOf(item(kind, "/a")), hasMore = true)))
        val filtered =
            initial.copy(filters = listOf(CatalogFilter(id = "status", value = "completed")))

        val result = state.reduce(CatalogEvent.RequestChanged(filtered))

        assertEquals(filtered, result.request)
        assertTrue(result.entries.isEmpty())
        assertEquals(CatalogLoad.Loading(page = 1), result.load)
    }

    @ParameterizedTest
    @EnumSource(MediaKind::class)
    fun `items are deduplicated by source and url across and within pages`(kind: MediaKind) {
        val sourceId = 5L
        val first = item(kind = kind, sourceId = sourceId, path = "/shared", title = "First")
        val duplicateInPage = item(kind = kind, sourceId = sourceId, path = "/shared", title = "Duplicate")
        val duplicateNextPage = item(kind = kind, sourceId = sourceId, path = "/shared", title = "Again")
        val otherPath = item(kind = kind, sourceId = sourceId, path = "/other", title = "Other path")
        val otherSource = item(kind = kind, sourceId = sourceId + 1, path = "/shared", title = "Other source")
        val request = request(kind = kind, sourceId = sourceId)

        val pageOne =
            CatalogState(request = request)
                .reduce(CatalogEvent.RequestChanged(request))
                .reduce(
                    CatalogEvent.PageLoaded(
                        page = 1,
                        result =
                            CatalogPage(
                                items = listOf(first, duplicateInPage, otherSource),
                                hasMore = true,
                            ),
                    ),
                )
        val pageTwo =
            pageOne
                .reduce(CatalogEvent.NextPageRequested)
                .reduce(
                    CatalogEvent.PageLoaded(
                        page = 2,
                        result = CatalogPage(items = listOf(duplicateNextPage, otherPath), hasMore = false),
                    ),
                )

        assertEquals(
            listOf(
                first.key,
                otherSource.key,
                otherPath.key,
            ),
            pageTwo.entries.map { it.item.key },
        )
        assertEquals(listOf("First", "Other source", "Other path"), pageTwo.entries.map { it.item.title })
    }

    @ParameterizedTest
    @EnumSource(MediaKind::class)
    fun `library marking follows source and url identity and updates existing entries`(kind: MediaKind) {
        val inLibrary = item(kind = kind, sourceId = 1L, path = "/in")
        val otherSource = item(kind = kind, sourceId = 2L, path = "/in")
        val notInLibrary = item(kind = kind, sourceId = 1L, path = "/out")
        val request = request(kind = kind, sourceId = 1L)

        val loaded =
            CatalogState(request = request, libraryKeys = setOf(inLibrary.key))
                .reduce(CatalogEvent.RequestChanged(request))
                .reduce(
                    CatalogEvent.PageLoaded(
                        page = 1,
                        result = CatalogPage(items = listOf(inLibrary, otherSource, notInLibrary), hasMore = false),
                    ),
                )
        val updated =
            loaded.reduce(CatalogEvent.LibraryChanged(setOf(notInLibrary.key, otherSource.key)))

        assertEquals(listOf(true, false, false), loaded.entries.map { it.isInLibrary })
        assertEquals(listOf(false, true, true), updated.entries.map { it.isInLibrary })
        assertEquals(setOf(notInLibrary.key, otherSource.key), updated.libraryKeys)
    }

    @ParameterizedTest
    @EnumSource(MediaKind::class)
    fun `a failed page keeps entries and retries the same page`(kind: MediaKind) {
        val request = request(kind = kind)
        val first = item(kind = kind, path = "/1")
        val second = item(kind = kind, path = "/2")
        val failed =
            CatalogState(request = request)
                .reduce(CatalogEvent.RequestChanged(request))
                .reduce(CatalogEvent.PageLoaded(1, CatalogPage(listOf(first), hasMore = true)))
                .reduce(CatalogEvent.NextPageRequested)
                .reduce(CatalogEvent.PageFailed(page = 2, message = "Network failed"))

        val nextIgnored = failed.reduce(CatalogEvent.NextPageRequested)
        val retrying = failed.reduce(CatalogEvent.RetryRequested)
        val stale =
            retrying.reduce(
                CatalogEvent.PageLoaded(page = 3, result = CatalogPage(listOf(second), hasMore = true)),
            )
        val loaded =
            retrying.reduce(
                CatalogEvent.PageLoaded(page = 2, result = CatalogPage(listOf(second), hasMore = false)),
            )

        assertEquals(CatalogLoad.Failed(page = 2, message = "Network failed"), failed.load)
        assertEquals(listOf("/1"), failed.entries.map { it.item.key.path })
        assertEquals(1, failed.loadedPage)
        assertEquals(failed, nextIgnored)
        assertEquals(CatalogLoad.Loading(page = 2), retrying.load)
        assertEquals(retrying, stale)
        assertEquals(listOf("/1", "/2"), loaded.entries.map { it.item.key.path })
        assertEquals(CatalogLoad.Idle, loaded.load)
        assertTrue(loaded.isEndOfList)
    }

    @ParameterizedTest
    @EnumSource(MediaKind::class)
    fun `a failed page keeps the issue the webview can fix and a retry clears it`(kind: MediaKind) {
        val request = request(kind = kind)
        val failed =
            CatalogState(request = request)
                .reduce(CatalogEvent.RequestChanged(request))
                .reduce(CatalogEvent.PageFailed(page = 1, message = "", webIssue = CatalogWebIssue.CLOUDFLARE))

        assertEquals(CatalogLoad.Failed(page = 1, message = "", webIssue = CatalogWebIssue.CLOUDFLARE), failed.load)
        assertEquals(CatalogLoad.Loading(page = 1), failed.reduce(CatalogEvent.RetryRequested).load)
    }

    @ParameterizedTest
    @EnumSource(MediaKind::class)
    fun `end of list stops further pages and refresh resets state`(kind: MediaKind) {
        val request = request(kind = kind)
        val item = item(kind = kind, path = "/only")
        val ended =
            CatalogState(request = request)
                .reduce(CatalogEvent.RequestChanged(request))
                .reduce(CatalogEvent.PageLoaded(1, CatalogPage(listOf(item), hasMore = false)))
        val nextIgnored = ended.reduce(CatalogEvent.NextPageRequested)
        val refreshed = ended.reduce(CatalogEvent.RefreshRequested)

        assertTrue(ended.isEndOfList)
        assertEquals(ended, nextIgnored)
        assertFalse(refreshed.isEndOfList)
        assertTrue(refreshed.entries.isEmpty())
        assertEquals(0, refreshed.loadedPage)
        assertTrue(refreshed.hasMore)
        assertEquals(CatalogLoad.Loading(page = 1), refreshed.load)
    }
}

private fun request(
    kind: MediaKind,
    sourceId: Long = 1L,
    section: CatalogSection = CatalogSection.Popular,
    filters: List<CatalogFilter> = emptyList(),
): CatalogRequest =
    CatalogRequest(
        sourceId = sourceId,
        kind = kind,
        section = section,
        filters = filters,
    )

private fun item(
    kind: MediaKind,
    path: String,
    sourceId: Long = 1L,
    title: String = path,
): CatalogItem =
    CatalogItem(
        key = WorkKey(sourceId = sourceId, path = path),
        title = title,
        kind = kind,
    )
