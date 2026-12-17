package eu.kanade.tachiyomi.ui.browse

import eu.kanade.tachiyomi.core.preferences.Preferences
import eu.kanade.tachiyomi.domain.browse.BrowseSource
import eu.kanade.tachiyomi.feature.browse.BrowseClock
import eu.kanade.tachiyomi.feature.browse.state.BrowseSourceIcons
import eu.kanade.tachiyomi.feature.browse.state.BrowseSources
import eu.kanade.tachiyomi.feature.browse.state.BrowseViewModel
import eu.kanade.tachiyomi.feature.browse.state.LocalFolderAccess
import eu.kanade.tachiyomi.feature.browse.state.LocalFoldersViewModel
import eu.kanade.tachiyomi.feature.browse.state.SourcesFilterViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.UnconfinedTestDispatcher

/** The source that app tests list in Browse. */
internal val TEST_BROWSE_SOURCE = BrowseSource(id = 7L, name = "Test source", language = "en")

/** A Browse tab over [sources], with no icons and a fixed clock. */
@OptIn(ExperimentalCoroutinesApi::class)
internal fun testBrowseViewModel(
    preferences: Preferences,
    sources: List<BrowseSource> = emptyList(),
): BrowseViewModel =
    BrowseViewModel(
        preferences = preferences,
        sources = fixedBrowseSources(sources),
        icons = noBrowseSourceIcons(),
        clock = BrowseClock { 0L },
        defaultDispatcher = UnconfinedTestDispatcher(),
    )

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

private object NoLocalFolderAccess : LocalFolderAccess {
    override fun grantedTrees(): Set<String> = emptySet()

    override fun keep(uri: String): Boolean = false

    override fun release(uri: String) = Unit

    override fun documentId(uri: String): String? = null
}

private fun fixedBrowseSources(list: List<BrowseSource>): BrowseSources =
    object : BrowseSources {
        override val sources: Flow<List<BrowseSource>> = flowOf(list)

        override fun packageOf(sourceId: Long): String? = null
    }

private fun noBrowseSourceIcons(): BrowseSourceIcons =
    object : BrowseSourceIcons {
        override val icons: Flow<Map<Long, String>> = flowOf(emptyMap())
    }
