package eu.kanade.tachiyomi.feature.library.state

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.zacsweers.metro.Inject
import eu.kanade.tachiyomi.core.data.LibraryRepository
import eu.kanade.tachiyomi.domain.library.LibraryQuery
import eu.kanade.tachiyomi.domain.library.arrange
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@Inject
class LibraryViewModel(
    private val library: LibraryRepository,
    private val importer: LibraryBackupImporter,
) : ViewModel() {
    private val mutableState = MutableStateFlow(LibraryUiState())

    val state: StateFlow<LibraryUiState> = mutableState.asStateFlow()

    init {
        load()
    }

    fun onEvent(event: LibraryEvent) {
        mutableState.update { it.reduce(event) }

        if (event is LibraryEvent.ImportPicked) import(event.uri)

        // Favorites and entries can change while this screen stays in the back stack.
        if (event is LibraryEvent.Resumed) load()
    }

    private fun import(uri: String) {
        viewModelScope.launch {
            val status =
                importer.import(uri).fold(
                    onSuccess = { report ->
                        LibraryImportStatus.Done(
                            works = report.restoredWorks,
                            chapters = report.restoredChapters,
                            skipped = report.ignored.size,
                        )
                    },
                    onFailure = { LibraryImportStatus.Failed(it.message ?: it.javaClass.simpleName) },
                )

            onEvent(LibraryEvent.ImportFinished(status))
            load()
        }
    }

    private fun load() {
        viewModelScope.launch {
            val rows =
                LibraryQuery()
                    .arrange(library.getLibraryEntries())
                    .flatMap { it.entries }
                    .map { entry ->
                        LibraryRow(
                            key = entry.key,
                            title = entry.title,
                            kind = entry.kind,
                            readCount = entry.readCount,
                            totalCount = entry.totalChapters,
                        )
                    }

            onEvent(LibraryEvent.EntriesLoaded(rows))
        }
    }
}
