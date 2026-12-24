package eu.kanade.tachiyomi.data.extension

import androidx.preference.PreferenceScreen
import eu.kanade.tachiyomi.extension.novel.InstalledNovelPlugin
import eu.kanade.tachiyomi.extension.novel.NovelPluginEntry
import eu.kanade.tachiyomi.extension.update.installedExtension
import eu.kanade.tachiyomi.feature.extensions.state.ExtensionInfo
import eu.kanade.tachiyomi.feature.extensions.state.ExtensionKind
import eu.kanade.tachiyomi.feature.extensions.state.ExtensionSourceInfo
import eu.kanade.tachiyomi.feature.extensions.state.ExtensionState
import eu.kanade.tachiyomi.novel.plugins.NovelPluginMeta
import eu.kanade.tachiyomi.source.ConfigurableSource
import eu.kanade.tachiyomi.source.Source
import eu.kanade.tachiyomi.source.model.FilterList
import eu.kanade.tachiyomi.source.model.MangasPage
import eu.kanade.tachiyomi.source.model.Page
import eu.kanade.tachiyomi.source.model.SChapter
import eu.kanade.tachiyomi.source.model.SManga
import eu.kanade.tachiyomi.source.online.HttpSource
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ExtensionDetailsMapperTest {
    private val installed =
        installedExtension("a").copy(
            isShared = false,
            sources =
                listOf(
                    FakeHttpSource(id = 1L, baseUrl = "https://fake.example/"),
                    FakeConfigurableSource(id = 2L),
                ),
        )

    @Test
    fun `an installed extension lists its sources with the hidden ones off`() {
        val details =
            ExtensionDetailsMapper.details(
                info = info(id = "a", state = ExtensionState.INSTALLED),
                installed = listOf(installed),
                plugins = emptyList(),
                hiddenSources = setOf("2"),
                isSharedPackage = { true },
            )

        assertEquals("a", details?.packageName)
        assertFalse(details?.isShared == true)
        assertEquals(
            listOf(
                ExtensionSourceInfo(
                    id = 1L,
                    name = "Fake 1",
                    lang = "en",
                    isEnabled = true,
                    isConfigurable = false,
                    baseUrl = "https://fake.example/",
                ),
                ExtensionSourceInfo(id = 2L, name = "Fake 2", lang = "pt", isEnabled = false, isConfigurable = true),
            ),
            details?.sources,
        )
    }

    @Test
    fun `two sources of one id are one row`() {
        val details =
            ExtensionDetailsMapper.details(
                info = info(id = "a", state = ExtensionState.INSTALLED),
                installed = listOf(installed.copy(sources = installed.sources + FakeConfigurableSource(id = 2L))),
                plugins = emptyList(),
                hiddenSources = emptySet(),
                isSharedPackage = { true },
            )

        assertEquals(listOf(1L, 2L), details?.run { sources.map { source -> source.id } })
    }

    @Test
    fun `an untrusted extension has no sources and asks Android whether it is shared`() {
        val details =
            ExtensionDetailsMapper.details(
                info = info(id = "r", state = ExtensionState.UNTRUSTED),
                installed = emptyList(),
                plugins = emptyList(),
                hiddenSources = emptySet(),
                isSharedPackage = { pkg -> pkg == "r" },
            )

        assertTrue(details?.isShared == true)
        assertEquals(emptyList<ExtensionSourceInfo>(), details?.sources)
    }

    @Test
    fun `a plugin is private and has its one source`() {
        val entry = NovelPluginEntry(id = "royal", name = "Royal Road", lang = "English", version = "1.0.2", url = "u")
        val plugin =
            InstalledNovelPlugin(
                entry = entry,
                meta = NovelPluginMeta(id = "royal", name = "Royal Road", site = "https://royal.example/"),
            )

        val details =
            ExtensionDetailsMapper.details(
                info = info(id = AppExtensionsCatalog.PLUGIN_PREFIX + "royal", kind = ExtensionKind.NOVEL),
                installed = emptyList(),
                plugins = listOf(plugin),
                hiddenSources = emptySet(),
                isSharedPackage = { true },
            )

        val sources = requireNotNull(details).sources

        assertEquals("royal", details.packageName)
        assertFalse(details.isShared)
        assertEquals(listOf(entry.sourceId), sources.map { source -> source.id })
        assertEquals("Royal Road", sources.single().name)
        assertEquals("https://royal.example/", sources.single().baseUrl)
    }

    @Test
    fun `an installed extension opens the repository of the index that offers it`() {
        val details =
            ExtensionDetailsMapper.details(
                info = info(id = "a"),
                installed = listOf(installed),
                plugins = emptyList(),
                hiddenSources = emptySet(),
                isSharedPackage = { true },
                repoUrls = mapOf("a" to "https://raw.githubusercontent.com/user/repo/main/index.min.json"),
            )

        assertEquals("https://github.com/user/repo", details?.repoUrl)
    }

    @Test
    fun `a repository address that is not a github index stays as it is`() {
        val details =
            ExtensionDetailsMapper.details(
                info = info(id = "a"),
                installed = listOf(installed),
                plugins = emptyList(),
                hiddenSources = emptySet(),
                isSharedPackage = { true },
                repoUrls = mapOf("a" to "https://repo.example/index.pb"),
            )

        assertEquals("https://repo.example/index.pb", details?.repoUrl)
    }

    @Test
    fun `an extension that is not on the device has no details`() {
        val missing =
            ExtensionDetailsMapper.details(
                info = info(id = "n", state = ExtensionState.AVAILABLE),
                installed = emptyList(),
                plugins = emptyList(),
                hiddenSources = emptySet(),
                isSharedPackage = { false },
            )
        val gone =
            ExtensionDetailsMapper.details(
                info = null,
                installed = listOf(installed),
                plugins = emptyList(),
                hiddenSources = emptySet(),
                isSharedPackage = { true },
            )

        assertNull(missing)
        assertNull(gone)
    }

    private fun info(
        id: String,
        state: ExtensionState = ExtensionState.INSTALLED,
        kind: ExtensionKind = ExtensionKind.MANGA,
    ) = ExtensionInfo(id = id, name = id, lang = "en", versionName = "1", state = state, kind = kind)

    private class FakeConfigurableSource(
        override val id: Long,
    ) : ConfigurableSource,
        Source by FakeSource(id = id, language = "pt") {
        override fun setupPreferenceScreen(screen: PreferenceScreen) = Unit

        override fun getSourcePreferences() = throw UnsupportedOperationException("unused")
    }

    private class FakeHttpSource(
        override val id: Long,
        override val baseUrl: String,
    ) : HttpSource() {
        override val name: String = "Fake $id"

        @Suppress("OVERRIDE_DEPRECATION") // Source.lang stays abstract in the extension ABI.
        override val lang: String = "en"

        override val language: String = "en"
        override val supportsLatest: Boolean = true
    }

    private open class FakeSource(
        override val id: Long,
        override val language: String,
    ) : Source {
        override val name: String = "Fake $id"
        override val supportsLatest: Boolean = true

        override fun getFilterList(): FilterList = FilterList()

        override suspend fun getPopularManga(page: Int): MangasPage = MangasPage(emptyList(), false)

        override suspend fun getLatestUpdates(page: Int): MangasPage = MangasPage(emptyList(), false)

        override suspend fun getSearchManga(
            page: Int,
            query: String,
            filters: FilterList,
        ): MangasPage = MangasPage(emptyList(), false)

        override suspend fun getMangaDetails(manga: SManga): SManga = manga

        override suspend fun getChapterList(manga: SManga): List<SChapter> = emptyList()

        override suspend fun getPageList(chapter: SChapter): List<Page> = emptyList()
    }
}
