package eu.kanade.tachiyomi.domain.browse

import eu.kanade.tachiyomi.core.domain.MediaKind
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class GlobalSearchSourcesTest {
    private val local = BrowseSource(id = 0L, name = "Local source", language = "other", isLocal = true)
    private val beta = BrowseSource(id = 1L, name = "Beta", language = "en")
    private val alpha = BrowseSource(id = 2L, name = "Alpha", language = "en")
    private val gamma = BrowseSource(id = 3L, name = "Gamma", language = "ja")
    private val novel = BrowseSource(id = 4L, name = "Novel Site", language = "en", kind = MediaKind.NOVEL)
    private val nsfw = BrowseSource(id = 5L, name = "Nsfw", language = "en", isNsfw = true)
    private val all = listOf(local, beta, alpha, gamma, novel, nsfw)
    private val settings = BrowseSourcesSettings(enabledLanguages = setOf("en", "ja"))

    @Test
    fun `enabled languages are asked by language and name, with Local always`() {
        val picked = pick(settings)

        assertEquals(listOf(alpha, beta, novel, nsfw, gamma, local), picked.sources)
        assertTrue(picked.isShowingContentTypeFilter)
    }

    @Test
    fun `hidden sources, disabled languages and hidden NSFW sources are left out`() {
        val picked =
            pick(settings.copy(enabledLanguages = setOf("en"), hiddenIds = setOf("1"), isShowingNsfw = false))

        assertEquals(listOf(alpha, novel, local), picked.sources)
    }

    @Test
    fun `pinned sources go first, or alone when only pinned sources are searched`() {
        val pinned = settings.copy(pinnedIds = setOf("3", "4"))

        assertEquals(listOf(novel, gamma, alpha, beta, nsfw, local), pick(pinned).sources)
        assertEquals(listOf(novel, gamma), pick(pinned, isPinnedOnly = true).sources)
    }

    @Test
    fun `a source category asks its enabled sources, whatever is pinned`() {
        val limited = settings.copy(pinnedIds = setOf("3"), hiddenIds = setOf("2"), categoryIds = setOf(1L, 2L))

        assertEquals(listOf(beta), pick(limited, isPinnedOnly = true).sources)
    }

    @Test
    fun `an extension filter asks its sources in the enabled languages, hidden or not`() {
        val picked =
            GlobalSearchSources.ofExtension(
                sources = all,
                settings =
                    settings
                        .copy(enabledLanguages = setOf("en"), hiddenIds = setOf("1"), categoryIds = setOf(5L)),
                extensionSourceIds = setOf(1L, 2L, 3L),
            )

        assertEquals(listOf(alpha, beta), picked.sources)
        assertFalse(picked.isShowingContentTypeFilter)
    }

    @Test
    fun `the content type picks manga or novel sources when both kinds are there`() {
        assertEquals(listOf(novel), pick(settings.copy(contentType = SourceContentType.NOVEL)).sources)
        assertFalse(novel in pick(settings.copy(contentType = SourceContentType.MANGA)).sources)
    }

    @Test
    fun `a content type without a choice to make asks every source`() {
        val mangaOnly = listOf(alpha, beta)
        val picked =
            GlobalSearchSources.pick(
                sources = mangaOnly,
                settings = settings.copy(contentType = SourceContentType.NOVEL),
                isPinnedOnly = false,
            )

        assertEquals(mangaOnly.sortedBy { source -> source.name }, picked.sources)
        assertFalse(picked.isShowingContentTypeFilter)
    }

    private fun pick(
        settings: BrowseSourcesSettings,
        isPinnedOnly: Boolean = false,
    ): GlobalSearchSources = GlobalSearchSources.pick(sources = all, settings = settings, isPinnedOnly = isPinnedOnly)
}
