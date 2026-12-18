package eu.kanade.tachiyomi.data.backup

import android.app.Application
import android.database.sqlite.SQLiteDatabase
import android.net.Uri
import eu.kanade.tachiyomi.core.database.TachiDatabase
import eu.kanade.tachiyomi.di.DatabaseBindings
import eu.kanade.tachiyomi.di.DatabaseExportBindings
import eu.kanade.tachiyomi.feature.settings.state.SettingsExportStatus
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.IOException
import java.io.OutputStream

/** The export through the app's own SQLite: the file database, the copy opener and the document stream. */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
class AppDatabaseExporterTest {
    private val application = RuntimeEnvironment.getApplication() as Application

    @Test
    fun `the exported document holds the library without plugin storage`() =
        runTest {
            val database = DatabaseBindings.provideDatabase(application)
            val output = ByteArrayOutputStream()

            seed(database)
            shadowOf(application.contentResolver).registerOutputStream(DOCUMENT, output)
            val exporter = exporter(database)

            exporter.export(DOCUMENT.toString())
            assertEquals(SettingsExportStatus.Exporting, exporter.status.value)
            advanceUntilIdle()

            assertEquals(SettingsExportStatus.Exported, exporter.status.value)
            val exported = File(application.cacheDir, "exported.db").apply { writeBytes(output.toByteArray()) }

            SQLiteDatabase.openDatabase(exported.path, null, SQLiteDatabase.OPEN_READONLY).use { copy ->
                assertEquals(listOf("Berserk"), copy.strings("SELECT title FROM work"))
                assertEquals(listOf("0"), copy.strings("SELECT COUNT(*) FROM novel_plugin_storage"))
            }

            assertTrue(File(application.cacheDir, "database-export").list().orEmpty().isEmpty())

            exporter.clearResult()
            assertEquals(SettingsExportStatus.Idle, exporter.status.value)
        }

    @Test
    fun `a document that fails to write reports the error`() =
        runTest {
            val database = DatabaseBindings.provideDatabase(application)

            // The export closes the stream it gets.
            @Suppress("MissingUseCall")
            val output = FullDisk()

            shadowOf(application.contentResolver).registerOutputStream(DOCUMENT, output)
            val exporter = exporter(database)

            exporter.export(DOCUMENT.toString())
            advanceUntilIdle()

            assertEquals(SettingsExportStatus.Failed("disk full"), exporter.status.value)
        }

    private fun TestScope.exporter(database: TachiDatabase): AppDatabaseExporter {
        val dispatcher = StandardTestDispatcher(testScheduler)

        return AppDatabaseExporter(
            application = application,
            databaseExport = DatabaseExportBindings.provideDatabaseExport(application, database, dispatcher),
            scope = this,
            ioDispatcher = dispatcher,
        )
    }

    private fun seed(database: TachiDatabase) {
        database.libraryQueries.insertWork(
            source_id = 1L,
            path = "/berserk",
            title = "Berserk",
            kind = "MANGA",
            favorite = true,
            artist = null,
            author = null,
            description = null,
            status = 0L,
            thumbnail_url = null,
            date_added = 0L,
            chapter_flags = 0L,
            viewer_flags = 0L,
        )
        database.libraryQueries.upsertPluginStorage(
            plugin_id = "plugin",
            key = "session",
            value_ = "session-token",
            expires = 0L,
        )
    }

    private fun SQLiteDatabase.strings(sql: String): List<String> =
        rawQuery(sql, null).use { cursor ->
            buildList {
                while (cursor.moveToNext()) add(cursor.getString(0))
            }
        }

    private class FullDisk : OutputStream() {
        override fun write(b: Int): Unit = throw IOException("disk full")

        override fun write(
            b: ByteArray,
            off: Int,
            len: Int,
        ): Unit = throw IOException("disk full")
    }

    private companion object {
        val DOCUMENT: Uri = Uri.parse("content://documents/tachiyomi.db")
    }
}
