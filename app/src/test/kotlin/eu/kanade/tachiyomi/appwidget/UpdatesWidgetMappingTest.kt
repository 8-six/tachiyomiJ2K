package eu.kanade.tachiyomi.appwidget

import eu.kanade.tachiyomi.core.data.recents.RecentsChapter
import eu.kanade.tachiyomi.core.data.recents.RecentsUpdate
import eu.kanade.tachiyomi.core.data.recents.RecentsWork
import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.core.domain.WorkKey
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class UpdatesWidgetMappingTest {
    private fun update(
        path: String,
        chapter: String = "/c1",
        isFavorite: Boolean = true,
    ) = RecentsUpdate(
        work =
            RecentsWork(
                id = path.hashCode().toLong(),
                key = WorkKey(sourceId = 1L, path = path),
                title = "Title $path",
                kind = MediaKind.MANGA,
                coverUrl = "https://covers/$path",
                isFavorite = isFavorite,
            ),
        chapter =
            RecentsChapter(
                path = chapter,
                title = chapter,
                number = 1.0,
                sourceOrder = 0L,
                isRead = false,
                isBookmarked = false,
                scanlator = null,
                dateFetch = 0L,
                dateUpload = 0L,
                pagesLeft = 0L,
            ),
    )

    private fun cell(path: String) =
        UpdatesWidgetCell(
            key = WorkKey(sourceId = 1L, path = path),
            title = "Title $path",
            coverUrl = "https://covers/$path",
        )

    @Test
    fun `a locked app shows no covers`() {
        val state = updatesWidgetState(isLocked = true, updates = listOf(update("/a")), maxCells = 4)

        assertEquals(UpdatesWidgetState.Locked, state)
    }

    @Test
    fun `each work takes one cell, newest update first, up to the cell count`() {
        val updates =
            listOf(
                update(path = "/a", chapter = "/c2"),
                update(path = "/a", chapter = "/c1"),
                update("/b"),
                update("/c"),
                update("/d"),
            )

        val state = updatesWidgetState(isLocked = false, updates = updates, maxCells = 3)

        assertEquals(
            UpdatesWidgetState.Covers(
                listOf(
                    cell("/a"),
                    cell("/b"),
                    cell("/c"),
                ),
            ),
            state,
        )
    }

    @Test
    fun `works out of the library and an empty list leave no cells`() {
        val state =
            updatesWidgetState(isLocked = false, updates = listOf(update("/a", isFavorite = false)), maxCells = 4)

        assertEquals(UpdatesWidgetState.Covers(emptyList()), state)
    }

    @Test
    fun `the grid fits J2K's cover cells and keeps at least one`() {
        assertEquals(
            UpdatesWidgetGrid(rows = 2, columns = 4),
            UpdatesWidgetGrid.fitting(widthDp = 256f, heightDp = 190f),
        )
        assertEquals(UpdatesWidgetGrid(rows = 1, columns = 1), UpdatesWidgetGrid.fitting(widthDp = 10f, heightDp = 10f))
    }

    @Test
    fun `a large widget stops at J2K's cell limit`() {
        val grid = UpdatesWidgetGrid.fitting(widthDp = 2000f, heightDp = 2000f)

        assertEquals(UpdatesWidgetGrid(rows = 4, columns = 5), grid)
    }
}
