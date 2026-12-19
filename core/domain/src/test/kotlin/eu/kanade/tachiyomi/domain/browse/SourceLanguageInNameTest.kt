package eu.kanade.tachiyomi.domain.browse

import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class SourceLanguageInNameTest {
    @Test
    fun `a source of an all extension shows its language with two real languages enabled`() {
        val source = BrowseSource(id = 1L, name = "Multi", language = "en", extensionLanguage = "all")

        assertTrue(isShowing(source = source, enabledLanguages = setOf("en", "ja")))
        assertFalse(isShowing(source = source, enabledLanguages = setOf("en", "all")))
    }

    @Test
    fun `an all source shows its language unless the extension has only all sources`() {
        val mixed = BrowseSource(id = 1L, name = "Mixed", language = "all", isExtensionAllOnly = false)
        val allOnly = BrowseSource(id = 2L, name = "Only", language = "all", isExtensionAllOnly = true)

        assertTrue(isShowing(source = mixed, enabledLanguages = setOf("all")))
        assertFalse(isShowing(source = allOnly, enabledLanguages = setOf("all")))
    }

    @Test
    fun `a source of a disabled language shows its language`() {
        val source = BrowseSource(id = 1L, name = "Japanese", language = "ja")

        assertTrue(isShowing(source = source, enabledLanguages = setOf("en")))
        assertFalse(isShowing(source = source, enabledLanguages = setOf("ja")))
    }

    @Test
    fun `a source without extension follows the language rule only`() {
        val plugin = BrowseSource(id = 1L, name = "Plugin", language = "en")

        assertFalse(isShowing(source = plugin, enabledLanguages = setOf("en", "ja", "fr")))
        assertTrue(isShowing(source = plugin.copy(language = "all"), enabledLanguages = setOf("en")))
    }

    @Test
    fun `local never shows a language`() {
        val local = BrowseSource(id = 0L, name = "Local source", language = "other", isLocal = true)

        assertFalse(isShowing(source = local, enabledLanguages = emptySet()))
    }

    private fun isShowing(
        source: BrowseSource,
        enabledLanguages: Set<String>,
    ): Boolean = BrowseSourceListBuilder.isShowingLanguage(source = source, enabledLanguages = enabledLanguages)
}
