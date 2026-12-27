package eu.kanade.tachiyomi.domain.browse

import eu.kanade.tachiyomi.core.domain.MediaKind
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class SourcesFilterBuilderTest {
    private val local = BrowseSource(id = 0L, name = "Local source", language = "other", isLocal = true)
    private val beta = BrowseSource(id = 1L, name = "Beta", language = "en")
    private val alpha = BrowseSource(id = 2L, name = "Alpha", language = "en")
    private val novel = BrowseSource(id = 3L, name = "Novel Site", language = "en", kind = MediaKind.NOVEL)
    private val japanese = BrowseSource(id = 4L, name = "Gamma", language = "ja")
    private val french = BrowseSource(id = 5L, name = "Delta", language = "fr")
    private val nsfw = BrowseSource(id = 6L, name = "Adult", language = "fr", isNsfw = true)
    private val all = listOf(local, beta, alpha, novel, japanese, french, nsfw)

    @Test
    fun `no sources give no groups`() {
        assertTrue(SourcesFilterBuilder.build(sources = emptyList(), settings = SourcesFilterSettings()).isEmpty())
    }

    @Test
    fun `enabled languages come first and the others list their sources unchecked`() {
        val groups = build(SourcesFilterSettings(enabledLanguages = setOf("ja", "fr")))

        assertEquals(listOf("fr", "ja", "en"), groups.map { it.language })
        assertEquals(listOf(true, true, false), groups.map { it.isEnabled })
        assertEquals(listOf(nsfw, french), groups[0].rows.map { it.source })
        assertEquals(listOf(alpha to false, beta to false, novel to false), groups[2].checks())
        assertEquals(listOf(0 to 3, 2 to 2), listOf(groups[2], groups[0]).map { it.checkedCount to it.count })
    }

    @Test
    fun `local is never listed`() {
        val groups = build(SourcesFilterSettings(enabledLanguages = setOf("other", "en")))

        assertTrue(groups.none { it.language == "other" })
    }

    @Test
    fun `checked state follows the hidden set`() {
        val group = build(SourcesFilterSettings(enabledLanguages = setOf("en"), hiddenIds = setOf("1"))).first()

        assertEquals(listOf(alpha to true, beta to false, novel to true), group.checks())
        assertEquals(2 to 3, group.checkedCount to group.count)
        assertEquals(false, group.isAllChecked)
    }

    @Test
    fun `enabled sort puts hidden sources after the rest`() {
        val settings =
            SourcesFilterSettings(enabledLanguages = setOf("en"), hiddenIds = setOf("2"), sort = SourcesSort.ENABLED)

        assertEquals(listOf(beta, novel, alpha), build(settings).first().rows.map { it.source })
    }

    @Test
    fun `the query keeps the languages with a match and still counts all their sources`() {
        val groups =
            build(SourcesFilterSettings(enabledLanguages = setOf("en", "ja"), hiddenIds = setOf("1"), query = "alp"))

        assertEquals(listOf("en"), groups.map { it.language })
        assertEquals(listOf(alpha to true), groups.single().checks())
        assertEquals(2 to 3, groups.single().checkedCount to groups.single().count)
    }

    @Test
    fun `the first source of a language that is off is shown alone`() {
        val settings = SourcesFilterSettings(enabledLanguages = setOf("ja"), hiddenIds = setOf("1", "4"))

        assertEquals(
            setOf("2", "3", "4"),
            SourcesFilterBuilder.showOnly(sources = all, settings = settings, language = "en", sourceId = 1L),
        )
    }

    @Test
    fun `nsfw sources are left out when nsfw is off`() {
        val groups = build(SourcesFilterSettings(enabledLanguages = setOf("fr"), isShowingNsfw = false))

        assertEquals(listOf(french), groups.first().rows.map { it.source })
    }

    @Test
    fun `toggling a language adds or removes it`() {
        assertEquals(
            setOf("en", "ja"),
            SourcesFilterBuilder.toggleLanguage(setOf("en"), language = "ja", isEnabled = true),
        )
        assertEquals(
            setOf("en"),
            SourcesFilterBuilder.toggleLanguage(setOf("en", "ja"), language = "ja", isEnabled = false),
        )
    }

    @Test
    fun `the all checkbox of a language covers every source of it whatever the query`() {
        val settings = SourcesFilterSettings(enabledLanguages = setOf("en"), hiddenIds = setOf("4"), query = "alp")

        val hidden =
            SourcesFilterBuilder.toggleLanguageSources(
                sources = all,
                settings = settings,
                language = "en",
                isChecked = false,
            )
        val shown =
            SourcesFilterBuilder.toggleLanguageSources(
                sources = all,
                settings = settings.copy(hiddenIds = hidden),
                language = "en",
                isChecked = true,
            )

        assertEquals(setOf("1", "2", "3", "4"), hidden)
        assertEquals(setOf("4"), shown)
    }

    @Test
    fun `disable all covers only enabled languages and the query`() {
        val settings = SourcesFilterSettings(enabledLanguages = setOf("en", "fr"), hiddenIds = setOf("9"), query = "ta")

        val result = SourcesFilterBuilder.toggleAll(sources = all, settings = settings, isEnabled = false)

        assertEquals(SourcesToggleResult(hiddenIds = setOf("9", "1", "5"), count = 2), result)
    }

    @Test
    fun `enable all without query unhides every source of enabled languages only`() {
        val settings = SourcesFilterSettings(enabledLanguages = setOf("en"), hiddenIds = setOf("1", "2", "4"))

        val result = SourcesFilterBuilder.toggleAll(sources = all, settings = settings, isEnabled = true)

        assertEquals(SourcesToggleResult(hiddenIds = setOf("4"), count = 3), result)
    }

    private fun build(settings: SourcesFilterSettings): List<SourcesFilterGroup> =
        SourcesFilterBuilder.build(sources = all, settings = settings)

    private fun SourcesFilterGroup.checks(): List<Pair<BrowseSource, Boolean>> =
        rows.map { row -> row.source to row.isChecked }
}
