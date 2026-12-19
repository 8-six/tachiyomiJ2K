package eu.kanade.tachiyomi.data.browse

import eu.kanade.tachiyomi.extension.novel.InstalledNovelPlugin
import eu.kanade.tachiyomi.extension.novel.NovelPluginEntry
import eu.kanade.tachiyomi.extension.update.installedExtension
import eu.kanade.tachiyomi.novel.plugins.NovelPluginMeta
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ExtensionKeyTest {
    private val entry = NovelPluginEntry(id = "royal", name = "Royal Road", lang = "English", url = "u")
    private val plugin = InstalledNovelPlugin(entry = entry, meta = NovelPluginMeta(id = "royal", name = "Royal Road"))

    @Test
    fun `a plugin source answers with the id its details screen uses`() {
        val key =
            extensionKeyOf(
                sourceId = entry.sourceId,
                extensions = listOf(installedExtension("a")),
                plugins = listOf(plugin),
            )

        assertEquals("lnreader:royal", key)
    }

    @Test
    fun `an unknown source has no key`() {
        assertNull(
            extensionKeyOf(sourceId = 99L, extensions = listOf(installedExtension("a")), plugins = listOf(plugin)),
        )
    }
}
