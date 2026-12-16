package eu.kanade.tachiyomi.data.download

import android.app.Application
import android.content.Context
import android.content.Intent
import android.net.Uri
import eu.kanade.tachiyomi.core.download.DownloadPath
import eu.kanade.tachiyomi.core.download.FileDownloadStorage
import eu.kanade.tachiyomi.core.preferences.AndroidPreferenceStore
import eu.kanade.tachiyomi.core.preferences.PreferenceDefaults
import eu.kanade.tachiyomi.core.preferences.Preferences
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import java.io.File

@RunWith(RobolectricTestRunner::class)
class DownloadStorageSelectorTest {
    private val application = RuntimeEnvironment.getApplication() as Application
    private val preferences =
        Preferences(
            AndroidPreferenceStore(
                application.getSharedPreferences("download-storage-test-${System.nanoTime()}", Context.MODE_PRIVATE),
            ),
            PreferenceDefaults(),
        )

    @Test
    fun `default external directory falls back to internal downloads`() {
        val storage = selectDownloadStorage(application, preferences, hasPersistedGrant = { true })
        val path = DownloadPath(listOf("probe.txt"))

        assertTrue(storage is FileDownloadStorage)
        storage.writeBytes(path, "data".encodeToByteArray())
        assertEquals(
            "data",
            File(File(application.filesDir, "downloads"), "probe.txt").readText(),
        )
        storage.delete(path)
    }

    @Test
    fun `tree uri without a persisted grant falls back to internal downloads`() {
        preferences.downloadsDirectory().set("content://com.example.docs/tree/root")

        val storage = selectDownloadStorage(application, preferences, hasPersistedGrant = { false })

        assertTrue(storage is FileDownloadStorage)
    }

    @Test
    fun `tree uri with a persisted grant selects saf storage`() {
        val uri = Uri.parse("content://com.example.docs/tree/root")

        preferences.downloadsDirectory().set(uri.toString())

        val storage = selectDownloadStorage(application, preferences, hasPersistedGrant = { granted -> granted == uri })

        assertTrue(storage is SafDownloadStorage)
    }

    @Test
    fun `selector matches persisted grant with trailing slash and encoded path`() {
        val grant =
            Uri.parse("content://com.example.docs/tree/primary%3ADownload")
        val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION

        application.contentResolver.takePersistableUriPermission(grant, flags)

        try {
            preferences.downloadsDirectory().set("content://com.example.docs/tree/primary%3ADownload/")

            val storage = DownloadStorageSelector(application, preferences).select()

            assertTrue(storage is SafDownloadStorage)
        } finally {
            application.contentResolver.releasePersistableUriPermission(grant, flags)
        }
    }

    @Test
    fun `non tree content uri falls back to internal downloads`() {
        preferences.downloadsDirectory().set("content://com.example.docs/document/1")

        val storage = selectDownloadStorage(application, preferences, hasPersistedGrant = { true })

        assertTrue(storage is FileDownloadStorage)
    }
}
