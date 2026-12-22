package eu.kanade.tachiyomi.feature.manga.state

import eu.kanade.tachiyomi.core.data.CoverChange
import eu.kanade.tachiyomi.core.data.WorkCustomInfo
import eu.kanade.tachiyomi.core.data.WorkEditResult
import eu.kanade.tachiyomi.core.domain.WorkKey
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * The edit sheet's work over [state]. The services only offer: they answer while the user types, and neither a slow
 * nor a failed one holds the editor or a save back. [onSaved] hears whether the cover changed.
 */
internal class EntryEditor(
    private val key: WorkKey,
    private val stores: EntryEditStores,
    private val state: MutableStateFlow<EntryUiState>,
    private val scope: CoroutineScope,
    private val onSaved: (isCoverChanged: Boolean) -> Unit,
) {
    private var lookupJob: Job? = null

    // The cover being loaded from a service, and the job that shows it in the sheet once it arrives.
    private var coverLoad: Deferred<CoverChange>? = null
    private var coverJob: Job? = null

    fun onEvent(event: EntryEditEvent) {
        when (event) {
            EntryEditEvent.Opened -> scope.launch { open() }
            EntryEditEvent.Dismissed -> dismiss()
            is EntryEditEvent.CoverPicked -> scope.launch { pickCover(event.uri) }
            is EntryEditEvent.OpenedWithCover -> openWithCover(event.uri)
            EntryEditEvent.CoverReset -> resetCover()
            is EntryEditEvent.CoverChosen -> chooseCover(event.url)
            EntryEditEvent.LookupRetried -> lookUp()
            is EntryEditEvent.Saved -> scope.launch { save(event.fields) }
        }
    }

    private suspend fun open() {
        val work = stores.library.getWork(key)?.work
        val metadata = stores.library.getWorkMetadata(key)

        if (work == null || metadata == null) {
            state.update { it.reduce(EntryEvent.Missing) }
        } else {
            val custom = stores.editing.custom.info(key)
            val source =
                WorkEditFields(
                    title = work.title,
                    author = metadata.author.orEmpty(),
                    artist = metadata.artist.orEmpty(),
                    description = metadata.description.orEmpty(),
                    status = metadata.status,
                    genres = metadata.genres,
                )

            state.update { current ->
                current.copy(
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

            lookUp()
        }
    }

    private fun openWithCover(uri: String) {
        scope.launch {
            open()
            pickCover(uri)
        }
    }

    private fun dismiss() {
        lookupJob?.cancel()
        cancelCoverLoad()
        state.update { it.copy(edit = null) }
    }

    private fun lookUp() {
        lookupJob?.cancel()
        updateEdit { it.copy(lookup = null) }
        lookupJob =
            scope.launch {
                val lookup = stores.metadata.lookup(key)

                updateEdit { it.copy(lookup = lookup) }
            }
    }

    // The last choice wins: another cover, a picked file or a reset drops the one still loading.
    private fun chooseCover(url: String) {
        cancelCoverLoad()
        updateEdit { it.copy(isCoverLoading = true, loadingCoverUrl = url, coverProblem = null) }

        val load = scope.async { stores.metadata.cover(url) }

        coverLoad = load
        coverJob =
            scope.launch {
                val change = load.await()

                updateEdit { edit ->
                    val loaded = edit.copy(isCoverLoading = false, loadingCoverUrl = null)

                    if (change is CoverChange.Replace) {
                        loaded.copy(cover = change, pickedCoverUrl = url)
                    } else {
                        loaded.copy(coverProblem = CoverProblem.NOT_LOADED)
                    }
                }
            }
    }

    private fun resetCover() {
        cancelCoverLoad()
        updateEdit { it.copy(cover = CoverChange.Remove, coverProblem = null, pickedCoverUrl = null) }
    }

    private suspend fun pickCover(uri: String) {
        cancelCoverLoad()

        val file = stores.coverReader.read(uri)

        updateEdit { edit ->
            when (file) {
                is CoverFile.Read -> {
                    edit.copy(cover = CoverChange.Replace(file.bytes), coverProblem = null, pickedCoverUrl = null)
                }

                CoverFile.TooLarge -> {
                    edit.copy(coverProblem = CoverProblem.TOO_LARGE)
                }

                CoverFile.Unreadable -> {
                    edit.copy(coverProblem = CoverProblem.UNREADABLE)
                }
            }
        }
    }

    private fun cancelCoverLoad() {
        coverJob?.cancel()
        coverLoad?.cancel()
        coverLoad = null
        updateEdit { it.copy(isCoverLoading = false, loadingCoverUrl = null) }
    }

    private suspend fun save(fields: WorkEditFields) {
        val edit = state.value.edit ?: return
        val pending = coverLoad?.takeIf { edit.isCoverLoading }
        val info =
            WorkCustomInfo(
                title = fields.title,
                author = fields.author,
                artist = fields.artist,
                description = fields.description,
                genres = fields.genres,
                status = fields.status,
            )

        when (stores.editing.custom.edit(key = key, info = info, cover = edit.cover)) {
            WorkEditResult.SAVED -> {
                lookupJob?.cancel()
                state.update { it.copy(edit = null) }
                onSaved(edit.cover != CoverChange.Keep)

                if (pending != null) saveLoadedCover(load = pending, info = info)
            }

            WorkEditResult.COVER_TOO_LARGE -> {
                updateEdit { it.copy(coverProblem = CoverProblem.TOO_LARGE) }
            }

            WorkEditResult.MISSING -> {
                state.update { it.reduce(EntryEvent.Missing) }
            }
        }
    }

    // The fields are already saved and the sheet closed; the chosen cover follows when its service answers. The load
    // leaves [coverLoad], so editing again meanwhile does not cancel it.
    private suspend fun saveLoadedCover(
        load: Deferred<CoverChange>,
        info: WorkCustomInfo,
    ) {
        coverJob?.cancel()
        coverLoad = null

        val change = load.await()
        val latest = stores.editing.custom.info(key = key, withCover = false) ?: info
        val isSaved =
            change is CoverChange.Replace &&
                stores.editing.custom.edit(key = key, info = latest, cover = change) == WorkEditResult.SAVED

        if (isSaved) {
            onSaved(true)
        } else {
            state.update { it.copy(message = EntryMessage.CoverNotSaved) }
        }
    }

    private fun updateEdit(transform: (WorkEditState) -> WorkEditState) {
        state.update { current -> current.edit?.let { current.copy(edit = transform(it)) } ?: current }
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
