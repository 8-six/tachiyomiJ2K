package eu.kanade.tachiyomi.feature.downloads.state

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class DownloadStorageReducerTest {
    private val onePiece =
        DownloadFolderSize(id = "MangaDex/One Piece", sourceName = "MangaDex", workName = "One Piece", bytes = 300)
    private val naruto = DownloadFolderSize(id = "Bato/Naruto", sourceName = "Bato", workName = "Naruto", bytes = 100)
    private val loaded = DownloadStorageUiState().withUsage(listOf(onePiece, naruto))

    @Test
    fun `usage ends loading and sums the sizes`() {
        assertFalse(loaded.isLoading)
        assertEquals(400, loaded.totalBytes)
    }

    @Test
    fun `toggling selects and deselects a folder and sums the selection`() {
        val selected = loaded.reduce(DownloadStorageEvent.FolderToggled(naruto.id))

        assertEquals(setOf(naruto.id), selected.selected)
        assertEquals(100, selected.selectedBytes)
        assertTrue(selected.reduce(DownloadStorageEvent.FolderToggled(naruto.id)).selected.isEmpty())
    }

    @Test
    fun `delete asks for confirmation only with a selection`() {
        assertFalse(loaded.reduce(DownloadStorageEvent.DeleteClicked).isConfirmingDelete)

        val confirming =
            loaded.reduce(DownloadStorageEvent.FolderToggled(onePiece.id)).reduce(DownloadStorageEvent.DeleteClicked)

        assertTrue(confirming.isConfirmingDelete)
        assertFalse(confirming.reduce(DownloadStorageEvent.DeleteDismissed).isConfirmingDelete)

        val deleting = confirming.reduce(DownloadStorageEvent.DeleteConfirmed)

        assertFalse(deleting.isConfirmingDelete)
        assertTrue(deleting.isDeleting)
    }

    @Test
    fun `a new scan drops selections that are gone`() {
        val selected =
            loaded
                .reduce(DownloadStorageEvent.FolderToggled(onePiece.id))
                .reduce(DownloadStorageEvent.FolderToggled(naruto.id))

        assertEquals(setOf(naruto.id), selected.withUsage(listOf(naruto)).selected)
    }

    @Test
    fun `refresh goes back to loading and a shown notice clears`() {
        assertTrue(loaded.reduce(DownloadStorageEvent.Refreshed).isLoading)
        assertEquals(
            null,
            loaded.copy(notice = DownloadStorageNotice.DELETED).reduce(DownloadStorageEvent.NoticeShown).notice,
        )
    }
}
