package eu.kanade.tachiyomi.feature.manga.state

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import eu.kanade.tachiyomi.core.data.LibraryEditingRepository
import eu.kanade.tachiyomi.core.data.LibraryRepository
import eu.kanade.tachiyomi.core.data.WorkCustomInfo
import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.core.domain.Work
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.core.preferences.Preferences
import eu.kanade.tachiyomi.core.ui.state.WebViewReturnRetry
import eu.kanade.tachiyomi.domain.chapter.ChapterFilterFlags
import eu.kanade.tachiyomi.domain.chapter.ChapterListSettings
import eu.kanade.tachiyomi.domain.chapter.ChapterSortOrder
import eu.kanade.tachiyomi.domain.chapter.ScanlatorSettings
import eu.kanade.tachiyomi.domain.download.ChapterDownload
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

// One handler per event family; the work itself lives in the Entry*Actions helpers and the editor.
@Suppress("TooManyFunctions", "LongParameterList")
class EntryViewModel(
    private val key: WorkKey,
    private val library: LibraryRepository,
    private val editing: LibraryEditingRepository,
    coverReader: CoverFileReader,
    private val services: EntryServices,
    /** Where the chapter list is built, off the main thread: a long work has thousands of rows. */
    private val defaultDispatcher: CoroutineDispatcher,
    private val accents: CoverAccents,
    /** What the opening screen already showed of the work, for the first frame. */
    preview: EntryPreview? = null,
) : ViewModel() {
    private val _state =
        MutableStateFlow(
            openingState(
                key = key,
                preview = preview,
                isCoverThemed = services.preferences.themeMangaDetails().get(),
                accents = accents,
            ).copy(readButtonSide = ReadButtonSide.fromStored(services.preferences.readButtonSide().get())),
        )
    private val readFollowUp = EntryReadFollowUp(key = key, services = services)
    private val readMarks =
        EntryReadMarks(key = key, chapters = services.chapters, followUp = readFollowUp, scope = viewModelScope)
    private val chapterActions =
        EntryChapterActions(key = key, services = services, followUp = readFollowUp, readMarks = readMarks)
    private val massActions = EntryMassActions(key = key, services = services, chapterActions = chapterActions)
    private val listActions =
        EntryListActions(key = key, settings = editing.chapterSettings, preferences = services.preferences)
    private val favorites =
        EntryFavorites(editing = editing, categories = services.categories, preferences = services.preferences)
    private val epubActions = EntryEpubActions(key = key, export = services.epub)
    private val editor =
        EntryEditor(
            key = key,
            stores =
                EntryEditStores(
                    library = library,
                    editing = editing,
                    coverReader = coverReader,
                    metadata = services.metadata,
                ),
            state = _state,
            scope = viewModelScope,
            onSaved = ::onEditSaved,
        )
    private var downloadsJob: Job? = null

    // One read or list build at a time, in the order asked for, so an older list never lands on a newer one.
    private val listOrder = Mutex()

    // Read once per open: whether Local's files are EPUB books does not change while the page shows.
    private var isLocalEpub: Boolean? = null
    private var watchedPaths: Set<String>? = null

    // Read once per open and after each edit: the cover's bytes stay out of the reload after every chapter action.
    private var coverRevision: CoverRevision? = null
    private var sourceCoverRevision = 0
    private val webViewRetry = WebViewReturnRetry()

    val state: StateFlow<EntryUiState> = _state.asStateFlow()

    private val removedDownloadsRule =
        RemovedDownloadsRule(key = key, preferences = services.preferences, downloads = services.downloads)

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

            is EntryWorkEvent.CategoryCreated -> {
                withWork { work -> favorites.create(work = work, name = event.name) }
            }

            EntryWorkEvent.CategoryPickDismissed -> {
                onEvent(EntryEvent.CategoryPickClosed)
            }

            EntryWorkEvent.RemovalUndone -> {
                withWork { favorites.undoRemoval() }
            }

            is EntryRefreshEvent -> {
                onRefreshEvent(event)
            }

            is EntryWorkEvent.RereadStarted -> {
                startReread(event.then)
            }

            is EntryTrackingEvent -> {
                onTrackingEvent(event)
            }

            EntryWorkEvent.Shared, EntryWorkEvent.OpenedInBrowser -> {
                workLink(isShare = event == EntryWorkEvent.Shared)
            }

            EntryWorkEvent.LinkHandled -> {
                onEvent(EntryEvent.LinkHandled)
            }

            is EntryReadMarkEvent -> {
                onReadMarkEvent(event)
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
                onAccentRead(event.accent)
            }

            is EntryEpubEvent -> {
                onEpubEvent(event)
            }
        }
    }

    private fun startReread(then: () -> Unit) {
        viewModelScope.launch {
            chapterActions.markAllUnread(_state.value)
            load()
            then()
        }
    }

    private fun onReadMarkEvent(event: EntryReadMarkEvent) {
        when (event) {
            EntryWorkEvent.MessageShown -> {
                readMarks.settle()
                onEvent(EntryEvent.MessageShown)
            }

            EntryWorkEvent.ReadUndone -> {
                readMarks.takeBack()?.let { chapter ->
                    withWork {
                        readMarks.restore(chapter)
                        null
                    }
                }
            }
        }
    }

    override fun onCleared() {
        readMarks.settle()
    }

    private fun onAccentRead(accent: Int?) {
        val cover = _state.value.header.cover

        if (cover != null && accent != null) accents[cover] = accent
        onEvent(EntryHeaderEvent.CoverAccentRead(accent))
    }

    private fun onTrackingEvent(event: EntryTrackingEvent) {
        when (event) {
            EntryTrackingEvent.Refreshed -> askTrackers(::refreshTracking)
            EntryTrackingEvent.DetailsSyncRequested -> askTrackers(::syncDetails)
            EntryTrackingEvent.PreferredServiceRequested -> askTrackers(::findServices)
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

        if (event is EntryListEvent.ReadButtonMoved) _state.update { it.copy(readButtonSide = event.side) }

        viewModelScope.launch {
            listActions.run(event = event, source = source)
            load()
        }
    }

    fun onEditEvent(event: EntryEditEvent) {
        editor.onEvent(event)
    }

    private fun load(isOpening: Boolean = false) {
        viewModelScope.launch { read(isOpening) }
    }

    private suspend fun read(isOpening: Boolean = false) {
        listOrder.withLock { readInTurn(isOpening) }
    }

    private suspend fun build(
        source: EntrySource,
        downloads: Map<String, ChapterDownload>,
    ): EntryChapterList = withContext(defaultDispatcher) { buildChapterList(source = source, downloads = downloads) }

    private suspend fun readInTurn(isOpening: Boolean) {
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
                    readTimes = library.readTimes(key),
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

            onEvent(EntryEvent.Loaded(source = source, list = build(source, _state.value.downloads)))
            watchDownloads(entry.chapters.mapTo(mutableSetOf()) { chapter -> chapter.path })

            // J2K fetches a work it has never fetched when its page opens.
            if (isOpening && (!metadata.isInitialized || entry.chapters.isEmpty())) refresh(isAsked = false)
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
            sourceCoverRevision = sourceCoverRevision,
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
    private fun onRefreshEvent(event: EntryRefreshEvent) {
        when (event) {
            EntryWorkEvent.RefreshWebViewOpened -> {
                webViewRetry.onOpened()
                workLink(isShare = false)
            }

            is EntryWorkEvent.RemovedDownloadsAnswered -> {
                answerRemovedDownloads(event)
            }

            EntryWorkEvent.Refreshed -> {
                refresh()
            }
        }
    }

    private fun refresh(isAsked: Boolean = true) {
        if (_state.value.isRefreshing) {
            // Pulling while the page's own fetch runs brings its indicator up.
            if (isAsked) onEvent(EntryEvent.RefreshStarted())
            return
        }

        onEvent(EntryEvent.RefreshStarted(isAsked))
        viewModelScope.launch {
            val shown = _state.value
            var removed = emptyList<String>()
            val message =
                services.refresher.refresh(
                    key = key,
                    onRemoved = { paths -> removed = paths },
                    // The list shows while the details are still on their way.
                    onChaptersStored = { read() },
                )

            onEvent(EntryEvent.RefreshFinished(message))
            load()
            removedDownloadsRule.onRemoved(downloadedAmong(shown, removed))?.let { question ->
                onEvent(EntryEvent.RemovedDownloadsAsked(question))
            }

            if (isAsked && message == null) refreshLooks()
        }
    }

    // What a refresh the user asked for brings besides the source's answer: the picture again, for a source that
    // replaces it at the same address, and the details an earlier sync took from the trackers.
    private suspend fun refreshLooks() {
        val cover = _state.value.header.cover

        if (cover != null && cover.customRevision == null && services.pictures.reload(cover)) {
            sourceCoverRevision++
            read()
        }

        if (_state.value.isAskingTrackers) return

        val isChanged =
            services.metadata.follow(key = key, onAsked = { _state.update { it.copy(isAskingTrackers = true) } })

        _state.update { it.copy(isAskingTrackers = false) }

        if (isChanged) {
            coverRevision = null
            read()
        }
    }

    private fun answerRemovedDownloads(event: EntryWorkEvent.RemovedDownloadsAnswered) {
        val question = _state.value.removedDownloads ?: return

        onEvent(EntryEvent.RemovedDownloadsAsked(null))
        viewModelScope.launch {
            removedDownloadsRule.answer(
                removed = question,
                isDeleted = event.isDeleted,
                isRemembered = event.isRemembered,
            )
        }
    }

    private fun watchDownloads(paths: Set<String>) {
        if (paths == watchedPaths) return

        watchedPaths = paths
        downloadsJob?.cancel()
        downloadsJob =
            viewModelScope.launch {
                services.downloads.states(key = key, chapterPaths = paths).collect(::onDownloads)
            }
    }

    private suspend fun onDownloads(downloads: Map<String, ChapterDownload>) {
        if (!_state.value.isListOutdatedBy(downloads)) {
            onEvent(EntryEvent.DownloadsChanged(downloads))
        } else {
            listOrder.withLock {
                val list = _state.value.source?.let { source -> build(source, downloads) }

                onEvent(EntryEvent.DownloadsChanged(downloads = downloads, list = list))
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

    // Trackers answer slowly, so the page shows its progress bar and takes one of these at a time.
    private fun askTrackers(action: suspend () -> EntryEvent) {
        if (_state.value.isAskingTrackers) return

        _state.update { it.copy(isAskingTrackers = true) }
        viewModelScope.launch {
            val event = action()

            _state.update { it.copy(isAskingTrackers = false) }
            onEvent(event)
            load()
        }
    }

    private suspend fun refreshTracking(): EntryEvent {
        val isRefreshed = services.metadata.refreshTracking(key)

        return EntryEvent.MessageRaised(
            if (isRefreshed) EntryMessage.TrackingRefreshed else EntryMessage.TrackingRefreshFailed,
        )
    }

    private suspend fun syncDetails(): EntryEvent {
        val result = services.metadata.sync(key)

        coverRevision = null

        return EntryEvent.MessageRaised(EntryMessage.DetailsSynced(result))
    }

    private suspend fun findServices(): EntryEvent {
        val found = services.metadata.services(key)
        val selected = library.getWorkMetadata(key)?.preferredTracker ?: 0

        return EntryEvent.ServicePickChanged(EntryServicePick(services = found, selected = selected))
    }

    private fun pickService(id: Int) {
        onEvent(EntryEvent.ServicePickChanged(null))
        viewModelScope.launch {
            library.getWorkMetadata(key)?.let { editing.updateWorkMetadata(key, it.copy(preferredTracker = id)) }
        }
    }

    // The saved edits show at once; a new cover also drops the color and the revision read from the old one.
    private fun onEditSaved(isCoverChanged: Boolean) {
        if (isCoverChanged) {
            coverRevision = null
            _state.update { it.copy(coverAccent = null, coverOffers = it.coverOffers.copy(pickedUrl = null)) }
        }

        load()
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
