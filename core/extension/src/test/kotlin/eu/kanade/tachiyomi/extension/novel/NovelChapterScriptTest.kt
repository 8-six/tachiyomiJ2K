@file:Suppress("InjectDispatcher") // QuickJS needs a real thread, not the virtual test scheduler.

package eu.kanade.tachiyomi.extension.novel

import eu.kanade.tachiyomi.novel.plugins.NovelBytecodeCache
import eu.kanade.tachiyomi.novel.plugins.NovelReaderScript
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withContext
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.io.File

class NovelChapterScriptTest {
    private val logs = mutableListOf<String>()

    @Test
    fun `a plugin without a reader script keeps the chapter html`() =
        runTest {
            val script =
                NovelChapterScript(
                    script = { null },
                    transform = { _, _ -> error("must not run") },
                    logger = { _, _, message -> logs += message },
                )

            assertEquals("<p>Text</p>", script.apply(pluginId = "demo", html = "<p>Text</p>"))
            assertTrue(logs.isEmpty())
        }

    @Test
    fun `the reader script rewrites the chapter html`() =
        runTest {
            val reader = NovelReaderScript(NovelBytecodeCache(null) { RUNTIME.readText() })
            val script =
                NovelChapterScript(
                    script = { pluginId -> if (pluginId == "demo") "$('.ad').remove();" else null },
                    transform = { html, code -> reader.transform(html = html, script = code) },
                    logger = { _, _, message -> logs += message },
                )

            val html =
                withContext(Dispatchers.Default) {
                    script.apply(pluginId = "demo", html = "<p>Text</p><div class=\"ad\">Buy</div>")
                }

            assertTrue(html.contains("<p>Text</p>"))
            assertTrue(!html.contains("Buy"))
        }

    @Test
    fun `a failing reader script falls back to the original html and logs it`() =
        runTest {
            val reader = NovelReaderScript(NovelBytecodeCache(null) { RUNTIME.readText() })
            val script =
                NovelChapterScript(
                    script = { "throw new Error('broken');" },
                    transform = { html, code -> reader.transform(html = html, script = code) },
                    logger = { pluginId, _, message -> logs += "$pluginId $message" },
                )

            val html = withContext(Dispatchers.Default) { script.apply(pluginId = "demo", html = "<p>Text</p>") }

            assertEquals("<p>Text</p>", html)
            assertEquals(1, logs.size)
            assertTrue(logs.single().startsWith("demo Reader script failed"))
        }

    private companion object {
        val RUNTIME = File("../../source-novel-plugins/src/main/assets/novel/runtime.js")
    }
}
