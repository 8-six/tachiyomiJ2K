package eu.kanade.tachiyomi.feature.browse.state

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.zacsweers.metro.Inject
import eu.kanade.tachiyomi.core.preferences.Preferences
import eu.kanade.tachiyomi.domain.browse.local.LocalFolders
import eu.kanade.tachiyomi.domain.browse.local.SafTreeLabel
import eu.kanade.tachiyomi.feature.browse.BrowseDefaultDispatcher
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** The storage access folders the local source reads besides its own `files/local` folder. */
@Inject
class LocalFoldersViewModel(
    private val preferences: Preferences,
    private val access: LocalFolderAccess,
    @param:BrowseDefaultDispatcher private val defaultDispatcher: CoroutineDispatcher,
) : ViewModel() {
    private val _state = MutableStateFlow(LocalFoldersUiState())
    private val resumes = MutableStateFlow(0)

    val state: StateFlow<LocalFoldersUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            combine(flow = preferences.localSourceFolders().changes(), flow2 = resumes) { stored, _ -> rows(stored) }
                .flowOn(defaultDispatcher)
                .collect { rows -> _state.update { state -> state.copy(isLoading = false, folders = rows) } }
        }
    }

    fun onEvent(event: LocalFoldersEvent) {
        _state.update { state -> state.reduce(event) }

        when (event) {
            is LocalFoldersEvent.FolderPicked -> {
                add(event.uri)
            }

            is LocalFoldersEvent.FolderRemoved -> {
                remove(event.uri)
            }

            LocalFoldersEvent.Resumed -> {
                resumes.update { count -> count + 1 }
            }

            LocalFoldersEvent.NoticeShown -> {}
        }
    }

    private fun add(uri: String) {
        if (!access.keep(uri)) {
            _state.update { state -> state.copy(notice = LocalFoldersNotice.ADD_FAILED) }

            return
        }

        val stored = preferences.localSourceFolders()

        stored.set(LocalFolders.encode(LocalFolders.add(stored = LocalFolders.decode(stored.get()), uri = uri)))

        // A folder picked again after its grant was lost keeps its place, so the list must reread the grants.
        resumes.update { count -> count + 1 }
    }

    private fun remove(uri: String) {
        val stored = preferences.localSourceFolders()

        stored.set(LocalFolders.encode(LocalFolders.remove(stored = LocalFolders.decode(stored.get()), uri = uri)))
        access.release(uri)
    }

    private fun rows(stored: String): List<LocalFolderRow> =
        LocalFolders.reconcile(stored = LocalFolders.decode(stored), granted = access.grantedTrees()).map { folder ->
            LocalFolderRow(
                uri = folder.uri,
                label = access.documentId(folder.uri)?.let(SafTreeLabel::parse),
                status = folder.status,
            )
        }
}
