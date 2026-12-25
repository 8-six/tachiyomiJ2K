package eu.kanade.tachiyomi.data.download

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

@OptIn(ExperimentalCoroutinesApi::class)
class DownloadFolderFollowerTest {
    @get:Rule
    val directory = TemporaryFolder()

    private var refreshes = 0
    private var found: Int? = 0

    @Test
    fun `the downloads are read once for each folder`() {
        follow("content://old")
        follow("content://old")
        assertEquals(1, refreshes)

        follow("content://new")
        follow("content://new")
        assertEquals(2, refreshes)
    }

    @Test
    fun `a folder that cannot be read is tried again at the next start`() {
        found = null
        follow("content://card")
        found = 3
        follow("content://card")
        follow("content://card")

        assertEquals(2, refreshes)
    }

    private fun follow(folder: String) =
        runTest {
            DownloadFolderFollower(
                marker = File(directory.root, "folder"),
                folder = folder,
                ioDispatcher = UnconfinedTestDispatcher(testScheduler),
            ) {
                refreshes += 1
                found
            }.follow()
        }
}
