package eu.kanade.tachiyomi.ui.browse

import eu.kanade.tachiyomi.core.preferences.Preferences
import eu.kanade.tachiyomi.domain.browse.BrowseSource
import eu.kanade.tachiyomi.domain.browse.SourceSettingChange
import eu.kanade.tachiyomi.domain.browse.SourceSettingItem
import eu.kanade.tachiyomi.feature.browse.BrowseClock
import eu.kanade.tachiyomi.feature.browse.state.BrowseSourceIcons
import eu.kanade.tachiyomi.feature.browse.state.BrowseSources
import eu.kanade.tachiyomi.feature.browse.state.BrowseViewModel
import eu.kanade.tachiyomi.feature.browse.state.LocalFolderAccess
import eu.kanade.tachiyomi.feature.browse.state.LocalFoldersViewModel
import eu.kanade.tachiyomi.feature.browse.state.SourceCategorySettingsViewModel
import eu.kanade.tachiyomi.feature.browse.state.SourceSettingsRepository
import eu.kanade.tachiyomi.feature.browse.state.SourceSettingsViewModelFactory
import eu.kanade.tachiyomi.feature.browse.state.SourceShelves
import eu.kanade.tachiyomi.feature.browse.state.SourcesFilterViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.UnconfinedTestDispatcher

/** The source that app tests list in Browse. */
internal val TEST_BROWSE_SOURCE = BrowseSource(id = 7L, name = "Test source", language = "en")

/** A source with settings, which its Browse row's menu opens. */
internal val TEST_CONFIGURABLE_SOURCE =
    BrowseSource(id = 8L, name = "Configurable source", language = "en", isConfigurable = true)

/** The one setting every source has in app tests. */
internal val TEST_SOURCE_SETTING =
    SourceSettingItem.Switch(key = "nsfw", title = "Show adult titles", isChecked = false)

/** A Browse tab over [sources], with no icons and a fixed clock. */
@OptIn(ExperimentalCoroutinesApi::class)
internal fun testBrowseViewModel(
    preferences: Preferences,
    sources: List<BrowseSource> = emptyList(),
): BrowseViewModel =
    testSourceServices(preferences, sources).let { services ->
        BrowseViewModel(
            services = services,
            shelves =
                SourceShelves(
                    catalogs = services.catalogs,
                    clock = BrowseClock { 0L },
                    dispatcher = UnconfinedTestDispatcher(),
                ),
            icons = noBrowseSourceIcons(),
            clock = BrowseClock { 0L },
            defaultDispatcher = UnconfinedTestDispatcher(),
        )
    }

/** The settings' source category dialogs over [sources]. */
internal fun testSourceCategorySettingsViewModel(
    preferences: Preferences,
    sources: List<BrowseSource> = emptyList(),
): SourceCategorySettingsViewModel =
    SourceCategorySettingsViewModel(preferences = preferences, sources = fixedBrowseSources(sources))

/** The sources filter over [sources]. */
@OptIn(ExperimentalCoroutinesApi::class)
internal fun testSourcesFilterViewModel(
    preferences: Preferences,
    sources: List<BrowseSource> = emptyList(),
): SourcesFilterViewModel =
    SourcesFilterViewModel(
        preferences = preferences,
        sources = fixedBrowseSources(sources),
        defaultDispatcher = UnconfinedTestDispatcher(),
    )

/** Local folders with no stored folder and no grant. */
@OptIn(ExperimentalCoroutinesApi::class)
internal fun testLocalFoldersViewModel(preferences: Preferences): LocalFoldersViewModel =
    LocalFoldersViewModel(
        preferences = preferences,
        access = NoLocalFolderAccess,
        defaultDispatcher = UnconfinedTestDispatcher(),
    )

/** Source settings that hold [TEST_SOURCE_SETTING] and keep no change. */
internal fun testSourceSettingsViewModelFactory(): SourceSettingsViewModelFactory =
    SourceSettingsViewModelFactory(
        object : SourceSettingsRepository {
            override suspend fun load(sourceId: Long): List<SourceSettingItem> = listOf(TEST_SOURCE_SETTING)

            override suspend fun apply(
                sourceId: Long,
                change: SourceSettingChange,
            ): List<SourceSettingItem> = listOf(TEST_SOURCE_SETTING)

            override suspend fun clearCookies(sourceId: Long): Int = 0
        },
    )

private object NoLocalFolderAccess : LocalFolderAccess {
    override fun grantedTrees(): Set<String> = emptySet()

    override fun keep(uri: String): Boolean = false

    override fun release(uri: String) = Unit

    override fun documentId(uri: String): String? = null
}

internal fun fixedBrowseSources(list: List<BrowseSource>): BrowseSources =
    object : BrowseSources {
        override val sources: Flow<List<BrowseSource>> = flowOf(list)

        override fun packageOf(sourceId: Long): String? = null
    }

internal fun noBrowseSourceIcons(): BrowseSourceIcons =
    object : BrowseSourceIcons {
        override val icons: Flow<Map<Long, String>> = flowOf(emptyMap())
    }
