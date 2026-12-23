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

        assertEquals(BrowseSourceList(groups = emptyList(), isShowingContentTypeFilter = false), list)
    }

    @Test
    fun `languages are sorted with the empty language last and names sorted inside`() {
        val list = build(BrowseSourcesSettings(enabledLanguages = enabled))

        assertEquals(
            listOf(
                BrowseSection.Language("en"),
                BrowseSection.Language("ja"),
                BrowseSection.Language("other"),
                BrowseSection.Language(""),
            ),
            list.groups.map { it.section },
        )
        assertEquals(listOf(mangaEn2, mangaEn, novelEn, nsfw), list.groups[0].rows.map { it.source })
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

        assertEquals(listOf(BrowseSourceGroup(BrowseSection.Language("other"), listOf(row(local)))), list.groups)
    }

    @Test
    fun `local can be hidden like any source`() {
        val list = build(BrowseSourcesSettings(enabledLanguages = emptySet(), hiddenIds = setOf("0")))

        assertTrue(list.groups.isEmpty())
    }

    @Test
    fun `nsfw sources are dropped when nsfw is off`() {
        val shown = build(BrowseSourcesSettings(enabledLanguages = setOf("en")))
        val hidden = build(BrowseSourcesSettings(enabledLanguages = setOf("en"), isShowingNsfw = false))

        assertTrue(nsfw in shown.sources())
        assertFalse(nsfw in hidden.sources())
    }

    @Test
    fun `pinned sources appear on top and again in their language`() {
        val list = build(BrowseSourcesSettings(enabledLanguages = setOf("en", "ja"), pinnedIds = setOf("3", "1")))

        assertEquals(BrowseSection.Pinned, list.groups.first().section)
        assertEquals(
            listOf(mangaEn, mangaJa),
            list.groups
                .first()
                .rows
                .map { it.source },
        )
        assertTrue(
            list.groups
                .first()
                .rows
                .all { it.isPinned },
        )

        val english = list.groups.single { it.section == BrowseSection.Language("en") }

        assertEquals(listOf(false, true, false, false), english.rows.map { it.isPinned })
    }

    @Test
    fun `a pinned source shows once in the pinned section however often it is listed in the setting`() {
        val pinnedIds = BrowseSourcePreferences.togglePinned(pinnedIds = setOf("1"), sourceId = 3L) + "1"
        val list = build(BrowseSourcesSettings(enabledLanguages = setOf("en", "ja"), pinnedIds = pinnedIds))

        assertEquals(
            listOf(mangaEn, mangaJa),
            list.groups
                .first()
                .rows
                .map { it.source },
        )
    }

    @Test
    fun `a pinned and hidden source is not shown`() {
        val list =
            build(BrowseSourcesSettings(enabledLanguages = setOf("en"), pinnedIds = setOf("1"), hiddenIds = setOf("1")))

        assertFalse(list.groups.any { it.section == BrowseSection.Pinned })
        assertFalse(mangaEn in list.sources())
    }

    @Test
    fun `last used is shown after pinned when it is not pinned`() {
        val list = build(BrowseSourcesSettings(enabledLanguages = setOf("en"), pinnedIds = setOf("1"), lastUsedId = 2L))

        assertEquals(listOf(BrowseSection.Pinned, BrowseSection.LastUsed), list.groups.take(2).map { it.section })
        assertEquals(listOf(mangaEn2), list.groups[1].rows.map { it.source })
    }

    @Test
    fun `a pinned last used source has no last used section`() {
        val list = build(BrowseSourcesSettings(enabledLanguages = setOf("en"), pinnedIds = setOf("2"), lastUsedId = 2L))

        assertFalse(list.groups.any { it.section == BrowseSection.LastUsed })
    }

    @Test
    fun `a hidden or disabled last used source is still shown as in J2K`() {
        val hidden =
            build(BrowseSourcesSettings(enabledLanguages = setOf("en"), hiddenIds = setOf("2"), lastUsedId = 2L))
        val disabled = build(BrowseSourcesSettings(enabledLanguages = setOf("en"), lastUsedId = 3L))

        assertEquals(listOf(mangaEn2), hidden.lastUsedSources())
        assertEquals(listOf(mangaJa), disabled.lastUsedSources())
    }

    @Test
    fun `an nsfw last used source is dropped when nsfw is off`() {
        val list = build(BrowseSourcesSettings(enabledLanguages = setOf("en"), isShowingNsfw = false, lastUsedId = 6L))

        assertTrue(list.lastUsedSources().isEmpty())
    }

    @Test
    fun `an unknown last used id has no section`() {
        val list = build(BrowseSourcesSettings(enabledLanguages = setOf("en"), lastUsedId = 99L))

        assertTrue(list.lastUsedSources().isEmpty())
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
    fun `the content type filters the list and the last used source`() {
        val novels =
            build(
                BrowseSourcesSettings(
                    enabledLanguages = setOf("en"),
                    contentType = SourceContentType.NOVEL,
                    lastUsedId = 1L,
                ),
            )

        assertEquals(listOf(novelEn), novels.sources())
        assertTrue(novels.lastUsedSources().isEmpty())
    }

    @Test
    fun `the content type is ignored while the row is not shown`() {
        val list =
            build(
                BrowseSourcesSettings(
                    enabledLanguages = setOf("ja"),
                    contentType = SourceContentType.NOVEL,
                    lastUsedId = 3L,
                ),
            )

        assertEquals(listOf(mangaJa, local), list.sources())
        assertEquals(listOf(mangaJa), list.lastUsedSources())
    }

    @Test
    fun `the query filters every section by name ignoring case`() {
        val list =
            build(
                BrowseSourcesSettings(
                    enabledLanguages = setOf("en"),
                    pinnedIds = setOf("1", "2"),
                    lastUsedId = 5L,
                    query = " ALP ",
                ),
            )

        assertEquals(listOf(BrowseSection.Pinned, BrowseSection.Language("en")), list.groups.map { it.section })
        assertEquals(listOf(mangaEn2), list.groups.flatMap { group -> group.rows.map { it.source } }.distinct())
    }

    @Test
    fun `a query that matches nothing gives no groups but keeps the filter row`() {
        val list = build(BrowseSourcesSettings(enabledLanguages = setOf("en"), query = "zzz"))

        assertTrue(list.groups.isEmpty())
        assertTrue(list.isShowingContentTypeFilter)
    }

    @Test
    fun `repository grouping sorts repositories then unknown then local`() {
        val list =
            build(
                BrowseSourcesSettings(
                    enabledLanguages = enabled,
                    grouping = BrowseGrouping.REPOSITORY,
                    pinnedIds = setOf("3"),
                ),
            )

        assertEquals(
            listOf(
                BrowseSection.Pinned,
                BrowseSection.Repository("https://a.example/index"),
                BrowseSection.Repository("https://b.example/index"),
                BrowseSection.Repository("https://plugins.example/index"),
                BrowseSection.Repository(null),
                BrowseSection.Local,
            ),
            list.groups.map { it.section },
        )
        assertEquals(listOf(mangaEn2, mangaJa), list.groups[1].rows.map { it.source })
        assertEquals(listOf(nsfw, noLanguage), list.groups[4].rows.map { it.source })
    }

    @Test
    fun `rows in language sections never show the language`() {
        val list = build(BrowseSourcesSettings(enabledLanguages = setOf("en"), lastUsedId = 3L))

        assertTrue(
            list.groups
                .filter { it.section is BrowseSection.Language }
                .flatMap { it.rows }
                .none { it.isShowingLanguage },
        )
        assertEquals(
            listOf(true),
            list.groups
                .single { it.section == BrowseSection.LastUsed }
                .rows
                .map { it.isShowingLanguage },
        )
    }

    @Test
    fun `pinned last used and repository rows apply the language rule`() {
        val multilingual =
            BrowseSource(
                id = 7L,
                name = "Multi",
                language = "en",
                extensionLanguage = "all",
                isExtensionAllOnly = false,
            )
        val settings =
            BrowseSourcesSettings(enabledLanguages = setOf("en", "ja"), pinnedIds = setOf("7"), lastUsedId = 1L)

        val byLanguage = BrowseSourceListBuilder.build(sources = listOf(multilingual, mangaEn), settings = settings)
        val byRepository =
            BrowseSourceListBuilder.build(
                sources = listOf(multilingual),
                settings = settings.copy(grouping = BrowseGrouping.REPOSITORY, pinnedIds = emptySet()),
            )

        assertEquals(
            listOf(
                BrowseSourceGroup(
                    BrowseSection.Pinned,
                    listOf(BrowseSourceRow(multilingual, isPinned = true, isShowingLanguage = true)),
                ),
                BrowseSourceGroup(BrowseSection.LastUsed, listOf(row(mangaEn))),
                BrowseSourceGroup(
                    BrowseSection.Language("en"),
                    listOf(row(mangaEn), BrowseSourceRow(multilingual, isPinned = true, isShowingLanguage = false)),
                ),
            ),
            byLanguage.groups,
        )
        assertEquals(listOf(true), byRepository.groups.flatMap { group -> group.rows.map { it.isShowingLanguage } })
    }

    private fun build(settings: BrowseSourcesSettings): BrowseSourceList =
        BrowseSourceListBuilder.build(sources = all, settings = settings)

    private fun row(source: BrowseSource): BrowseSourceRow =
        BrowseSourceRow(source = source, isPinned = false, isShowingLanguage = false)

    private fun BrowseSourceList.sources(): List<BrowseSource> =
        groups.filter { it.section is BrowseSection.Language }.flatMap { group -> group.rows.map { it.source } }

    private fun BrowseSourceList.lastUsedSources(): List<BrowseSource> =
        groups.filter { it.section == BrowseSection.LastUsed }.flatMap { group -> group.rows.map { it.source } }
}
