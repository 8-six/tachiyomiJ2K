// ktlint formats raw strings; the JSON fixtures keep their own layout.
@file:Suppress("MultilineRawStringIndentation")

package eu.kanade.tachiyomi.extension.novel

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class NovelPluginEntryTest {
    @Test
    fun `an LNReader index is parsed with the repository URL and language`() {
        val index =
            """
            [
              {
                "id": "demo",
                "name": "Demo",
                "site": "https://demo.example/",
                "lang": "‎Português",
                "version": "2.10.1",
                "url": "https://repo.example/demo.js",
                "iconUrl": "https://repo.example/demo.png",
                "customCSS": "body {}"
              },
              {
                "id": "multi",
                "name": "Multi",
                "site": "https://multi.example/",
                "lang": "Multi",
                "url": "https://repo.example/multi.js"
              }
            ]
            """.trimIndent()

        val entries = NovelPluginEntry.parseIndex(index, repoUrl = "https://repo.example/plugins.min.json")

        assertEquals(2, entries?.size)
        val first = entries.orEmpty().first()

        assertEquals("demo", first.id)
        assertEquals("https://repo.example/plugins.min.json", first.repoUrl)
        assertEquals("pt-BR", first.language)
        assertEquals("body {}", first.customCSS)
        assertEquals("all", entries.orEmpty()[1].language)
        assertEquals(NovelPluginSource.sourceIdOf("demo"), first.sourceId)
    }

    @Test
    fun `entries without id or url are skipped and other repository formats are rejected`() {
        val index =
            """
            [
              {"id": "ok", "name": "Ok", "site": "https://ok.example/", "url": "https://repo.example/ok.js"},
              {"id": "", "name": "Blank", "site": "https://blank.example/", "url": "https://repo.example/blank.js"},
              {"id": "no-url", "name": "No URL", "site": "https://none.example/", "url": ""},
              {"name": "Broken", "site": "https://broken.example/"}
            ]
            """.trimIndent()

        val entries = NovelPluginEntry.parseIndex(index, repoUrl = "https://repo.example/index.json")

        assertEquals(listOf("ok"), entries?.map { it.id })
        assertNull(NovelPluginEntry.parseIndex("not json", repoUrl = "https://repo.example/index.json"))
        assertNull(
            NovelPluginEntry.parseIndex(
                """[{"id":"x","name":"X","site":"s","url":"u","pkg":"eu.kanade.tachiyomi.extension.en.x"}]""",
                repoUrl = "https://repo.example/index.json",
            ),
        )
        assertNull(NovelPluginEntry.parseIndex("[]", repoUrl = "https://repo.example/index.json"))
    }

    @Test
    fun `versions are compared numerically`() {
        assertTrue(NovelPluginEntry.compareVersions(a = "2.10.0", b = "2.9.1") > 0)
        assertTrue(NovelPluginEntry.compareVersions(a = "1.0.0", b = "1.0") == 0)
        assertTrue(NovelPluginEntry.compareVersions(a = "1.0.1", b = "1.0.2") < 0)
    }

    @Test
    fun `native language names map to ISO codes`() {
        assertEquals("ar", NovelPluginLanguages.isoCode("‎العربية"))
        assertEquals("zh", NovelPluginLanguages.isoCode("中文, 汉语, 漢語"))
        assertEquals("ja", NovelPluginLanguages.isoCode("日本語"))
        assertEquals("en", NovelPluginLanguages.isoCode("English"))
        assertEquals("pt-BR", NovelPluginLanguages.isoCode("Português"))
        assertEquals("all", NovelPluginLanguages.isoCode("Multi"))
    }
}
