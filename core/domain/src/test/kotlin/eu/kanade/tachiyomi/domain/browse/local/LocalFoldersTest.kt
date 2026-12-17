package eu.kanade.tachiyomi.domain.browse.local

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class LocalFoldersTest {
    @Test
    fun `add appends new folders and ignores duplicates`() {
        val stored = LocalFolders.add(stored = listOf(FIRST), uri = SECOND)

        assertEquals(listOf(FIRST, SECOND), stored)
        assertEquals(stored, LocalFolders.add(stored = stored, uri = FIRST))
    }

    @Test
    fun `remove keeps the order of the rest and ignores unknown folders`() {
        val stored = listOf(FIRST, SECOND, THIRD)

        assertEquals(listOf(FIRST, THIRD), LocalFolders.remove(stored = stored, uri = SECOND))
        assertEquals(stored, LocalFolders.remove(stored = stored, uri = "content://other"))
    }

    @Test
    fun `reconcile marks folders without a granted permission as lost`() {
        val folders = LocalFolders.reconcile(stored = listOf(FIRST, SECOND), granted = setOf(SECOND, THIRD))

        assertEquals(
            listOf(
                LocalFolder(uri = FIRST, status = LocalFolderStatus.ACCESS_LOST),
                LocalFolder(uri = SECOND, status = LocalFolderStatus.OK),
            ),
            folders,
        )
    }

    @Test
    fun `reconcile of nothing stored is empty`() {
        assertTrue(LocalFolders.reconcile(stored = emptyList(), granted = setOf(FIRST)).isEmpty())
    }

    @Test
    fun `the stored value keeps the order and drops blank and repeated lines`() {
        val stored = LocalFolders.encode(listOf(FIRST, SECOND))

        assertEquals(listOf(FIRST, SECOND), LocalFolders.decode(stored))
        assertEquals(
            listOf(FIRST, SECOND),
            LocalFolders.decode(listOf(FIRST, "", " $SECOND ", FIRST).joinToString("\n")),
        )
        assertTrue(LocalFolders.decode("").isEmpty())
    }

    private companion object {
        const val FIRST = "content://com.android.externalstorage.documents/tree/primary%3AManga"
        const val SECOND = "content://com.android.externalstorage.documents/tree/1A2B-3C4D%3ABooks"
        const val THIRD = "content://com.android.externalstorage.documents/tree/primary%3ANovels"
    }
}
