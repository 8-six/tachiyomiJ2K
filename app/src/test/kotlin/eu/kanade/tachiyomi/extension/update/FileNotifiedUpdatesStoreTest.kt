package eu.kanade.tachiyomi.extension.update

import eu.kanade.tachiyomi.extension.ExtensionUpdateCheckKey
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestCoroutineScheduler
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.File

class FileNotifiedUpdatesStoreTest {
    @TempDir
    lateinit var directory: File

    private fun storeWith(testScheduler: TestCoroutineScheduler) =
        FileNotifiedUpdatesStore(File(directory, "notified.txt"), StandardTestDispatcher(testScheduler))

    @Test
    fun `a missing file reads as empty`() =
        runTest {
            assertEquals(emptySet<ExtensionUpdateCheckKey>(), storeWith(testScheduler).read())
        }

    @Test
    fun `written keys read back`() =
        runTest {
            val store = storeWith(testScheduler)
            val keys = setOf(ExtensionUpdateCheckKey("a.b", 7), ExtensionUpdateCheckKey("c", 1))

            store.write(keys)

            assertEquals(keys, store.read())
            assertEquals(listOf("notified.txt"), directory.list()?.toList())
        }

    @Test
    fun `malformed lines are skipped`() =
        runTest {
            File(directory, "notified.txt")
                .writeText(listOf("junk", "x\t3", "9\t", "4\ta").joinToString(separator = "\n"))

            assertEquals(setOf(ExtensionUpdateCheckKey("a", 4)), storeWith(testScheduler).read())
        }

    @Test
    fun `only the last keys up to the limit are kept`() =
        runTest {
            val store = storeWith(testScheduler)
            val keys =
                (1L..FileNotifiedUpdatesStore.MAX_KEYS + 10).mapTo(linkedSetOf()) { ExtensionUpdateCheckKey("p", it) }

            store.write(keys)

            val stored = store.read()

            assertEquals(FileNotifiedUpdatesStore.MAX_KEYS, stored.size)
            assertEquals(ExtensionUpdateCheckKey("p", FileNotifiedUpdatesStore.MAX_KEYS + 10L), stored.last())
        }
}
