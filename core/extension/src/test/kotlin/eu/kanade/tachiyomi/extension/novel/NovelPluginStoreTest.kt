package eu.kanade.tachiyomi.extension.novel

import eu.kanade.tachiyomi.novel.plugins.NovelPluginMeta
import org.junit.jupiter.api.Assertions.assertArrayEquals
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.File
import java.io.IOException

class NovelPluginStoreTest {
    @TempDir
    lateinit var dir: File

    private val meta = NovelPluginMeta(id = "demo", name = "Demo", site = "https://demo.example/", version = "1.0.0")
    private val entry =
        NovelPluginEntry(
            id = "demo",
            name = "Demo",
            site = "https://demo.example/",
            lang = "English",
            version = "1.0.0",
            url = "https://repo.example/demo.js",
        )

    @Test
    fun `a plugin roundtrips through the store with its code and icon`() {
        val store = NovelPluginStore(File(dir, "plugins"))
        val icon = byteArrayOf(1, 2, 3, 4)

        store.save(entry = entry, meta = meta, code = "exports.default = {};", icon = icon)

        assertEquals(listOf(entry), store.list().map { it.entry })
        assertEquals(listOf(meta), store.list().map { it.meta })
        assertEquals("exports.default = {};", store.code("demo"))
        assertArrayEquals(icon, store.icon("demo"))

        store.remove("demo")

        assertTrue(store.list().isEmpty())
        assertNull(store.icon("demo"))
        assertThrows(IOException::class.java) { store.code("demo") }
    }

    @Test
    fun `the reader script is saved with the plugin and dropped when an update has none`() {
        val store = NovelPluginStore(File(dir, "plugins"))

        store.save(entry = entry, meta = meta, code = "exports.default = {};", readerScript = "$('p').remove();")

        assertEquals("$('p').remove();", store.readerScript("demo"))

        store.save(entry = entry, meta = meta, code = "exports.default = {};")

        assertNull(store.readerScript("demo"))
    }

    @Test
    fun `a reader script is added to an installed plugin only`() {
        val store = NovelPluginStore(File(dir, "plugins"))

        assertFalse(store.saveReaderScript(id = "demo", script = "void 0;"))

        store.save(entry = entry, meta = meta, code = "exports.default = {};")

        assertFalse(store.hasReaderScript("demo"))
        assertTrue(store.saveReaderScript(id = "demo", script = "void 0;"))
        assertTrue(store.hasReaderScript("demo"))
        assertEquals("void 0;", store.readerScript("demo"))
        assertEquals("exports.default = {};", store.code("demo"))
    }

    @Test
    fun `an incomplete or corrupt plugin folder is ignored`() {
        val store = NovelPluginStore(File(dir, "plugins"))
        val folder = File(dir, "plugins/demo").apply { mkdirs() }

        File(folder, "plugin.js").writeText("exports.default = {};")
        File(folder, "meta.json").writeText("{}")
        assertTrue(store.list().isEmpty())

        File(folder, "entry.json").writeText("{broken")
        assertTrue(store.list().isEmpty())
    }

    @Test
    fun `unsafe ids stay inside the store in separate folders`() {
        val store = NovelPluginStore(File(dir, "plugins"))
        val first = entry.copy(id = "../escape", name = "First")
        val second = entry.copy(id = "../other", name = "Second")

        store.save(entry = first, meta = meta.copy(id = first.id), code = "a")
        store.save(entry = second, meta = meta.copy(id = second.id), code = "b")

        assertEquals(setOf("First", "Second"), store.list().map { it.entry.name }.toSet())
        assertFalse(File(dir, "escape").exists())
        assertFalse(File(dir, "other").exists())
        assertTrue(
            File(dir, "plugins")
                .listFiles()
                .orEmpty()
                .all { folder -> folder.isDirectory && folder.parentFile == File(dir, "plugins") },
        )
        assertEquals("a", store.code(first.id))
        assertEquals("b", store.code(second.id))
    }

    @Test
    fun `an oversized icon is rejected`() {
        val store = NovelPluginStore(File(dir, "plugins"))

        assertThrows(IOException::class.java) {
            store.save(
                entry = entry,
                meta = meta,
                code = "code",
                icon = ByteArray((1 shl 20) + 1),
            )
        }
    }
}
