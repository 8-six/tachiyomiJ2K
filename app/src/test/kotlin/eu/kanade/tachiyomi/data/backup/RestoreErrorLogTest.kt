package eu.kanade.tachiyomi.data.backup

import android.app.Application
import androidx.core.content.FileProvider
import eu.kanade.tachiyomi.core.backup.BackupIgnoredItem
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import java.io.File

@RunWith(RobolectricTestRunner::class)
class RestoreErrorLogTest {
    private val application = RuntimeEnvironment.getApplication() as Application
    private val log = RestoreErrorLog(application)

    // FileProvider keeps the first cache folder it sees for the whole process; each test has a folder of its own.
    @Before
    @After
    fun forgetProviderPaths() {
        val cache = FileProvider::class.java.getDeclaredField("sCache").apply { isAccessible = true }

        (cache.get(null) as MutableMap<*, *>).clear()
    }

    @Test
    fun `lists what was skipped in a file other apps can read`() {
        val items =
            listOf(
                BackupIgnoredItem(location = "backupManga[0]", reason = "unknown source"),
                BackupIgnoredItem(location = "backupManga[4]", reason = "duplicate"),
            )
        val uri = checkNotNull(log.write(items))
        val file = File(File(application.cacheDir, RestoreErrorLog.LOG_FOLDER), RestoreErrorLog.LOG_FILE)

        assertEquals("${application.packageName}.files", uri.authority)
        assertEquals(listOf("backupManga[0]: unknown source", "backupManga[4]: duplicate"), file.readLines())
    }

    @Test
    fun `a restore that skipped nothing writes no log`() {
        assertNull(log.write(emptyList()))
    }
}
