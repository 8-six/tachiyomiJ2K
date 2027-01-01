package eu.kanade.tachiyomi.feature.extensions.state

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.util.Locale

class ExtensionGroupsTest {
    private val filter =
        ExtensionListFilter(firstLanguages = setOf("en", "all"), locale = Locale.forLanguageTag("pt-BR"))

    private val mangaDex = extension("MangaDex", ExtensionState.HAS_UPDATE, lang = "all")
    private val bato =
        extension(name = "Bato.to", state = ExtensionState.INSTALLED, lang = "all", installedAt = 1, updatedAt = 30)
    private val asura =
        extension(name = "Asura Scans", state = ExtensionState.INSTALLED, installedAt = 3, updatedAt = 10)
    private val gone = extension("Zeta Gone", ExtensionState.OBSOLETE)
    private val rogue = extension("Rogue", ExtensionState.UNTRUSTED)
    private val comick = extension("Comick", lang = "all")
    private val webtoons = extension("Webtoons", lang = "en")
    private val union = extension("Union Mangás", lang = "pt-BR")
    private val japanese = extension("Rawkuma", lang = "ja")
    private val unknown = extension("Plain", lang = "")
    private val adult = extension("Hentai Site", lang = "en", isNsfw = true)
    private val novel = extension("Royal Road", lang = "en", kind = ExtensionKind.NOVEL)
    private val lost = missing("Maré Scans", works = 4)
    private val all =
        listOf(mangaDex, bato, asura, gone, rogue, comick, webtoons, union, japanese, unknown, adult, novel)

    @Test
    fun `what waits for the user stands apart from what is installed`() {
        val groups = build()

        assertEquals(listOf(mangaDex), groups.updates)
        assertEquals(listOf(rogue), groups.untrusted)
        assertEquals(listOf(lost), groups.missing)
        assertTrue(groups.isPending)
        assertEquals(listOf(mangaDex, gone, asura, bato), groups.installed)
    }

    @Test
    fun `the app's language leads, then those the user reads, all languages, the rest and the unknown one`() {
        val groups = build()

        assertEquals(listOf("pt-BR", "en", "all", "ja", "other"), groups.available.map { it.lang })
        assertEquals(listOf(adult, novel, webtoons), groups.available[1].items)
    }

    @Test
    fun `the installed order sorts by update and install time, after a new version and the obsolete ones`() {
        val updated = build(filter.copy(order = InstalledOrder.RECENTLY_UPDATED))
        val installed = build(filter.copy(order = InstalledOrder.RECENTLY_INSTALLED))

        assertEquals(listOf(mangaDex, gone, bato, asura), updated.installed)
        assertEquals(listOf(mangaDex, gone, asura, bato), installed.installed)
    }

    @Test
    fun `the pinned ones come before everything else installed`() {
        val pinned = bato.copy(sources = listOf(source(id = 5L, name = "Bato.to")))
        val groups =
            ExtensionGroups.build(
                extensions = listOf(mangaDex, asura, pinned),
                missing = emptyList(),
                filter = filter.copy(choices = ExtensionChoices(pinnedSources = setOf("5"))),
            )

        assertEquals(listOf(pinned, mangaDex, asura), groups.installed)
    }

    @Test
    fun `the query, the kind and the NSFW setting filter every group`() {
        val queried = build(filter.copy(query = " DEX "))
        val novels = build(filter.copy(kind = KindFilter.NOVEL))
        val safe = build(filter.copy(isShowingNsfw = false))

        assertEquals(ExtensionGroups(installed = listOf(mangaDex)), queried)
        assertEquals(
            ExtensionGroups(available = listOf(ExtensionLanguage(lang = "en", items = listOf(novel)))),
            novels,
        )
        assertTrue(safe.available.flatMap { language -> language.items }.none { item -> item.isNsfw })
        assertEquals(listOf(lost), build(filter.copy(query = "maré")).missing)
    }

    @Test
    fun `nothing found gives no group`() {
        assertTrue(build(filter.copy(query = "nothing")).isEmpty)
    }

    @Test
    fun `the app's language starts open, and a toggle turns each around`() {
        val state = ExtensionsUiState(groups = build(), locale = filter.locale)
        val (portuguese, english) = state.groups.available
        val toggled = state.copy(toggledGroups = setOf(portuguese.group, english.group))

        assertEquals(listOf(true, false), listOf(state.isOpen(portuguese), state.isOpen(english)))
        assertEquals(listOf(false, true), listOf(toggled.isOpen(portuguese), toggled.isOpen(english)))
        assertTrue(state.copy(query = "a").isOpen(english))
        assertFalse(state.copy(query = " ").isOpen(english))
    }

    private fun build(filter: ExtensionListFilter = this.filter): ExtensionGroups =
        ExtensionGroups.build(extensions = all, missing = listOf(lost), filter = filter)
}
