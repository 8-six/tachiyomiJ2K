package eu.kanade.tachiyomi.feature.manga.state

import eu.kanade.tachiyomi.core.data.CoverChange
import eu.kanade.tachiyomi.core.data.WorkCustomInfo
import eu.kanade.tachiyomi.core.data.WorkEditResult
import eu.kanade.tachiyomi.core.domain.WorkKey
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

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
    private val measured = mutableSetOf<String>()
    private val covers = EntryEditorCovers(stores = stores, scope = scope, updateEdit = ::updateEdit)

    private val coverSwitch =
        EntryCoverSwitch(key = key, stores = stores, state = state, scope = scope, onSaved = { onSaved(true) })

    fun onEvent(event: EntryEditEvent) {
        when (event) {
            EntryEditEvent.Opened -> scope.launch { open() }

            EntryEditEvent.Dismissed -> dismiss()

            is EntryEditEvent.CoverPicked -> scope.launch { covers.pick(event.uri) }

            is EntryEditEvent.OpenedWithCover -> openWithCover(event.uri)

            is EntryEditEvent.CoverFramed -> covers.useFramed(event.bytes)

            EntryEditEvent.CoverUsedWhole -> covers.useWhole()

            EntryEditEvent.CoverFrameCancelled -> updateEdit { it.copy(framing = null) }

            EntryEditEvent.CoverReset -> covers.reset()

            is EntryEditEvent.CoverChosen -> covers.choose(event.url)

            is EntryEditEvent.CoverSizeNeeded -> measure(event.url)

            EntryEditEvent.LookupRetried -> lookUp()

            is EntryCoverEvent -> switchCover(event)

            // Leaving the page right after Save must not lose the edit.
            is EntryEditEvent.Saved -> scope.launch { withContext(NonCancellable) { save(event.fields) } }
        }
    }

    // A pick wins over the cover an earlier save still waits for.
    private fun switchCover(event: EntryCoverEvent) {
        if (event != EntryCoverEvent.Opened) covers.handOver(isCoverChanged = true)

        coverSwitch.onEvent(event)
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
                            kind = current.kind,
                            sourceName = current.header.sourceName,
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
            covers.pick(uri)
        }
    }

    private fun dismiss() {
        lookupJob?.cancel()
        covers.cancel()
        state.update { it.copy(edit = null) }
    }

    private fun lookUp() {
        lookupJob?.cancel()
        updateEdit { it.copy(lookup = null) }
        measured.clear()
        lookupJob =
            scope.launch {
                val lookup = stores.metadata.lookup(key)

                updateEdit { it.copy(lookup = lookup) }
            }
    }

    // Each cover is measured once; a size of zero says it couldn't be read.
    private fun measure(url: String) {
        if (!measured.add(url)) return

        scope.launch {
            val size = stores.metadata.coverSize(url) ?: Pair(first = 0, second = 0)

            updateEdit { edit -> edit.copy(lookup = edit.lookup?.withSize(url = url, size = size)) }
        }
    }

    private suspend fun save(fields: WorkEditFields) {
        val info =
            WorkCustomInfo(
                title = fields.title,
                author = fields.author,
                artist = fields.artist,
                description = fields.description,
                genres = fields.genres,
                status = fields.status,
            )

        val pending = stores.writes.withLock { saveEdit(info) }

        if (pending != null) saveLoadedCover(load = pending, info = info)
    }

    // Returns the cover still loading when the save went through.
    private suspend fun saveEdit(info: WorkCustomInfo): Deferred<CoverChange>? {
        val edit = state.value.edit ?: return null

        return when (stores.editing.custom.edit(key = key, info = info, cover = edit.cover)) {
            WorkEditResult.SAVED -> {
                val isCoverChanged = edit.cover != CoverChange.Keep
                val pending = covers.handOver(isCoverChanged)

                lookupJob?.cancel()
                state.update { it.copy(edit = null) }

                // As J2K, another series type drops the reading mode picked for the old one.
                if (edit.current.changesType(genres = info.genres.orEmpty(), sourceName = edit.sourceName)) {
                    stores.editing.chapterSettings.setViewerFlags(key = key, flags = 0)
                }

                onSaved(isCoverChanged)
                pending
            }

            WorkEditResult.COVER_TOO_LARGE -> {
                updateEdit { it.copy(coverProblem = CoverProblem.TOO_LARGE) }
                null
            }

            WorkEditResult.MISSING -> {
                state.update { it.reduce(EntryEvent.Missing) }
                null
            }
        }
    }

    // The fields are already saved and the sheet closed; the chosen cover follows when its service answers, unless a
    // later save brought another one. It is written over the fields as they are by then.
    private suspend fun saveLoadedCover(
        load: Deferred<CoverChange>,
        info: WorkCustomInfo,
    ) {
        val change = load.await()

        stores.writes.withLock {
            if (covers.isAwaited(load)) {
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
        }
    }

    private fun updateEdit(transform: (WorkEditState) -> WorkEditState) {
        state.update { current -> current.edit?.let { current.copy(edit = transform(it)) } ?: current }
    }
}

private fun EntryLookup.withSize(
    url: String,
    size: Pair<Int, Int>,
): EntryLookup =
    copy(
        covers =
            covers.map { cover ->
                if (cover.url == url) cover.copy(width = size.first, height = size.second) else cover
            },
    )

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
