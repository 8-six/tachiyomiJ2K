package eu.kanade.tachiyomi.data.local

import eu.kanade.tachiyomi.core.data.WorkFileDetails
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.source.local.LocalSource
import eu.kanade.tachiyomi.source.model.SManga
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class LocalWorkFilesTest {
    @get:Rule
    val folder = TemporaryFolder()

    private val key = WorkKey(sourceId = LocalSource.ID, path = "Frieren")

    @Test
    fun `saved details are read back by Local with the language kept`() =
        runTest {
            val title = folder.newFolder("Frieren")

            title.resolve("details.json").writeText("""{"title":"Old","lang":"ja"}""")
            files().saveDetails(
                key = key,
                details =
                    WorkFileDetails(
                        title = "Frieren",
                        author = "Yamada",
                        genres = listOf("Fantasy", "Drama"),
                        status = SManga.ONGOING,
                    ),
            )
            val read = source().getMangaDetails(SManga.create().apply { url = key.path })

            assertEquals("Frieren", read.title)
            assertEquals("Yamada", read.author)
            assertEquals(listOf("Fantasy", "Drama"), read.genres)
            assertEquals(SManga.ONGOING, read.status)
            assertEquals("ja", source().getMangaLang(read))
            assertEquals(listOf("details.json"), title.list().orEmpty().toList())
        }

    @Test
    fun `a saved cover lands in the title folder`() =
        runTest {
            val title = folder.newFolder("Frieren")
            val bytes = byteArrayOf(1, 2, 3)

            files().saveCover(key = key, bytes = bytes)

            assertArrayEquals(bytes, title.resolve("cover.jpg").readBytes())
        }

    @Test
    fun `a title without a folder writes nothing and does not fail`() =
        runTest {
            files().saveDetails(key = key, details = WorkFileDetails(title = "Frieren"))

            assertTrue(
                folder.root
                    .list()
                    .orEmpty()
                    .isEmpty(),
            )
        }

    @Test
    fun `only local works are kept in files`() =
        runTest {
            assertTrue(files().isKeptInFiles(key))
            assertFalse(files().isKeptInFiles(WorkKey(sourceId = 1L, path = "Frieren")))
        }

    private fun TestScope.files(): LocalWorkFiles =
        LocalWorkFiles(
            localRoots = { listOf(folder.root) },
            ioDispatcher = StandardTestDispatcher(testScheduler),
        )

    private fun TestScope.source(): LocalSource =
        LocalSource(roots = { listOf(folder.root) }, ioDispatcher = StandardTestDispatcher(testScheduler))
}
