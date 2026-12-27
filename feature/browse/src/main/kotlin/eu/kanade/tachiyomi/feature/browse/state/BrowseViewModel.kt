package eu.kanade.tachiyomi.feature.browse.state

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.zacsweers.metro.Inject
import eu.kanade.tachiyomi.core.ui.state.WebViewReturnRetry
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
import kotlinx.coroutines.joinAll
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.logging.Level
import java.util.logging.Logger

/**
 * The Browse tab: the pinned sources with their covers, then J2K's source list, with its hidden sources, last used
 * source and types.
 */
@Inject
@OptIn(ExperimentalCoroutinesApi::class)
class BrowseViewModel(
    private val services: SourceServices,
    private val shelves: SourceShelves,
    private val icons: BrowseSourceIcons,
    private val clock: BrowseClock,
    @param:BrowseDefaultDispatcher private val defaultDispatcher: CoroutineDispatcher,
) : ViewModel() {
    private val preferences = services.preferences
    private val _state = MutableStateFlow(BrowseUiState())
    private val categories =
        SourceCategoryEditor(
            preferences = preferences,
            active = preferences.browseSourceCategory(),
            sources = services.sources,
        )
    private val works = WorkEditor(library = services.library, scope = viewModelScope)
    private val webViewRetry = WebViewReturnRetry()
    private var webViewSourceId: Long? = null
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
                        pinned = result.list.pinned,
                        others = result.list.others,
                        isShowingContentTypeFilter = result.list.isShowingContentTypeFilter,
                        contentType = result.settings.contentType,
                        icons = result.icons,
                    )
                }
            }
        }

        viewModelScope.launch {
            categories.state
                .catch { error -> logger.log(Level.WARNING, "Source categories failed to load", error) }
                .collect { category -> _state.update { state -> state.copy(category = category) } }
        }

        viewModelScope.launch {
            combine(flow = shelves.shelves, flow2 = services.libraryMarks()) { known, marks ->
                known.mapValues { (_, shelf) -> marks.shelf(shelf) }
            }.catch { error -> logger.log(Level.WARNING, "The library failed to load", error) }
                .collect { shown -> _state.update { state -> state.copy(shelves = shown) } }
        }

        viewModelScope.launch {
            works.state.collect { current -> _state.update { state -> state.copy(works = current) } }
        }
    }

    override fun onCleared() {
        works.settle()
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
                preferences.recordSourceUse(source = event.source, sources = services.sources, nowMillis = clock.now())
            }

            is BrowseEvent.Category -> {
                categories.onEvent(event.event)
            }

            is BrowseEvent.Works -> {
                works.onEvent(event.event)
            }

            is BrowseEvent.Shelf -> {
                onShelfEvent(event)
            }

            BrowseEvent.Retried -> {
                retries.update { count -> count + 1 }
            }

            is BrowseEvent.QueryChanged,
            BrowseEvent.GroupingToggled,
            -> {}
        }
    }

    private fun onShelfEvent(event: BrowseEvent.Shelf) {
        when (event) {
            is BrowseEvent.ShelfShown -> {
                viewModelScope.launch { shelves.load(event.sourceId) }
            }

            is BrowseEvent.ShelfRetried -> {
                viewModelScope.launch { shelves.load(event.sourceId, isForced = true) }
            }

            is BrowseEvent.ShelfWebViewOpened -> {
                webViewSourceId = event.sourceId
                webViewRetry.onOpened()
            }

            BrowseEvent.ShelvesRefreshed -> {
                refreshShelves()
            }

            BrowseEvent.Resumed -> {
                val visited = webViewSourceId.takeIf { webViewRetry.onReturned() }

                askedShelves().forEach { sourceId ->
                    viewModelScope.launch { shelves.load(sourceId, isForced = sourceId == visited) }
                }
            }
        }
    }

    private fun refreshShelves() {
        if (_state.value.isRefreshing) return

        _state.update { state -> state.copy(isRefreshing = true) }
        viewModelScope.launch {
            askedShelves().map { sourceId -> launch { shelves.load(sourceId, isForced = true) } }.joinAll()
            _state.update { state -> state.copy(isRefreshing = false) }
        }
    }

    // The pinned sources further down the page load as they are reached.
    private fun askedShelves(): List<Long> =
        _state.value.pinned
            .map { row -> row.source.id }
            .filter { sourceId -> sourceId in shelves.shelves.value }

    private fun built(): Flow<Built> {
        val input = _state.map { state -> state.query to state.isGroupedByRepository }

        return combine(
            flow = services.sources.sources,
            flow2 =
                combine(flow = preferences.browseSettings(), flow2 = categories.activeIds) { settings, ids ->
                    settings.copy(categoryIds = ids)
                },
            flow3 = input.distinctUntilChanged(),
            flow4 = icons.icons,
        ) { list, settings, (query, isGroupedByRepository), iconUrls ->
            Inputs(
                sources = list,
                settings = settings.copy(query = query, isGroupedByRepository = isGroupedByRepository),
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
