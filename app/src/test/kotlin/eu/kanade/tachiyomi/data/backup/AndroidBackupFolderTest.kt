package eu.kanade.tachiyomi.data.backup

import android.app.Application
import android.content.Intent
import androidx.core.net.toUri
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

private const val TREE = "content://com.android.externalstorage.documents/tree/primary%3ABackups"

@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class)
class AndroidBackupFolderTest {
    @get:Rule
    val temp = TemporaryFolder()

    private val application = ApplicationProvider.getApplicationContext<Application>()

    @Test
    fun `a folder that came with another phone's settings falls back to the app's own`() {
        val folder = automaticBackupFolder(application = application, stored = TREE, fallback = temp.root)

        folder.create("a.tachibk").use { output -> output.write(1) }

        assertEquals(listOf("a.tachibk"), folder.names())
        assertTrue(temp.root.resolve("$AUTOMATIC_FOLDER/a.tachibk").isFile)
    }

    @Test
    fun `a picked folder is used while the app may write to it`() {
        val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION

        application.contentResolver.takePersistableUriPermission(TREE.toUri(), flags)

        val folder = automaticBackupFolder(application = application, stored = TREE, fallback = temp.root)

        assertTrue(folder is SafBackupFolder)
    }
}
