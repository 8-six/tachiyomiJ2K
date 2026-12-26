package eu.kanade.tachiyomi.ui.navigation

import androidx.navigation3.runtime.NavKey
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.core.ui.transition.TachiSharedTransitionDirection
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ReaderTransitionTest {
    private val sourceId = 7L
    private val workPath = "/work"

    @Test
    fun `a chapter row returns to the chapter being read when it was visible`() {
        val route =
            MangaReaderRoute(
                sourceId = sourceId,
                path = workPath,
                chapterPath = "/c2",
                transition = ReaderTransition(visibleChapterPaths = listOf("/c3", "/c2", "/c1")),
            )

        assertEquals(
            detailsChapterTransitionKey(sourceId = sourceId, path = workPath, chapterPath = "/c2"),
            route.transitionKey("/c2"),
        )
        assertEquals(
            detailsChapterTransitionKey(sourceId = sourceId, path = workPath, chapterPath = "/c1"),
            route.transitionKey("/c1"),
        )
    }

    @Test
    fun `reading on outside the visible chapters closes without a shared transition`() {
        val route =
            NovelReaderRoute(
                sourceId = sourceId,
                path = workPath,
                chapterPath = "/c2",
                transition = ReaderTransition(visibleChapterPaths = listOf("/c2", "/c1")),
            )

        assertNull(route.transitionKey("/c3"))
    }

    @Test
    fun `an empty visible range still maps to the current chapter row`() {
        val route =
            NovelReaderRoute(
                sourceId = sourceId,
                path = workPath,
                chapterPath = "/c1",
                transition = ReaderTransition(visibleChapterPaths = emptyList()),
            )

        assertEquals(
            detailsChapterTransitionKey(sourceId = sourceId, path = workPath, chapterPath = "/c2"),
            route.transitionKey("/c2"),
        )
    }

    @Test
    fun `a confirmed return outside the visible range asks details to show the current chapter`() {
        val key = WorkKey(sourceId = sourceId, path = workPath)
        val entry = EntryRoute(sourceId = sourceId, path = workPath)
        val visible = listOf("/c2", "/c1")
        val reader =
            MangaReaderRoute(
                sourceId = sourceId,
                path = workPath,
                chapterPath = "/c2",
                transition = ReaderTransition(visibleChapterPaths = visible),
            )
        val stack = listOf<NavKey>(entry, reader)
        val returns = ReaderReturnState()

        returns.onBackStackChanged(stack)
        returns.readerShown(
            key = key,
            transition = reader.transition,
            startChapterPath = reader.chapterPath,
            currentChapterPath = "/c9",
        )

        // A predictive gesture only previews the details: the stack has not changed, so the list stays put.
        returns.onBackStackChanged(stack)
        assertNull(returns.pendingTarget)

        // A confirmed back removes the reader and asks for the chapter where reading stopped.
        returns.onBackStackChanged(listOf(entry))
        assertEquals(
            ReaderReturnTarget(sourceId = sourceId, path = workPath, chapterPath = "/c9"),
            returns.pendingTarget,
        )
    }

    @Test
    fun `a return to a chapter that was in the visible range asks for no scroll`() {
        val key = WorkKey(sourceId = sourceId, path = workPath)
        val entry = EntryRoute(sourceId = sourceId, path = workPath)
        val reader =
            MangaReaderRoute(
                sourceId = sourceId,
                path = workPath,
                chapterPath = "/c2",
                transition = ReaderTransition(visibleChapterPaths = listOf("/c2", "/c1")),
            )
        val returns = ReaderReturnState()

        returns.onBackStackChanged(listOf<NavKey>(entry, reader))
        returns.readerShown(
            key = key,
            transition = reader.transition,
            startChapterPath = reader.chapterPath,
            currentChapterPath = "/c1",
        )
        returns.onBackStackChanged(listOf(entry))

        assertNull(returns.pendingTarget)
    }

    @Test
    fun `the library play button keeps its key for every chapter`() {
        val route =
            MangaReaderRoute(
                sourceId = sourceId,
                path = workPath,
                chapterPath = "/c1",
                transition = ReaderTransition(isFromLibrary = true),
            )
        val expected = libraryChapterTransitionKey(sourceId, workPath)

        assertEquals(expected, route.transitionKey("/c1"))
        assertEquals(expected, route.transitionKey("/c9"))
    }

    @Test
    fun `a reader opened without a transition has no shared key`() {
        val route = MangaReaderRoute(sourceId = sourceId, path = workPath, chapterPath = "/c1")

        assertNull(route.transitionKey("/c1"))
    }

    @Test
    fun `a reader route keeps its transition when the back stack is saved`() {
        val route =
            MangaReaderRoute(
                sourceId = sourceId,
                path = workPath,
                chapterPath = "/c2",
                transition = ReaderTransition(visibleChapterPaths = listOf("/c3", "/c2")),
            )
        val saved = Json.encodeToString(MangaReaderRoute.serializer(), route)

        assertEquals(route, Json.decodeFromString(MangaReaderRoute.serializer(), saved))
    }

    @Test
    fun `opening a page travels forward and closing it travels back`() {
        val motion = PageMotionState()

        motion.onPush(isRoot = false)
        assertEquals(TachiSharedTransitionDirection.FORWARD, motion.sharedTransitionDirection())

        motion.onPush(isRoot = true)
        assertEquals(TachiSharedTransitionDirection.FORWARD, motion.sharedTransitionDirection())

        motion.onPop()
        assertEquals(TachiSharedTransitionDirection.RETURNING, motion.sharedTransitionDirection())

        motion.onPush(isRoot = false)
        motion.onPredictivePop()
        assertEquals(TachiSharedTransitionDirection.RETURNING, motion.sharedTransitionDirection())
    }
}
