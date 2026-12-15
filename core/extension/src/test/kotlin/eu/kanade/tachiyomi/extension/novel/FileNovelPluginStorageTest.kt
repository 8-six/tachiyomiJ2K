package eu.kanade.tachiyomi.extension.novel

import eu.kanade.tachiyomi.novel.plugins.NovelPluginStorage
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.File

class FileNovelPluginStorageTest {
    @TempDir
    lateinit var dir: File

    @Test
    fun `values persist and expire per plugin`() {
        var now = 1_000L
        val storage = FileNovelPluginStorage(File(dir, "storage")) { now }

        storage.set(pluginId = "demo", key = "token", value = "abc", expires = 0)
        storage.set(pluginId = "demo", key = "short", value = "soon", expires = 2_000)
        storage.set(pluginId = "other", key = "token", value = "xyz", expires = 0)

        assertEquals("abc", FileNovelPluginStorage(File(dir, "storage")) { now }.get(pluginId = "demo", key = "token"))
        assertEquals("abc", storage.get(pluginId = "demo", key = "token"))
        assertEquals("xyz", storage.get(pluginId = "other", key = "token"))
        assertEquals(listOf("short", "token"), storage.keys(pluginId = "demo"))

        now = 2_000L
        assertNull(storage.get(pluginId = "demo", key = "short"))
        assertEquals(listOf("token"), storage.keys(pluginId = "demo"))

        storage.delete(pluginId = "demo", key = "token")
        assertNull(storage.get(pluginId = "demo", key = "token"))
    }

    @Test
    fun `reserved keys are neither returned nor accepted`() {
        val storage = FileNovelPluginStorage(File(dir, "storage"))

        storage.set(
            pluginId = "demo",
            key = NovelPluginStorage.webStorageKey(kind = "local", origin = "https://site.example"),
            value = "hidden",
            expires = 0,
        )
        storage.set(pluginId = "demo", key = "visible", value = "yes", expires = 0)

        assertNull(
            storage.get(
                pluginId = "demo",
                key = NovelPluginStorage.webStorageKey(kind = "local", origin = "https://site.example"),
            ),
        )
        assertEquals(listOf("visible"), storage.keys(pluginId = "demo"))
    }

    @Test
    fun `clear removes the file and unsafe ids keep separate files`() {
        val storage = FileNovelPluginStorage(File(dir, "storage"))

        storage.set(pluginId = "../a", key = "k", value = "1", expires = 0)
        storage.set(pluginId = "../b", key = "k", value = "2", expires = 0)

        assertEquals("1", storage.get(pluginId = "../a", key = "k"))
        assertEquals("2", storage.get(pluginId = "../b", key = "k"))
        assertTrue(
            File(dir, "storage")
                .listFiles()
                .orEmpty()
                .all { file -> file.parentFile == File(dir, "storage") },
        )

        storage.clear(pluginId = "../a")
        assertNull(storage.get(pluginId = "../a", key = "k"))
        assertEquals("2", storage.get(pluginId = "../b", key = "k"))
    }

    @Test
    fun `a corrupt file is treated as empty`() {
        val storageFile = File(dir, "storage").apply { mkdirs() }.resolve(pluginFileName("demo") + ".json")

        storageFile.writeText("{broken")

        val storage = FileNovelPluginStorage(File(dir, "storage"))

        assertNull(storage.get(pluginId = "demo", key = "key"))
        assertTrue(storage.keys(pluginId = "demo").isEmpty())
        storage.set(pluginId = "demo", key = "key", value = "value", expires = 0)
        assertEquals("value", storage.get(pluginId = "demo", key = "key"))
    }
}
