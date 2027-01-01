package eu.kanade.tachiyomi.data.extension

import androidx.preference.PreferenceScreen
import eu.kanade.tachiyomi.extension.ExtensionStatus
import eu.kanade.tachiyomi.extension.FailedExtension
import eu.kanade.tachiyomi.extension.LoadFailure
import eu.kanade.tachiyomi.extension.UntrustedExtension
import eu.kanade.tachiyomi.extension.novel.InstalledNovelPlugin
import eu.kanade.tachiyomi.extension.novel.NovelPluginEntry
import eu.kanade.tachiyomi.extension.update.availableExtension
import eu.kanade.tachiyomi.extension.update.installedExtension
import eu.kanade.tachiyomi.feature.extensions.state.ExtensionKind
import eu.kanade.tachiyomi.feature.extensions.state.ExtensionLoadError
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
import org.junit.Assert.assertNull
import org.junit.Test

class ExtensionCatalogMapperTest {
    @Test
    fun `installed, untrusted and available packages get their states`() {
        val rows =
            ExtensionCatalogMapper.extensions(
                installed = listOf(installedExtension("a"), installedExtension("b"), installedExtension("c")),
                untrusted =
                    listOf(
                        UntrustedExtension(
                            name = "Rogue",
                            pkgName = "r",
                            versionName = "1",
                            versionCode = 1,
                            libVersion = 1.5,
                            signers = listOf("x"),
                        ),
                    ),
                available =
                    listOf(
                        availableExtension("a", versionCode = 4),
                        availableExtension("a", versionCode = 7),
                        availableExtension("r"),
                        availableExtension("n"),
                    ),
                statuses =
                    mapOf(
                        "a" to ExtensionStatus(hasUpdate = true, isObsolete = false, repoUrl = null),
                        "b" to ExtensionStatus(hasUpdate = false, isObsolete = true, repoUrl = null),
                    ),
                times = { pkg -> if (pkg == "c") PackageTimes(installedAt = 10, updatedAt = 20) else PackageTimes() },
            )

        assertEquals(
            listOf(
                "a" to ExtensionState.HAS_UPDATE,
                "b" to ExtensionState.OBSOLETE,
                "c" to ExtensionState.INSTALLED,
                "r" to ExtensionState.UNTRUSTED,
                "n" to ExtensionState.AVAILABLE,
            ),
            rows.map { row -> row.id to row.state },
        )
        assertEquals("x.png", rows[0].iconUrl)
        assertNull(rows[1].iconUrl)
        assertEquals(20L, rows[2].updatedAt)
        assertEquals("en", rows[3].lang)
    }

    @Test
    fun `a package that failed to load is listed as installed with why, and with its update`() {
        val failed =
            listOf("old" to LoadFailure.UnsupportedLibVersion(1.2), "bad" to LoadFailure.MissingSourceClass)
                .map { (pkgName, failure) ->
                    FailedExtension(
                        name = pkgName,
                        pkgName = pkgName,
                        versionName = "1.2.3",
                        versionCode = 5,
                        libVersion = 1.6,
                        isNsfw = false,
                        failure = failure,
                    )
                }

        val rows =
            ExtensionCatalogMapper.extensions(
                installed = emptyList(),
                untrusted = emptyList(),
                available =
                    listOf(availableExtension("old", versionCode = 6), availableExtension("bad", versionCode = 5)),
                statuses = emptyMap(),
                times = { PackageTimes() },
                failed = failed,
            )

        assertEquals(
            listOf(
                Triple("old", ExtensionState.HAS_UPDATE, ExtensionLoadError.UNSUPPORTED_VERSION),
                Triple("bad", ExtensionState.INSTALLED, ExtensionLoadError.COULD_NOT_LOAD),
            ),
            rows.map { row -> Triple(row.id, row.state, row.loadError) },
        )
    }

    @Test
    fun `a package still in the list it left gets one row`() {
        val untrusted =
            UntrustedExtension(
                name = "a",
                pkgName = "a",
                versionName = "1",
                versionCode = 1,
                libVersion = 1.6,
                signers = listOf("x"),
            )
        val failed =
            FailedExtension(
                name = "a",
                pkgName = "a",
                versionName = "1",
                versionCode = 1,
                libVersion = 1.6,
                isNsfw = false,
                failure = LoadFailure.MissingSourceClass,
            )

        val rows =
            ExtensionCatalogMapper.extensions(
                installed = listOf(installedExtension("a")),
                untrusted = listOf(untrusted, untrusted.copy(pkgName = "b")),
                available = emptyList(),
                statuses = emptyMap(),
                times = { PackageTimes() },
                failed = listOf(failed, failed.copy(pkgName = "b")),
            )

        assertEquals(
            listOf("a" to ExtensionState.INSTALLED, "b" to ExtensionState.UNTRUSTED),
            rows.map { row -> row.id to row.state },
        )
    }

    @Test
    fun `a plugin with a newer version in an index has an update and others are offered`() {
        val installed =
            NovelPluginEntry(id = "royal", name = "Royal Road", lang = "English", version = "1.0.2", url = "u")
        val rows =
            ExtensionCatalogMapper.plugins(
                installed =
                    listOf(
                        InstalledNovelPlugin(
                            entry = installed,
                            meta = NovelPluginMeta(id = "royal", name = "Royal Road", site = "https://royal.example/"),
                        ),
                    ),
                index =
                    listOf(
                        installed.copy(version = "1.0.10"),
                        installed.copy(version = "1.0.9"),
                        NovelPluginEntry(id = "wuxia", name = "Wuxia", version = "2.0.0", url = "w"),
                    ),
            )

        assertEquals(
            listOf("lnreader:royal" to ExtensionState.HAS_UPDATE, "lnreader:wuxia" to ExtensionState.AVAILABLE),
            rows.map { row -> row.id to row.state },
        )
        assertEquals("1.0.2", rows[0].versionName)
        assertEquals(ExtensionKind.NOVEL, rows[1].kind)
        assertEquals(
            listOf(
                source(id = installed.sourceId, name = "Royal Road", lang = "en", baseUrl = "https://royal.example/"),
            ),
            rows[0].sources,
        )
    }

    @Test
    fun `an installed extension lists each source once, and the index that offers it`() {
        val loaded =
            installedExtension("a").copy(
                sources =
                    listOf(
                        FakeHttpSource(id = 1L, baseUrl = "https://fake.example/"),
                        FakeConfigurableSource(id = 2L),
                        FakeConfigurableSource(id = 2L),
                    ),
            )
        val status = ExtensionStatus(hasUpdate = false, isObsolete = false, repoUrl = "https://r.example")
        val rows =
            ExtensionCatalogMapper.extensions(
                installed = listOf(loaded),
                untrusted = emptyList(),
                available = emptyList(),
                statuses = mapOf("a" to status),
                times = { PackageTimes() },
            )

        assertEquals(
            listOf(
                source(id = 1L, name = "Fake 1", lang = "en", baseUrl = "https://fake.example/"),
                source(id = 2L, name = "Fake 2", lang = "pt", isConfigurable = true),
            ),
            rows.single().sources,
        )
        assertEquals("https://r.example", rows.single().repoUrl)
    }

    private fun source(
        id: Long,
        name: String,
        lang: String,
        isConfigurable: Boolean = false,
        baseUrl: String? = null,
    ) = ExtensionSourceInfo(id = id, name = name, lang = lang, isConfigurable = isConfigurable, baseUrl = baseUrl)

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
