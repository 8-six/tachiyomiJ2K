package eu.kanade.tachiyomi.feature.browse.state

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.zacsweers.metro.Inject
import eu.kanade.tachiyomi.core.preferences.Preferences
import eu.kanade.tachiyomi.domain.browse.BrowseGrouping
import eu.kanade.tachiyomi.domain.browse.BrowseSource
import eu.kanade.tachiyomi.domain.browse.BrowseSourceList
import eu.kanade.tachiyomi.domain.browse.BrowseSourceListBuilder
import eu.kanade.tachiyomi.domain.browse.BrowseSourcePreferences
import eu.kanade.tachiyomi.domain.browse.BrowseSourcesSettings
import eu.kanade.tachiyomi.feature.browse.BrowseClock
import eu.kanade.tachiyomi.feature.browse.BrowseDefaultDispatcher
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.logging.Level
import java.util.logging.Logger

/** The Browse tab: J2K's source list, with its pins, hidden sources, last used source and type chips. */
@Inject
@OptIn(ExperimentalCoroutinesApi::class)
class BrowseViewModel(
    private val preferences: Preferences,
    private val sources: BrowseSources,
    private val icons: BrowseSourceIcons,
    private val clock: BrowseClock,
    @param:BrowseDefaultDispatcher private val defaultDispatcher: CoroutineDispatcher,
) : ViewModel() {
    private val _state = MutableStateFlow(BrowseUiState())
    private val retries = MutableStateFlow(0)
    private val logger: Logger = Logger.getLogger(BrowseViewModel::class.java.name)

    val state: StateFlow<BrowseUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            retries.flatMapLatest { built() }.collect { result ->
                _state.update { state ->
                    state.copy(
                        isLoading = false,
                        hasError = false,
                        groups = result.list.groups,
                        isShowingContentTypeFilter = result.list.isShowingContentTypeFilter,
                        contentType = result.settings.contentType,
                        enabledLanguages = result.settings.enabledLanguages,
                        icons = result.icons,
                    )
                }
            }
        }
    }

    fun onEvent(event: BrowseEvent) {
        _state.update { state -> state.reduce(event) }

        when (event) {
            is BrowseEvent.ContentTypeSelected -> {
                preferences.sourceContentType().set(event.contentType.preferenceValue)
            }

            is BrowseEvent.PinToggled -> {
                val pinned = preferences.pinnedCatalogues()

                pinned.set(BrowseSourcePreferences.togglePinned(pinnedIds = pinned.get(), sourceId = event.sourceId))
            }

            is BrowseEvent.SourceHidden -> {
                val hidden = preferences.hiddenSources()

                hidden.set(BrowseSourcePreferences.hide(hiddenIds = hidden.get(), sourceId = event.sourceId))
            }

            is BrowseEvent.SourceUnhidden -> {
                val hidden = preferences.hiddenSources()

                hidden.set(BrowseSourcePreferences.unhide(hiddenIds = hidden.get(), sourceId = event.sourceId))
            }

            is BrowseEvent.SourceOpened -> {
                recordLastUsed(event.source)
            }

            BrowseEvent.Retried -> {
                retries.update { count -> count + 1 }
            }

            is BrowseEvent.QueryChanged,
            BrowseEvent.GroupingToggled,
            -> {}
        }
    }

    private fun built(): Flow<Built> {
        val input = _state.map { state -> ScreenInput(query = state.query, grouping = state.grouping) }

        return combine(
            flow = sources.sources,
            flow2 = preferences.browseSettings(),
            flow3 = input.distinctUntilChanged(),
            flow4 = icons.icons,
        ) { list, settings, screen, iconUrls ->
            Inputs(
                sources = list,
                settings = settings.copy(query = screen.query, grouping = screen.grouping),
                icons = iconUrls,
            )
        }.mapLatest { inputs ->
            val list =
                withContext(defaultDispatcher) {
                    BrowseSourceListBuilder.build(sources = inputs.sources, settings = inputs.settings)
                }

            Built(list = list, settings = inputs.settings, icons = inputs.icons)
        }.catch { error ->
            logger.log(Level.WARNING, "Browse sources failed to load", error)
            _state.update { state -> state.copy(isLoading = false, hasError = true) }
        }
    }

    private fun recordLastUsed(source: BrowseSource) {
        val isIncognito =
            preferences.incognitoMode().get() ||
                sources.packageOf(source.id)?.let { pkgName -> pkgName in preferences.incognitoExtensions().get() } ==
                true
        val update =
            BrowseSourcePreferences.recordLastUsed(
                lastUsedSources = preferences.lastUsedSources().get(),
                sourceId = source.id,
                nowMillis = clock.now(),
                isLocal = source.isLocal,
                isIncognito = isIncognito,
            )

        if (update != null) {
            preferences.lastUsedCatalogueSource().set(update.lastSourceId)
            preferences.lastUsedSources().set(update.lastUsedSources)
        }
    }

    private data class ScreenInput(
        val query: String,
        val grouping: BrowseGrouping,
    )

    private data class Inputs(
        val sources: List<BrowseSource>,
        val settings: BrowseSourcesSettings,
        val icons: Map<Long, String>,
    )

    private data class Built(
        val list: BrowseSourceList,
        val settings: BrowseSourcesSettings,
        val icons: Map<Long, String>,
    )
}
