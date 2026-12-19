package eu.kanade.tachiyomi.novel.plugins

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class NovelWebSessionTest {
    private val storage = InMemoryNovelPluginStorage()
    private val session = NovelWebSession(pluginId = PLUGIN, site = SITE, storage = storage)
    private val bridge = NovelJsHostStorage(pluginId = PLUGIN, storage = storage, site = { SITE })

    @AfterEach
    fun tearDown() {
        NovelJsHost.clearSessionStorage(PLUGIN)
    }

    @Test
    fun `a page of the plugin's site saves both storages for the runtime`() {
        val isSaved =
            session.save(
                pageUrl = "https://novels.example/account",
                snapshot = """{"local":{"token":"t1"},"session":{"tab":"2"}}""",
            )

        assertTrue(isSaved)
        assertEquals("""{"token":"t1"}""", bridge.web(arrayOf("local")))
        assertEquals("""{"tab":"2"}""", bridge.web(arrayOf("session")))
        // The capture is the app's own entry, so the plugin's key listing never shows it.
        assertEquals("[]", bridge.keys())
    }

    @Test
    fun `another origin saves nothing`() {
        listOf("https://evil.example/", "http://novels.example/", "https://user:pw@novels.example/").forEach { url ->
            assertFalse(session.save(pageUrl = url, snapshot = """{"local":{"token":"t1"}}"""))
        }

        assertNull(bridge.web(arrayOf("local")))
    }

    @Test
    fun `oversized or broken snapshots save nothing`() {
        val huge = """{"local":{"a":"${"x".repeat(NovelWebSession.MAX_SNAPSHOT_CHARS)}"}}"""

        assertFalse(session.save(pageUrl = SITE, snapshot = huge))
        assertFalse(session.save(pageUrl = SITE, snapshot = "not json"))
        assertFalse(session.save(pageUrl = SITE, snapshot = "[1, 2]"))
        assertNull(bridge.web(arrayOf("local")))
    }

    @Test
    fun `keys and values over the limits and non-string values are dropped`() {
        val keys = (0 until NovelWebSession.MAX_KEYS + 10).joinToString(",") { index -> """"k$index":"v"""" }
        val big = "y".repeat(NovelWebSession.MAX_VALUE_CHARS + 1)
        val snapshot = """{"local":{"big":"$big","num":3,"obj":{},$keys}}"""

        assertTrue(session.save(pageUrl = SITE, snapshot = snapshot))

        val local = Json.parseToJsonElement(bridge.web(arrayOf("local")).orEmpty()).jsonObject

        assertEquals(NovelWebSession.MAX_KEYS, local.size)
        assertFalse("big" in local)
        assertFalse("num" in local)
        assertFalse("obj" in local)
    }

    private companion object {
        const val PLUGIN = "web-session-test"
        const val SITE = "https://novels.example/"
    }
}
