package eu.kanade.tachiyomi.domain.browse

import eu.kanade.tachiyomi.core.domain.MediaKind
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class BrowseSourceListBuilderTest {
    private val local = BrowseSource(id = 0L, name = "Local source", language = "other", isLocal = true)
    private val mangaEn = BrowseSource(id = 1L, name = "Beta", language = "en", repository = "https://b.example/index")
    private val mangaEn2 =
        BrowseSource(id = 2L, name = "Alpha", language = "en", repository = "https://a.example/index")
    private val mangaJa = BrowseSource(id = 3L, name = "Gamma", language = "ja", repository = "https://a.example/index")
    private val noLanguage = BrowseSource(id = 4L, name = "Delta", language = "")
    private val novelEn =
        BrowseSource(
            id = 5L,
            name = "Novel Site",
            language = "en",
            kind = MediaKind.NOVEL,
            repository = "https://plugins.example/index",
        )
    private val nsfw = BrowseSource(id = 6L, name = "Nsfw", language = "en", isNsfw = true)
    private val all = listOf(local, mangaEn, mangaEn2, mangaJa, noLanguage, novelEn, nsfw)
    private val enabled = setOf("en", "ja", "")

    @Test
    fun `empty sources give an empty list without filter row`() {
        val list = BrowseSourceListBuilder.build(sources = emptyList(), settings = BrowseSourcesSettings())

        assertEquals(BrowseSourceList(), list)
    }

    @Test
    fun `sources are sorted by language, the empty one last, and by name inside`() {
        val list = build(BrowseSourcesSettings(enabledLanguages = enabled))

        assertEquals(listOf(BrowseSection.All), list.others.map { it.section })
        assertEquals(listOf(mangaEn2, mangaEn, novelEn, nsfw, mangaJa, local, noLanguage), list.sources())
    }

    @Test
    fun `disabled languages and hidden sources are left out`() {
        val list = build(BrowseSourcesSettings(enabledLanguages = setOf("en"), hiddenIds = setOf("2")))

        assertEquals(listOf(mangaEn, novelEn, nsfw, local), list.sources())
    }

    @Test
    fun `a source category limits the list, Local included`() {
        val list = build(BrowseSourcesSettings(enabledLanguages = enabled, categoryIds = setOf(2L, 3L)))

        assertEquals(setOf(2L, 3L), list.sources().map { source -> source.id }.toSet())
        assertFalse(list.isShowingContentTypeFilter)
    }

    @Test
    fun `local is always shown even when its language is off`() {
        val list = build(BrowseSourcesSettings(enabledLanguages = emptySet()))

        assertEquals(listOf(local), list.sources())
    }

    @Test
    fun `local can be hidden like any source`() {
        val list = build(BrowseSourcesSettings(enabledLanguages = emptySet(), hiddenIds = setOf("0")))

        assertTrue(list.others.isEmpty())
    }

    @Test
    fun `nsfw sources are dropped when nsfw is off`() {
        val shown = build(BrowseSourcesSettings(enabledLanguages = setOf("en")))
        val hidden = build(BrowseSourcesSettings(enabledLanguages = setOf("en"), isShowingNsfw = false))

        assertTrue(nsfw in shown.sources())
        assertFalse(nsfw in hidden.sources())
    }

    @Test
    fun `pinned sources leave the others`() {
        val list = build(BrowseSourcesSettings(enabledLanguages = setOf("en", "ja"), pinnedIds = setOf("3", "1")))

        assertEquals(listOf(mangaEn, mangaJa), list.pinned.map { it.source })
        assertTrue(list.pinned.all { it.isPinned })
        assertEquals(listOf(mangaEn2, novelEn, nsfw, local), list.sources())
        assertTrue(
            list.others
                .single()
                .rows
                .none { it.isPinned },
        )
    }

    @Test
    fun `a pinned and hidden source is not shown`() {
        val list =
            build(BrowseSourcesSettings(enabledLanguages = setOf("en"), pinnedIds = setOf("1"), hiddenIds = setOf("1")))

        assertTrue(list.pinned.isEmpty())
        assertFalse(mangaEn in list.sources())
    }

    @Test
    fun `the last used source leads the others`() {
        val list = build(BrowseSourcesSettings(enabledLanguages = setOf("en", "ja"), lastUsedId = 3L))

        assertEquals(listOf(mangaJa, mangaEn2, mangaEn, novelEn, nsfw, local), list.sources())
        assertEquals(
            listOf(mangaJa),
            list.others
                .single()
                .rows
                .filter { it.isLastUsed }
                .map { it.source },
        )
    }

    @Test
    fun `a pinned last used source keeps its place among the pinned ones`() {
        val list =
            build(BrowseSourcesSettings(enabledLanguages = setOf("en"), pinnedIds = setOf("1", "2"), lastUsedId = 1L))

        assertEquals(listOf(mangaEn2, mangaEn), list.pinned.map { it.source })
    }

    @Test
    fun `a hidden or disabled last used source stays hidden`() {
        val hidden =
            build(BrowseSourcesSettings(enabledLanguages = setOf("en"), hiddenIds = setOf("2"), lastUsedId = 2L))
        val disabled = build(BrowseSourcesSettings(enabledLanguages = setOf("en"), lastUsedId = 3L))

        assertFalse(mangaEn2 in hidden.sources())
        assertFalse(mangaJa in disabled.sources())
    }

    @Test
    fun `the content type row shows only when both kinds are enabled`() {
        assertTrue(build(BrowseSourcesSettings(enabledLanguages = setOf("en"))).isShowingContentTypeFilter)
        assertFalse(build(BrowseSourcesSettings(enabledLanguages = setOf("ja"))).isShowingContentTypeFilter)
        assertFalse(
            BrowseSourceListBuilder
                .build(sources = listOf(novelEn), settings = BrowseSourcesSettings(enabledLanguages = setOf("en")))
                .isShowingContentTypeFilter,
        )
    }

    @Test
    fun `hidden and nsfw sources do not count for the content type row`() {
        val sources = listOf(mangaEn, novelEn)

        val hidden = BrowseSourcesSettings(enabledLanguages = setOf("en"), hiddenIds = setOf("5"))
        val nsfwNovel = listOf(mangaEn, novelEn.copy(isNsfw = true))
        val noNsfw = BrowseSourcesSettings(enabledLanguages = setOf("en"), isShowingNsfw = false)

        assertFalse(BrowseSourceListBuilder.build(sources = sources, settings = hidden).isShowingContentTypeFilter)
        assertFalse(BrowseSourceListBuilder.build(sources = nsfwNovel, settings = noNsfw).isShowingContentTypeFilter)
    }

    @Test
    fun `local counts as manga for the content type`() {
        val list =
            BrowseSourceListBuilder.build(
                sources = listOf(local, novelEn),
                settings = BrowseSourcesSettings(enabledLanguages = setOf("en"), contentType = SourceContentType.MANGA),
            )

        assertTrue(list.isShowingContentTypeFilter)
        assertEquals(listOf(local), list.sources())
    }

    @Test
    fun `the content type filters the list`() {
        val novels =
            build(BrowseSourcesSettings(enabledLanguages = setOf("en"), contentType = SourceContentType.NOVEL))

        assertEquals(listOf(novelEn), novels.sources())
    }

    @Test
    fun `the content type is ignored while the row is not shown`() {
        val list = build(BrowseSourcesSettings(enabledLanguages = setOf("ja"), contentType = SourceContentType.NOVEL))

        assertEquals(listOf(mangaJa, local), list.sources())
    }

    @Test
    fun `a search lists the matches in one group, pinned ones included`() {
        val list =
            build(
                BrowseSourcesSettings(
                    enabledLanguages = setOf("en"),
                    pinnedIds = setOf("1", "2"),
                    isGroupedByRepository = true,
                    query = " ALP ",
                ),
            )

        assertTrue(list.pinned.isEmpty())
        assertEquals(
            listOf(BrowseSourceGroup(BrowseSection.All, listOf(BrowseSourceRow(mangaEn2, isPinned = true)))),
            list.others,
        )
    }

    @Test
    fun `a query that matches nothing gives no groups but keeps the filter row`() {
        val list = build(BrowseSourcesSettings(enabledLanguages = setOf("en"), query = "zzz"))

        assertTrue(list.others.isEmpty())
        assertTrue(list.isShowingContentTypeFilter)
    }

    @Test
    fun `repository grouping sorts repositories then unknown then local`() {
        val list =
            build(
                BrowseSourcesSettings(
                    enabledLanguages = enabled,
                    isGroupedByRepository = true,
                    pinnedIds = setOf("3"),
                ),
            )

        assertEquals(
            listOf(
                BrowseSection.Repository("https://a.example/index"),
                BrowseSection.Repository("https://b.example/index"),
                BrowseSection.Repository("https://plugins.example/index"),
                BrowseSection.Repository(null),
                BrowseSection.Local,
            ),
            list.others.map { it.section },
        )
        assertEquals(listOf(mangaJa), list.pinned.map { it.source })
        assertEquals(listOf(mangaEn2), list.others[0].rows.map { it.source })
        assertEquals(listOf(nsfw, noLanguage), list.others[3].rows.map { it.source })
    }

    private fun build(settings: BrowseSourcesSettings): BrowseSourceList =
        BrowseSourceListBuilder.build(sources = all, settings = settings)

    private fun BrowseSourceList.sources(): List<BrowseSource> =
        others.flatMap { group -> group.rows.map { it.source } }
}
