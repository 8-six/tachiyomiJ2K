package eu.kanade.tachiyomi.feature.manga.state

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import eu.kanade.tachiyomi.core.data.CoverChange
import eu.kanade.tachiyomi.core.data.LibraryRepository
import eu.kanade.tachiyomi.core.data.WorkCustomEditing
import eu.kanade.tachiyomi.core.data.WorkCustomInfo
import eu.kanade.tachiyomi.core.data.WorkEditResult
import eu.kanade.tachiyomi.core.domain.WorkKey
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class EntryViewModel(
    private val key: WorkKey,
    private val library: LibraryRepository,
    private val editing: WorkCustomEditing,
    private val coverReader: CoverFileReader,
) : ViewModel() {
    private val _state = MutableStateFlow(EntryUiState())

    val state: StateFlow<EntryUiState> = _state.asStateFlow()

    init {
        load()
    }

    fun onEvent(event: EntryEvent) {
        _state.update { it.reduce(event) }

        // The reader saves progress while this screen stays in the back stack.
        if (event == EntryEvent.Resumed) load()
    }

    fun onEditEvent(event: EntryEditEvent) {
        when (event) {
            EntryEditEvent.Opened -> viewModelScope.launch { openEditor() }
            EntryEditEvent.Dismissed -> _state.update { it.copy(edit = null) }
            is EntryEditEvent.CoverPicked -> viewModelScope.launch { pickCover(event.uri) }
            EntryEditEvent.CoverReset -> updateEdit { it.copy(cover = CoverChange.Remove, coverProblem = null) }
            is EntryEditEvent.Saved -> viewModelScope.launch { save(event.fields) }
        }
    }

    private fun load() {
        viewModelScope.launch {
            val entry = library.getWork(key)
            val title = entry?.let { editing.info(key = key, withCover = false)?.title }

            onEvent(entry?.let { EntryEvent.Loaded(entry = it, title = title) } ?: EntryEvent.Missing)
        }
    }

    private suspend fun openEditor() {
        val work = library.getWork(key)?.work
        val metadata = library.getWorkMetadata(key)

        if (work == null || metadata == null) {
            onEvent(EntryEvent.Missing)
        } else {
            val custom = editing.info(key)
            val source =
                WorkEditFields(
                    title = work.title,
                    author = metadata.author.orEmpty(),
                    artist = metadata.artist.orEmpty(),
                    description = metadata.description.orEmpty(),
                    status = metadata.status,
                    genres = metadata.genres,
                )

            _state.update { state ->
                state.copy(
                    edit =
                        WorkEditState(
                            key = key,
                            current = source.overriddenBy(custom),
                            source = source,
                            thumbnailUrl = metadata.thumbnailUrl,
                            hasCustomCover = custom?.hasCover == true,
                            coverRevision = custom?.cover?.run { bytes.size.toLong() } ?: 0L,
                        ),
                )
            }
        }
    }

    private suspend fun pickCover(uri: String) {
        val file = coverReader.read(uri)

        updateEdit { edit ->
            when (file) {
                is CoverFile.Read -> edit.copy(cover = CoverChange.Replace(file.bytes), coverProblem = null)
                CoverFile.TooLarge -> edit.copy(coverProblem = CoverProblem.TOO_LARGE)
                CoverFile.Unreadable -> edit.copy(coverProblem = CoverProblem.UNREADABLE)
            }
        }
    }

    private suspend fun save(fields: WorkEditFields) {
        val cover = _state.value.edit?.cover ?: CoverChange.Keep
        val info =
            WorkCustomInfo(
                title = fields.title,
                author = fields.author,
                artist = fields.artist,
                description = fields.description,
                genres = fields.genres,
                status = fields.status,
            )

        when (editing.edit(key = key, info = info, cover = cover)) {
            WorkEditResult.SAVED -> {
                _state.update { it.copy(edit = null) }
                load()
            }

            WorkEditResult.COVER_TOO_LARGE -> {
                updateEdit { it.copy(coverProblem = CoverProblem.TOO_LARGE) }
            }

            WorkEditResult.MISSING -> {
                onEvent(EntryEvent.Missing)
            }
        }
    }

    private fun updateEdit(transform: (WorkEditState) -> WorkEditState) {
        _state.update { state -> state.edit?.let { state.copy(edit = transform(it)) } ?: state }
    }
}

// A field the user left at the source value shows the source value, as J2K's dialog fills it.
private fun WorkEditFields.overriddenBy(custom: WorkCustomInfo?): WorkEditFields =
    if (custom == null) {
        this
    } else {
        WorkEditFields(
            title = custom.title ?: title,
            author = custom.author ?: author,
            artist = custom.artist ?: artist,
            description = custom.description ?: description,
            status = custom.status ?: status,
            genres = custom.genres ?: genres,
        )
    }
