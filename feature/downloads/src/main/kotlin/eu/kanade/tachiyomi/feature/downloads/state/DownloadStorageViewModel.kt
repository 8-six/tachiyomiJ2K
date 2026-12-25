package eu.kanade.tachiyomi.feature.downloads.state

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.zacsweers.metro.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.logging.Level
import java.util.logging.Logger

/** J2K's download storage dialog as a screen: the folder, its usage per work folder and deleting the selected ones. */
@Inject
@Suppress("TooGenericExceptionCaught") // Storage errors become a notice instead of a crash.
class DownloadStorageViewModel(
    private val storage: DownloadsStorage,
) : ViewModel() {
    private val _state = MutableStateFlow(DownloadStorageUiState())
    private val logger = Logger.getLogger(DownloadStorageViewModel::class.java.name)
    private var scanJob: Job? = null

    val state: StateFlow<DownloadStorageUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            storage.folder
                .catch { error -> logger.log(Level.WARNING, "Cannot read the downloads folder", error) }
                .collect { folder -> _state.update { state -> state.copy(folder = folder) } }
        }

        scan()
    }

    fun onEvent(event: DownloadStorageEvent) {
        val before = _state.value

        _state.update { state -> state.reduce(event) }

        when (event) {
            DownloadStorageEvent.DeleteConfirmed -> {
                if (before.selected.isNotEmpty()) delete(before.selected)
            }

            is DownloadStorageEvent.FolderPicked -> {
                event.treeUri?.let(::selectFolder)
            }

            DownloadStorageEvent.Refreshed -> {
                scan()
            }

            is DownloadStorageEvent.FolderToggled,
            DownloadStorageEvent.DeleteClicked,
            DownloadStorageEvent.DeleteDismissed,
            DownloadStorageEvent.NoticeShown,
            -> {}
        }
    }

    private fun scan() {
        scanJob?.cancel()
        scanJob =
            viewModelScope.launch {
                try {
                    val isReachable = storage.isReachable()
                    val usage = if (isReachable) storage.usage() else emptyList()

                    _state.update { state -> state.withUsage(usage).copy(isFolderMissing = !isReachable) }
                } catch (cancellation: CancellationException) {
                    throw cancellation
                } catch (error: Exception) {
                    logger.log(Level.WARNING, "Cannot size the downloads folder", error)
                    _state.update { state -> state.copy(isLoading = false, notice = DownloadStorageNotice.LOAD_FAILED) }
                }
            }
    }

    private fun delete(ids: Set<String>) {
        viewModelScope.launch {
            val notice =
                try {
                    storage.delete(ids)
                    DownloadStorageNotice.DELETED
                } catch (cancellation: CancellationException) {
                    throw cancellation
                } catch (error: Exception) {
                    logger.log(Level.WARNING, "Cannot delete download folders", error)
                    DownloadStorageNotice.DELETE_FAILED
                }

            _state.update { state -> state.copy(isDeleting = false, selected = emptySet(), notice = notice) }
            scan()
        }
    }

    private fun selectFolder(treeUri: String) {
        viewModelScope.launch {
            val isSelected =
                try {
                    storage.selectFolder(treeUri)
                } catch (cancellation: CancellationException) {
                    throw cancellation
                } catch (error: Exception) {
                    logger.log(Level.WARNING, "Cannot use the picked downloads folder", error)
                    false
                }

            if (!isSelected) _state.update { state -> state.copy(notice = DownloadStorageNotice.FOLDER_REFUSED) }
        }
    }
}
