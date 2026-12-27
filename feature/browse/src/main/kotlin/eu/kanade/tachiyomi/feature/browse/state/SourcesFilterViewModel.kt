package eu.kanade.tachiyomi.feature.browse.state

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.zacsweers.metro.Inject
import eu.kanade.tachiyomi.core.preferences.Preferences
import eu.kanade.tachiyomi.domain.browse.BrowseSource
import eu.kanade.tachiyomi.domain.browse.BrowseSourcePreferences
import eu.kanade.tachiyomi.domain.browse.SourcesFilterBuilder
import eu.kanade.tachiyomi.domain.browse.SourcesFilterGroup
import eu.kanade.tachiyomi.domain.browse.SourcesFilterSettings
import eu.kanade.tachiyomi.domain.browse.SourcesSort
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
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.logging.Level
import java.util.logging.Logger

/** J2K's sources filter screen: a switch per language and a checkbox per source, stored in the J2K keys. */
@Inject
@OptIn(ExperimentalCoroutinesApi::class)
class SourcesFilterViewModel(
    private val preferences: Preferences,
    private val sources: BrowseSources,
    @param:BrowseDefaultDispatcher private val defaultDispatcher: CoroutineDispatcher,
) : ViewModel() {
    private val _state = MutableStateFlow(SourcesFilterUiState())
    private val logger: Logger = Logger.getLogger(SourcesFilterViewModel::class.java.name)

    // The toggles act on every listed source, so they need the list the screen was built from.
    private var latestSources: List<BrowseSource> = emptyList()

    val state: StateFlow<SourcesFilterUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            val query = _state.map { state -> state.query }.distinctUntilChanged()

            combine(
                flow = sources.sources,
                flow2 = preferences.sourcesFilterSettings(),
                flow3 = query,
            ) { list, settings, search ->
                latestSources = list

                list to settings.copy(query = search)
            }.mapLatest { (list, settings) ->
                val groups =
                    withContext(defaultDispatcher) { SourcesFilterBuilder.build(sources = list, settings = settings) }

                Built(groups = groups, sort = settings.sort)
            }.catch { error ->
                logger.log(Level.WARNING, "Sources filter failed to load", error)
                _state.update { state -> state.copy(isLoading = false) }
            }.collect { built ->
                _state.update { state -> state.copy(isLoading = false, groups = built.groups, sort = built.sort) }
            }
        }
    }

    fun onEvent(event: SourcesFilterEvent) {
        _state.update { state -> state.reduce(event) }

        when (event) {
            is SourcesFilterEvent.LanguageToggled -> {
                toggleLanguage(language = event.language, isEnabled = event.isEnabled)
            }

            is SourcesFilterEvent.LanguageSourcesToggled -> {
                preferences.hiddenSources().set(
                    SourcesFilterBuilder.toggleLanguageSources(
                        sources = latestSources,
                        settings = currentSettings(),
                        language = event.language,
                        isChecked = event.isChecked,
                    ),
                )

                if (event.isChecked) toggleLanguage(language = event.language, isEnabled = true)
            }

            is SourcesFilterEvent.SourceToggled -> {
                toggleSource(sourceId = event.sourceId, isChecked = event.isChecked)
            }

            is SourcesFilterEvent.SortSelected -> {
                preferences.sourceSorting().set(event.sort.preferenceValue)
            }

            is SourcesFilterEvent.AllToggled -> {
                toggleAll(event.isEnabled)
            }

            is SourcesFilterEvent.QueryChanged,
            is SourcesFilterEvent.LanguageFolded,
            SourcesFilterEvent.SearchOpened,
            SourcesFilterEvent.SearchClosed,
            SourcesFilterEvent.NoticeShown,
            -> {}
        }
    }

    private fun toggleLanguage(
        language: String,
        isEnabled: Boolean,
    ) {
        val languages = preferences.enabledLanguages()

        languages.set(
            SourcesFilterBuilder.toggleLanguage(
                enabledLanguages = languages.get(),
                language = language,
                isEnabled = isEnabled,
            ),
        )
    }

    private fun toggleSource(
        sourceId: Long,
        isChecked: Boolean,
    ) {
        val hidden = preferences.hiddenSources()
        val settings = currentSettings()
        val language = latestSources.firstOrNull { source -> source.id == sourceId }?.language

        when {
            !isChecked -> {
                hidden.set(BrowseSourcePreferences.hide(hiddenIds = settings.hiddenIds, sourceId = sourceId))
            }

            language == null || language in settings.enabledLanguages -> {
                hidden.set(BrowseSourcePreferences.unhide(hiddenIds = settings.hiddenIds, sourceId = sourceId))
            }

            else -> {
                hidden.set(
                    SourcesFilterBuilder.showOnly(
                        sources = latestSources,
                        settings = settings,
                        language = language,
                        sourceId = sourceId,
                    ),
                )
                toggleLanguage(language = language, isEnabled = true)
            }
        }
    }

    private fun toggleAll(isEnabled: Boolean) {
        val result =
            SourcesFilterBuilder.toggleAll(sources = latestSources, settings = currentSettings(), isEnabled = isEnabled)

        preferences.hiddenSources().set(result.hiddenIds)
        _state.update { state -> state.copy(notice = SourcesToggleNotice(isEnabled = isEnabled, count = result.count)) }
    }

    private fun currentSettings(): SourcesFilterSettings =
        SourcesFilterSettings(
            enabledLanguages = preferences.enabledLanguages().get(),
            hiddenIds = preferences.hiddenSources().get(),
            sort = SourcesSort.fromPreference(preferences.sourceSorting().get()),
            isShowingNsfw = preferences.showNsfwSources().get(),
            query = _state.value.query,
        )

    private data class Built(
        val groups: List<SourcesFilterGroup>,
        val sort: SourcesSort,
    )
}

private fun Preferences.sourcesFilterSettings(): Flow<SourcesFilterSettings> =
    combine(
        flow = enabledLanguages().changes(),
        flow2 = hiddenSources().changes(),
        flow3 = sourceSorting().changes(),
        flow4 = showNsfwSources().changes(),
    ) { languages, hidden, sort, isShowingNsfw ->
        SourcesFilterSettings(
            enabledLanguages = languages,
            hiddenIds = hidden,
            sort = SourcesSort.fromPreference(sort),
            isShowingNsfw = isShowingNsfw,
        )
    }
