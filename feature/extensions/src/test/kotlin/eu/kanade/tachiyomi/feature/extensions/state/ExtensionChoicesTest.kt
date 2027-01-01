package eu.kanade.tachiyomi.feature.extensions.state

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import java.util.Locale

class ExtensionChoicesTest {
    private val english = source(id = 1L, name = "North", lang = "en")
    private val portuguese = source(id = 2L, name = "North", lang = "pt-BR")
    private val extension = extension("North", ExtensionState.INSTALLED, sources = listOf(english, portuguese))

    @Test
    fun `the source in the language of the app opens, or the first shown`() {
        assertEquals(portuguese, ExtensionChoices().sourceToOpen(extension, BRAZIL))
        assertEquals(english, ExtensionChoices().sourceToOpen(extension, Locale.JAPAN))
        assertEquals(english, ExtensionChoices(hiddenSources = setOf("2")).sourceToOpen(extension, BRAZIL))
    }

    @Test
    fun `one with every source hidden still opens, and one without sources does not`() {
        assertEquals(portuguese, ExtensionChoices(hiddenSources = setOf("1", "2")).sourceToOpen(extension, BRAZIL))
        assertNull(ExtensionChoices().sourceToOpen(extension.copy(sources = emptyList()), BRAZIL))
    }

    private companion object {
        val BRAZIL: Locale = Locale.forLanguageTag("pt-BR")
    }
}
