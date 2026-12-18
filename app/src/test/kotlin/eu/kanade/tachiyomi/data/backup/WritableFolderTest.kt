package eu.kanade.tachiyomi.data.backup

import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class WritableFolderTest {
    @get:Rule
    val temp = TemporaryFolder()

    @Test
    fun `a location the app can create keeps the stored folder`() {
        val preferred = File(temp.root, "TachiyomiJ2K/backup/automatic")
        val fallback = File(temp.root, "app/backup/automatic")

        assertEquals(preferred, writableFolder(preferred = preferred, fallback = fallback))
    }

    @Test
    fun `a location the app cannot create falls back to the app folder`() {
        // A file where the folder should be stands in for a path scoped storage refuses.
        val blocker = temp.newFile("TachiyomiJ2K")
        val preferred = File(blocker, "backup/automatic")
        val fallback = File(temp.root, "app/backup/automatic")

        assertEquals(fallback, writableFolder(preferred = preferred, fallback = fallback))
    }
}
