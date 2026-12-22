package eu.kanade.tachiyomi.feature.manga.state

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import eu.kanade.tachiyomi.core.data.CoverChange
import eu.kanade.tachiyomi.core.data.LibraryEditingRepository
import eu.kanade.tachiyomi.core.data.LibraryRepository
import eu.kanade.tachiyomi.core.data.WorkCustomInfo
import eu.kanade.tachiyomi.core.data.WorkEditResult
import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.core.domain.Work
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.core.preferences.Preferences
import eu.kanade.tachiyomi.core.ui.state.WebViewReturnRetry
import eu.kanade.tachiyomi.domain.chapter.ChapterFilterFlags
import eu.kanade.tachiyomi.domain.chapter.ChapterListSettings
import eu.kanade.tachiyomi.domain.chapter.ChapterSortOrder
import eu.kanade.tachiyomi.domain.chapter.ScanlatorSettings
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

// One handler per event family; the work itself lives in the Entry*Actions helpers.
@Suppress("TooManyFunctions")
class EntryViewModel(
    private val key: WorkKey,
    private val library: LibraryRepository,
    private val editing: LibraryEditingRepository,
    private val coverReader: CoverFileReader,
    private val services: EntryServices,
) : ViewModel() {
    private val _state = MutableStateFlow(EntryUiState())
    private val chapterActions = EntryChapterActions(key = key, services = services)
    private val massActions = EntryMassActions(key = key, services = services, chapterActions = chapterActions)
    private val listActions =
        EntryListActions(key = key, settings = editing.chapterSettings, preferences = services.preferences)
    private val favorites =
        EntryFavorites(editing = editing, categories = services.categories, preferences = services.preferences)
    private val epubActions = EntryEpubActions(key = key, export = services.epub)
    private var downloadsJob: Job? = null

    // Read once per open: whether Local's files are EPUB books does not change while the page shows.
    private var isLocalEpub: Boolean? = null
    private var watchedPaths: Set<String>? = null

    // Read once per open and after each edit: the cover's bytes stay out of the reload after every chapter action.
    private var coverRevision: CoverRevision? = null
    private val webViewRetry = WebViewReturnRetry()

    val state: StateFlow<EntryUiState> = _state.asStateFlow()

    init {
        load(isOpening = true)
    }

    fun onEvent(event: EntryEvent) {
        val before = _state.value.selection

        _state.update { it.reduce(event) }
        finishRange(event = event, before = before)

        // The reader saves progress while this screen stays in the back stack.
        if (event == EntryEvent.Resumed) {
            load()

            if (webViewRetry.onReturned()) refresh()
        }
    }

    @Suppress("CyclomaticComplexMethod") // One branch per event.
    fun onWorkEvent(event: EntryWorkEvent) {
        when (event) {
            EntryWorkEvent.FavoriteToggled -> {
                withWork { work -> favorites.toggle(work) }
            }

            is EntryWorkEvent.CategoriesPicked -> {
                onEvent(EntryEvent.CategoryPickClosed)
                withWork { work ->
                    favorites.addTo(work = work, names = event.names)
                    null
                }
            }

            EntryWorkEvent.CategoryPickDismissed -> {
                onEvent(EntryEvent.CategoryPickClosed)
            }

            EntryWorkEvent.RemovalUndone -> {
                withWork {
                    favorites.undoRemoval()
                    null
                }
            }

            EntryWorkEvent.Refreshed, EntryWorkEvent.RefreshWebViewOpened -> {
                onRefreshEvent(event)
            }

            is EntryWorkEvent.RereadStarted -> {
                viewModelScope.launch {
                    chapterActions.markAllUnread(_state.value)
                    load()
                    event.then()
                }
            }

            is EntryTrackingEvent -> {
                onTrackingEvent(event)
            }

            EntryWorkEvent.Shared, EntryWorkEvent.OpenedInBrowser -> {
                workLink(isShare = event == EntryWorkEvent.Shared)
            }

            EntryWorkEvent.LinkHandled, EntryWorkEvent.MessageShown -> {
                onEvent(event.handled())
            }

            EntryWorkEvent.CategoriesEditOpened -> {
                withWork { work -> favorites.editPick(work) }
            }

            EntryWorkEvent.DescriptionToggled -> {
                onEvent(EntryHeaderEvent.DescriptionToggled)
            }

            is EntryWorkEvent.ReadAs -> {
                withWork {
                    editing.kinds.readAs(key = key, kind = event.kind)
                    null
                }
            }

            is EntryWorkEvent.CoverAccentRead -> {
                onEvent(EntryHeaderEvent.CoverAccentRead(event.accent))
            }

            is EntryEpubEvent -> {
                onEpubEvent(event)
            }
        }
    }

    private fun onTrackingEvent(event: EntryTrackingEvent) {
        when (event) {
            EntryTrackingEvent.Refreshed -> refreshTracking()
            EntryTrackingEvent.DetailsSyncRequested -> syncDetails()
            EntryTrackingEvent.PreferredServiceRequested -> openServicePick()
            is EntryTrackingEvent.PreferredServicePicked -> pickService(event.id)
            EntryTrackingEvent.PreferredServiceDismissed -> onEvent(EntryEvent.ServicePickChanged(null))
        }
    }

    fun onChapterEvent(event: EntryChapterEvent) {
        viewModelScope.launch {
            chapterActions.run(event = event, state = _state.value)?.let(::onEvent)
            load()
        }
    }

    /** Runs [action] on the picked chapters and ends the selection, as J2K's action mode closes after an action. */
    fun onBulkAction(action: EntryBulkAction) {
        val picked = _state.value

        onEvent(EntrySelectionEvent.Cleared)
        viewModelScope.launch {
            chapterActions.runSelected(action = action, state = picked)
            load()
        }
    }

    /** J2K's toolbar download, remove downloads and mark all entries; the screen asks first where J2K does. */
    fun onMassAction(action: EntryMassAction) {
        viewModelScope.launch {
            massActions.run(action = action, state = _state.value)
            load()
        }
    }

    // The second tap of a custom range has picked the range: its action runs and the selection ends.
    private fun finishRange(
        event: EntryEvent,
        before: EntrySelection,
    ) {
        val action = before.rangeAction

        if (event is EntrySelectionEvent.Toggled && action != null && before.paths.isNotEmpty()) onBulkAction(action)
    }

    fun onListEvent(event: EntryListEvent) {
        val source = _state.value.source ?: return

        viewModelScope.launch {
            listActions.run(event = event, source = source)
            load()
        }
    }

    fun onEditEvent(event: EntryEditEvent) {
        when (event) {
            EntryEditEvent.Opened -> {
                viewModelScope.launch { openEditor() }
            }

            EntryEditEvent.Dismissed -> {
                _state.update { it.copy(edit = null) }
            }

            is EntryEditEvent.CoverPicked -> {
                viewModelScope.launch { pickCover(event.uri) }
            }

            EntryEditEvent.CoverReset -> {
                updateEdit { it.copy(cover = CoverChange.Remove, coverProblem = null, pickedCoverUrl = null) }
            }

            is EntryEditEvent.CoverChosen -> {
                chooseCover(event.url)
            }

            is EntryEditEvent.Saved -> {
                viewModelScope.launch { save(event.fields) }
            }
        }
    }

    private fun load(isOpening: Boolean = false) {
        viewModelScope.launch {
            val entry = library.getWork(key)
            val metadata = library.getWorkMetadata(key)

            if (entry == null || metadata == null) {
                onEvent(EntryEvent.Missing)
            } else {
                val preferences = services.preferences
                val custom = editing.custom.info(key = key, withCover = false)
                val source =
                    EntrySource(
                        entry = entry,
                        title = custom?.title,
                        chapterFlags = metadata.chapterFlags,
                        scanlators =
                            ScanlatorSettings.fromStored(
                                hidden = metadata.filteredScanlators,
                                priority = metadata.scanlatorPriority,
                                mergeMode = metadata.smartMergeMode,
                            ),
                        defaults = preferences.chapterDefaults(),
                        isSmartMergeGlobal = preferences.smartScanlatorMerge().get(),
                        dateFormat = preferences.dateFormatPreference().get(),
                        autoReread = preferences.autoReread().get(),
                        nameFormat = preferences.chapterNameFormat().get(),
                        isMissingShown = preferences.showChapterMissingWarnings().get(),
                        isHiddenShown = preferences.showHiddenChapters().get(),
                        header =
                            buildHeader(
                                key = key,
                                metadata = metadata,
                                inputs = headerInputs(kind = entry.work.kind, custom = custom),
                            ),
                    )

                onEvent(EntryEvent.Loaded(source))
                watchDownloads(entry.chapters.mapTo(mutableSetOf()) { chapter -> chapter.path })

                // J2K fetches a work it has never fetched when its page opens.
                if (isOpening && (!metadata.isInitialized || entry.chapters.isEmpty())) refresh()
            }
        }
    }

    private suspend fun headerInputs(
        kind: MediaKind,
        custom: WorkCustomInfo?,
    ): HeaderInputs {
        val preferences = services.preferences
        val revision =
            coverRevision ?: CoverRevision(
                value =
                    if (custom?.hasCover ==
                        true
                    ) {
                        editing.custom
                            .info(key)
                            ?.cover
                            ?.run { bytes.size.toLong() }
                    } else {
                        null
                    },
            ).also { read -> coverRevision = read }

        return HeaderInputs(
            custom = custom,
            coverRevision = revision.value,
            sourceName = services.refresher.sourceName(key.sourceId),
            hasCategories = services.categories.getLibraryCategories(kind).isNotEmpty(),
            isCoverThemed = preferences.themeMangaDetails().get(),
            isShowingImages = preferences.renderDescriptionImages().get(),
            isLocalEpub = localEpub(),
        )
    }

    private suspend fun localEpub(): Boolean =
        isLocalEpub ?: (key.sourceId == LOCAL_SOURCE_ID && services.localFiles.isEpub(key)).also { read ->
            isLocalEpub = read
        }

    private fun onEpubEvent(event: EntryEpubEvent) {
        when (event) {
            EntryEpubEvent.Opened -> openEpubExport()
            is EntryEpubEvent.TargetPicked -> exportEpub(event.uri)
        }
    }

    private fun openEpubExport() {
        val request = epubActions.request(_state.value)

        _state.update { state ->
            if (request == null) {
                state.copy(message = EntryMessage.EpubNothingToExport)
            } else {
                state.copy(epubRequest = request)
            }
        }
    }

    // The request leaves the state as soon as the file creator answers, so a recomposition never opens it twice. The
    // picks end once the book is being written, as a bulk action ends them; backing out keeps them.
    private fun exportEpub(uri: String?) {
        val request = _state.value.epubRequest ?: return

        _state.update { state ->
            state.copy(
                epubRequest = null,
                isExportingEpub = uri != null,
                selection = if (uri == null) state.selection else EntrySelection(),
            )
        }

        if (uri == null) return

        viewModelScope.launch {
            val message = epubActions.run(request = request, target = uri)

            _state.update { state -> state.copy(isExportingEpub = false, message = message) }
        }
    }

    // A failed refresh may open the work's page in the WebView; the screen's return then refreshes once.
    private fun onRefreshEvent(event: EntryWorkEvent) {
        if (event == EntryWorkEvent.RefreshWebViewOpened) {
            webViewRetry.onOpened()
            workLink(isShare = false)
        } else {
            refresh()
        }
    }

    private fun refresh() {
        if (_state.value.isRefreshing) return

        onEvent(EntryEvent.RefreshStarted)
        viewModelScope.launch {
            val message = services.refresher.refresh(key)

            onEvent(EntryEvent.RefreshFinished(message))
            load()
        }
    }

    private fun watchDownloads(paths: Set<String>) {
        if (paths == watchedPaths) return

        watchedPaths = paths
        downloadsJob?.cancel()
        downloadsJob =
            viewModelScope.launch {
                services.downloads.states(key = key, chapterPaths = paths).collect { downloads ->
                    onEvent(EntryEvent.DownloadsChanged(downloads))
                }
            }
    }

    private fun withWork(action: suspend (Work) -> EntryEvent?) {
        val work = _state.value.source?.run { entry.work } ?: return

        viewModelScope.launch {
            action(work)?.let(::onEvent)
            load()
        }
    }

    private fun workLink(isShare: Boolean) {
        viewModelScope.launch {
            onEvent(linkEvent(url = services.links.workUrl(key), isShare = isShare, isWebView = !isShare))
        }
    }

    private suspend fun openEditor() {
        val work = library.getWork(key)?.work
        val metadata = library.getWorkMetadata(key)

        if (work == null || metadata == null) {
            onEvent(EntryEvent.Missing)
        } else {
            val custom = editing.custom.info(key)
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

            lookupDetails()
        }
    }

    // The trackers answer after the editor is up; a failure leaves it with the stored details only.
    private fun lookupDetails() {
        viewModelScope.launch {
            val lookup = services.metadata.lookup(key)

            updateEdit { it.copy(lookup = lookup) }
        }
    }

    private fun chooseCover(url: String) {
        if (_state.value.edit?.isCoverLoading != false) return

        updateEdit { it.copy(isCoverLoading = true, coverProblem = null) }
        viewModelScope.launch {
            val change = services.metadata.cover(url)

            updateEdit { edit ->
                if (change is CoverChange.Replace) {
                    edit.copy(cover = change, pickedCoverUrl = url, isCoverLoading = false)
                } else {
                    edit.copy(coverProblem = CoverProblem.UNREADABLE, isCoverLoading = false)
                }
            }
        }
    }

    private fun refreshTracking() {
        viewModelScope.launch {
            services.metadata.refreshTracking(key)
            onEvent(EntryEvent.MessageRaised(EntryMessage.TrackingRefreshed))
            load()
        }
    }

    private fun syncDetails() {
        viewModelScope.launch {
            val result = services.metadata.sync(key)

            coverRevision = null
            onEvent(EntryEvent.MessageRaised(EntryMessage.DetailsSynced(result)))
            load()
        }
    }

    private fun openServicePick() {
        viewModelScope.launch {
            val found = services.metadata.services(key)
            val selected = library.getWorkMetadata(key)?.preferredTracker ?: 0

            onEvent(EntryEvent.ServicePickChanged(EntryServicePick(services = found, selected = selected)))
        }
    }

    private fun pickService(id: Int) {
        onEvent(EntryEvent.ServicePickChanged(null))
        viewModelScope.launch {
            library.getWorkMetadata(key)?.let { editing.updateWorkMetadata(key, it.copy(preferredTracker = id)) }
        }
    }

    private suspend fun pickCover(uri: String) {
        val file = coverReader.read(uri)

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

        when (editing.custom.edit(key = key, info = info, cover = cover)) {
            WorkEditResult.SAVED -> {
                val isCoverChanged = cover != CoverChange.Keep

                if (isCoverChanged) coverRevision = null
                _state.update { state ->
                    state.copy(edit = null, coverAccent = state.coverAccent.takeUnless { isCoverChanged })
                }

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

// The global defaults of J2K's chapter sheet, read each time the list loads so "Set as default" shows at once.
private fun Preferences.chapterDefaults(): ChapterListSettings =
    ChapterListSettings(
        sort = ChapterSortOrder.fromFlag(sortChapterOrder().get()),
        isDescending = chaptersDescAsDefault().get(),
        unread = ChapterFilterFlags.unread(filterChapterByRead().get()),
        downloaded = ChapterFilterFlags.downloaded(filterChapterByDownloaded().get()),
        bookmarked = ChapterFilterFlags.bookmarked(filterChapterByBookmarked().get()),
        isTitleHidden = hideChapterTitlesByDefault().get(),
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

// What the reducer hears once the screen has used the link or the message.
private fun EntryWorkEvent.handled(): EntryEvent =
    if (this == EntryWorkEvent.LinkHandled) EntryEvent.LinkHandled else EntryEvent.MessageShown
