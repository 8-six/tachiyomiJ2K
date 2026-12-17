package eu.kanade.tachiyomi.feature.downloads.state

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class DownloadsReducerTest {
    private val loaded =
        DownloadsUiState().withSnapshot(
            DownloadsSnapshot(
                items =
                    listOf(
                        item("1", DownloadItemStatus.DOWNLOADING),
                        item("2", DownloadItemStatus.ERROR),
                        item("3", DownloadItemStatus.DOWNLOADED),
                    ),
            ),
        )

    @Test
    fun `a snapshot ends loading and builds the sections`() {
        assertFalse(loaded.isLoading)
        assertEquals(3, loaded.sections.size)
        assertTrue(loaded.hasPending)
        assertTrue(loaded.hasCancelable)
        assertTrue(loaded.hasCompleted)
        assertFalse(loaded.isEmpty)
    }

    @Test
    fun `a queue with only failures can be canceled but has nothing pending`() {
        val state = DownloadsUiState().withSnapshot(DownloadsSnapshot(listOf(item("1", DownloadItemStatus.ERROR))))

        assertFalse(state.hasPending)
        assertTrue(state.hasCancelable)
        assertFalse(state.hasCompleted)
    }

    @Test
    fun `pause toggles at once`() {
        assertTrue(loaded.reduce(DownloadsEvent.PauseToggled).isPaused)
        assertFalse(loaded.copy(isPaused = true).reduce(DownloadsEvent.PauseToggled).isPaused)
    }

    @Test
    fun `the swipe tip shows only while chapters are pending and until dismissed`() {
        val pending = loaded.copy(isSwipeTutorialPending = true)

        assertTrue(pending.isSwipeTutorialShown)
        assertFalse(pending.reduce(DownloadsEvent.SwipeTutorialDismissed).isSwipeTutorialShown)

        val completedOnly =
            pending.withSnapshot(DownloadsSnapshot(listOf(item("3", DownloadItemStatus.DOWNLOADED))))

        assertFalse(completedOnly.isSwipeTutorialShown)
    }

    @Test
    fun `an action failure clears once shown`() {
        assertFalse(loaded.copy(isActionFailed = true).reduce(DownloadsEvent.ActionFailureShown).isActionFailed)
    }

    @Test
    fun `reload goes back to loading and clears the load failure`() {
        val reloaded = loaded.copy(isLoadFailed = true).reduce(DownloadsEvent.Reloaded)

        assertTrue(reloaded.isLoading)
        assertFalse(reloaded.isLoadFailed)
    }

    @Test
    fun `queue and order events leave the state to the next snapshot`() {
        val key = DownloadItemKey(sourceId = MANGADEX, workPath = "/one-piece", chapterPath = "/1")

        assertEquals(loaded, loaded.reduce(DownloadsEvent.Cancel(key)))
        assertEquals(loaded, loaded.reduce(DownloadsEvent.MoveToTop(key)))
        assertEquals(loaded, loaded.reduce(DownloadsEvent.CancelAll))
    }
}
