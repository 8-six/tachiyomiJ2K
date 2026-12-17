package eu.kanade.tachiyomi.feature.extensions.state

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class ExtensionSectionsTest {
    private val filter =
        ExtensionListFilter(
            query = "",
            kind = KindFilter.ALL,
            enabledLanguages = setOf("all", "en", "pt"),
            isShowingNsfw = true,
            order = InstalledOrder.NAME,
        )

    private val mangaDex = extension("MangaDex", ExtensionState.HAS_UPDATE, lang = "all")
    private val bato =
        extension(name = "Bato.to", state = ExtensionState.INSTALLED, lang = "all", installedAt = 1, updatedAt = 30)
    private val asura =
        extension(name = "Asura Scans", state = ExtensionState.INSTALLED, installedAt = 3, updatedAt = 10)
    private val gone = extension("Zeta Gone", ExtensionState.OBSOLETE)
    private val rogue = extension("Rogue", ExtensionState.UNTRUSTED)
    private val comick = extension("Comick", lang = "all")
    private val webtoons = extension("Webtoons", lang = "en")
    private val union = extension("Union Mangás", lang = "pt")
    private val japanese = extension("Rawkuma", lang = "ja")
    private val unknown = extension("Plain", lang = "")
    private val adult = extension("Hentai Site", lang = "en", isNsfw = true)
    private val novel = extension("Royal Road", lang = "en", kind = ExtensionKind.NOVEL)
    private val all =
        listOf(mangaDex, bato, asura, gone, rogue, comick, webtoons, union, japanese, unknown, adult, novel)

    @Test
    fun `updates, installed and the enabled languages come in J2K's order`() {
        val sections = ExtensionSections.build(all, filter.copy(enabledLanguages = setOf("all", "en", "pt", "")))

        assertEquals(
            listOf("updates", "installed", "available:all", "available:en", "available:pt", "available:"),
            sections.map { section -> section.key },
        )
        assertEquals(listOf(gone, asura, bato, rogue), sections[1].items)
        assertEquals(listOf(adult, novel, webtoons), sections[3].items)
    }

    @Test
    fun `languages that are not enabled hide their available extensions only`() {
        val sections = ExtensionSections.build(all + extension("Raw Installed", ExtensionState.INSTALLED, "ja"), filter)

        assertTrue(sections.none { section -> section.key == "available:ja" })
        assertTrue(sections.first { section -> section.key == "installed" }.items.any { item -> item.lang == "ja" })
    }

    @Test
    fun `the installed order sorts by update and install time`() {
        val updated = ExtensionSections.build(all, filter.copy(order = InstalledOrder.RECENTLY_UPDATED))
        val installed = ExtensionSections.build(all, filter.copy(order = InstalledOrder.RECENTLY_INSTALLED))

        assertEquals(listOf(gone, bato, asura, rogue), updated[1].items)
        assertEquals(listOf(gone, asura, bato, rogue), installed[1].items)
        assertEquals(InstalledOrder.RECENTLY_UPDATED, (updated[1] as ExtensionSection.Installed).order)
    }

    @Test
    fun `the query, the kind and the NSFW setting filter every section`() {
        val queried = ExtensionSections.build(all, filter.copy(query = " DEX "))
        val novels = ExtensionSections.build(all, filter.copy(kind = KindFilter.NOVEL))
        val safe = ExtensionSections.build(all, filter.copy(isShowingNsfw = false))

        assertEquals(listOf(mangaDex), queried.flatMap { section -> section.items })
        assertEquals(listOf(novel), novels.flatMap { section -> section.items })
        assertTrue(safe.flatMap { section -> section.items }.none { item -> item.isNsfw })
    }

    @Test
    fun `nothing visible gives no section`() {
        assertEquals(emptyList<ExtensionSection>(), ExtensionSections.build(all, filter.copy(query = "nothing")))
    }
}
