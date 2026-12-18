package eu.kanade.tachiyomi.ui.navigation

import eu.kanade.tachiyomi.novel.plugins.InMemoryNovelPluginStorage
import eu.kanade.tachiyomi.novel.plugins.NovelJsHost
import eu.kanade.tachiyomi.novel.plugins.NovelPluginStorage
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class WebViewSessionCaptureTest {
    private val storage = InMemoryNovelPluginStorage()
    private val key = NovelPluginStorage.webStorageKey(kind = "local", origin = "https://novel.example/")

    @AfterEach
    fun tearDown() {
        NovelJsHost.clearSessionStorage(PLUGIN)
    }

    @Test
    fun `a source that is not a novel plugin captures nothing`() {
        assertNull(novelSessionCapture(source = null, storage = storage))
    }

    @Test
    fun `a page of the plugin's site saves its local storage for the plugin`() {
        val capture = sessionCapture(pluginId = PLUGIN, site = "https://novel.example/", storage = storage)

        capture("https://novel.example/login", """{"local":{"token":"t"},"session":{}}""")

        assertEquals("""{"token":"t"}""", storage.get(pluginId = PLUGIN, key = key))
    }

    @Test
    fun `a page of another site saves nothing`() {
        val capture = sessionCapture(pluginId = PLUGIN, site = "https://novel.example/", storage = storage)

        capture("https://elsewhere.example/", """{"local":{"token":"t"},"session":{}}""")

        assertNull(storage.get(pluginId = PLUGIN, key = key))
    }

    private companion object {
        const val PLUGIN = "novel.plugin"
    }
}
