package eu.kanade.tachiyomi.core.data

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import eu.kanade.tachiyomi.core.database.TachiDatabase
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.domain.library.PublicationStatus
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertArrayEquals
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

@OptIn(ExperimentalCoroutinesApi::class)
class WorkCustomEditingTest {
    private val key = WorkKey(sourceId = 1L, path = "/work")

    @Test
    fun `edits override the library entry and values equal to the source fall back`() =
        runTest {
            withEditing(scope = this) { database, editing ->
                val result =
                    editing.edit(
                        key = key,
                        info =
                            WorkCustomInfo(
                                title = "  Edited  ",
                                author = "Source Author",
                                artist = " ",
                                genres = listOf("Action", " action ", "", "Drama"),
                                status = PublicationStatus.COMPLETED.ordinal,
                            ),
                    )
                val info = editing.info(key)
                val entry =
                    LibraryRepository(database, StandardTestDispatcher(testScheduler)).getLibraryEntries().single()

                assertEquals(WorkEditResult.SAVED, result)
                assertEquals("Edited", info?.title)
                assertNull(info?.author)
                assertNull(info?.artist)
                assertEquals(listOf("Action", "Drama"), info?.genres)
                assertEquals("Edited", entry.work.title)
                assertEquals("Source Author", entry.details.credits.author)
                assertEquals(listOf("Action", "Drama"), entry.details.content.tags)
                assertEquals(PublicationStatus.COMPLETED, entry.details.publication.status)
            }
        }

    @Test
    fun `an empty genre list hides the source genres`() =
        runTest {
            withEditing(scope = this) { database, editing ->
                editing.edit(key = key, info = WorkCustomInfo(genres = emptyList()))
                val entry =
                    LibraryRepository(database, StandardTestDispatcher(testScheduler)).getLibraryEntries().single()

                assertEquals(emptyList<String>(), editing.info(key)?.genres)
                assertTrue(
                    entry.details.content.tags
                        .isEmpty(),
                )
            }
        }

    @Test
    fun `a cover over the limit is refused and writes nothing`() =
        runTest {
            withEditing(scope = this) { _, editing ->
                val result =
                    editing.edit(
                        key = key,
                        info = WorkCustomInfo(title = "Edited"),
                        cover = CoverChange.Replace(ByteArray(WorkCustomCover.MAX_BYTES + 1)),
                    )

                assertEquals(WorkEditResult.COVER_TOO_LARGE, result)
                assertNull(editing.info(key))
            }
        }

    @Test
    fun `a cover at the limit is kept across metadata edits and removed on request`() =
        runTest {
            withEditing(scope = this) { _, editing ->
                val bytes = ByteArray(WorkCustomCover.MAX_BYTES) { index -> index.toByte() }

                editing.edit(key = key, info = WorkCustomInfo(), cover = CoverChange.Replace(bytes))
                editing.edit(key = key, info = WorkCustomInfo(title = "Edited"))
                val kept = editing.info(key)
                val keptBytes = editing.cover(key)
                val withoutBytes = editing.info(key = key, withCover = false)

                editing.edit(key = key, info = WorkCustomInfo(), cover = CoverChange.Remove)

                assertArrayEquals(bytes, kept?.cover?.bytes)
                assertEquals("Edited", kept?.title)
                assertArrayEquals(bytes, keptBytes)
                assertNull(withoutBytes?.cover)
                assertTrue(withoutBytes?.hasCover == true)
                assertNull(editing.info(key))
                assertNull(editing.cover(key))
            }
        }

    @Test
    fun `editing a missing work reports it and keeps the cover check first`() =
        runTest {
            withEditing(scope = this) { _, editing ->
                val missing = WorkKey(sourceId = 1L, path = "/missing")
                val result = editing.edit(key = missing, info = WorkCustomInfo(title = "Edited"))
                val tooLarge =
                    editing.edit(
                        key = missing,
                        info = WorkCustomInfo(),
                        cover = CoverChange.Replace(ByteArray(WorkCustomCover.MAX_BYTES + 1)),
                    )

                assertEquals(WorkEditResult.MISSING, result)
                assertEquals(WorkEditResult.COVER_TOO_LARGE, tooLarge)
                assertNull(editing.info(missing))
                assertFalse(editing.info(key)?.hasMetadataOverrides == true)
            }
        }

    @Test
    fun `an edit of a work kept in files is copied there once it changes something`() =
        runTest {
            val files = RecordingWorkFiles(isKept = true)

            withEditing(scope = this, files = files) { _, editing ->
                editing.edit(key = key, info = WorkCustomInfo(title = "Edited", genres = listOf("Drama")))
                editing.edit(key = key, info = WorkCustomInfo(title = "Edited", genres = listOf("Drama")))
                editing.edit(key = key, info = WorkCustomInfo(), cover = CoverChange.Replace(byteArrayOf(1)))
                editing.setCover(key = key, bytes = byteArrayOf(2))

                assertEquals(listOf("Edited", "Source"), files.details.map { details -> details.title })
                assertEquals(listOf("Drama"), files.details.first().genres)
                assertEquals("Source Author", files.details.first().author)
                assertEquals(listOf(1, 2), files.covers.map { bytes -> bytes.single().toInt() })
            }
        }

    @Test
    fun `a refused edit and a work of another source write no file`() =
        runTest {
            val kept = RecordingWorkFiles(isKept = true)
            val other = RecordingWorkFiles(isKept = false)
            val tooLarge = CoverChange.Replace(ByteArray(WorkCustomCover.MAX_BYTES + 1))

            withEditing(scope = this, files = kept) { _, editing ->
                editing.edit(key = key, info = WorkCustomInfo(title = "Edited"), cover = tooLarge)
            }

            withEditing(scope = this, files = other) { _, editing ->
                editing.edit(key = key, info = WorkCustomInfo(title = "Edited"))
            }

            assertTrue(kept.details.isEmpty() && kept.covers.isEmpty())
            assertTrue(other.details.isEmpty())
        }

    private suspend fun withEditing(
        scope: TestScope,
        files: WorkFiles? = null,
        block: suspend (TachiDatabase, WorkCustomEditing) -> Unit,
    ) {
        JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { driver ->
            val database = TachiDatabase(driver)
            val queries = database.libraryQueries
            val workId =
                queries.insertWorkRow(
                    WorkSeed(path = key.path, title = "Source", author = "Source Author", artist = "Source Artist"),
                )

            queries.insertGenreRow(workId = workId, position = 0L, name = "Romance")
            val editing =
                LibraryEditingRepository(
                    database = database,
                    ioDispatcher = StandardTestDispatcher(scope.testScheduler),
                    workFiles = files,
                )

            block(database, editing.custom)
        }
    }

    private class RecordingWorkFiles(
        private val isKept: Boolean,
    ) : WorkFiles {
        val details = mutableListOf<WorkFileDetails>()
        val covers = mutableListOf<ByteArray>()

        override fun isKeptInFiles(key: WorkKey): Boolean = isKept

        override suspend fun saveDetails(
            key: WorkKey,
            details: WorkFileDetails,
        ) {
            this.details += details
        }

        override suspend fun saveCover(
            key: WorkKey,
            bytes: ByteArray,
        ) {
            covers += bytes
        }
    }
}
