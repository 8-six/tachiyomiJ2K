package eu.kanade.tachiyomi.feature.tracking.state

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.core.track.EnhancedTrackService
import eu.kanade.tachiyomi.core.track.Track
import eu.kanade.tachiyomi.core.track.TrackSearch
import eu.kanade.tachiyomi.core.track.TrackService
import eu.kanade.tachiyomi.core.track.withNewTrackInfo
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.joinAll
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.IOException
import java.time.ZoneId
import java.util.concurrent.ConcurrentHashMap

/**
 * J2K's tracking sheet of one work: which trackers link it, and the calls that link, edit and unlink its entries.
 * Every tracker call runs on [ioDispatcher]; a failure marks its tracker and shows a message, as J2K's toast did.
 */
@Suppress("TooManyFunctions", "LongParameterList") // One handler per action, one collaborator per job.
class TrackingSheetViewModel(
    private val key: WorkKey,
    private val catalog: TrackerCatalog,
    private val tracking: WorkTracking,
    private val refresher: TrackRefresher,
    private val logins: TrackingSheetLogins,
    private val ioDispatcher: CoroutineDispatcher,
    private val zone: ZoneId = ZoneId.systemDefault(),
) : ViewModel() {
    private val _state = MutableStateFlow(TrackingSheetUiState())
    private var work: TrackedWork? = null
    private var tracks: List<Track> = emptyList()
    private var results: List<TrackSearch> = emptyList()
    private var searchJob: Job? = null
    private var refreshJob: Job? = null

    // One call at a time per tracker: an edit made during a refresh waits for it and starts from what it read.
    private val locks = ConcurrentHashMap<Int, Mutex>()

    // The chapters the editor shows but the tracker doesn't have yet, by tracker.
    private val steps = ConcurrentHashMap<Int, Int>()

    val state: StateFlow<TrackingSheetUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch { load() }
        viewModelScope.launch { logins.outcomes().collect(::onLogin) }
    }

    fun onEvent(event: TrackingSheetEvent) {
        val dialog = _state.value.dialog

        _state.update { it.reduce(event) }

        when (event) {
            is TrackingSheetEvent.Refresh -> refresh(event)

            is TrackingSheetEvent.AddClicked -> add(syncId = event.syncId, isPrivate = event.isPrivate)

            is TrackingSheetEvent.TitleClicked -> onTitle(event.syncId)

            TrackingSheetEvent.SearchSubmitted -> _state.value.search?.let(::search)

            TrackingSheetEvent.SearchClosed -> searchJob?.cancel()

            is TrackingSheetEvent.Login -> onLoginEvent(event = event, dialog = dialog)

            is TrackingSheetEvent.ResultPicked -> pick(index = event.index, isPrivate = event.isPrivate)

            is TrackingSheetEvent.ReplaceChosen -> (dialog as? TrackingDialog.Replace)?.let { replace(it, event) }

            is TrackingSheetEvent.RemoveConfirmed -> dialog?.let { remove(it.syncId, event.isAlsoFromService) }

            is TrackingSheetEvent.Edit -> onEdit(event = event, dialog = dialog)

            // The reducer already applied these.
            is TrackingSheetEvent.EditorToggled,
            is TrackingSheetEvent.QueryChanged,
            is TrackingSheetEvent.OpenDialog,
            TrackingSheetEvent.DialogDismissed,
            TrackingSheetEvent.MessageShown,
            TrackingSheetEvent.AuthUrlOpened,
            -> Unit
        }
    }

    private suspend fun load() {
        work = tracking.work(key)
        tracks = tracking.tracks(key)
        _state.update { it.copy(isLoading = false, items = items()) }
    }

    private fun onLoginEvent(
        event: TrackingSheetEvent.Login,
        dialog: TrackingDialog?,
    ) {
        when (event) {
            is TrackingSheetEvent.LoginClicked -> login(event.syncId)
            is TrackingSheetEvent.CredentialsSubmitted -> (dialog as? TrackingDialog.Login)?.let { submit(it, event) }
        }
    }

    private fun login(syncId: Int) {
        when (val start = logins.start(syncId)) {
            is TrackingLoginStart.Browser -> _state.update { it.copy(authUrl = start.url) }
            is TrackingLoginStart.Failed -> _state.update { it.copy(message = start.message) }
            TrackingLoginStart.Credentials -> _state.update { it.copy(dialog = TrackingDialog.Login(syncId)) }
            TrackingLoginStart.Done -> viewModelScope.launch { load() }
        }
    }

    private fun submit(
        dialog: TrackingDialog.Login,
        event: TrackingSheetEvent.CredentialsSubmitted,
    ) {
        viewModelScope.launch {
            _state.update { it.copy(busy = it.busy + dialog.syncId) }
            val failure = logins.submit(syncId = dialog.syncId, username = event.username, password = event.password)

            _state.update { it.copy(busy = it.busy - dialog.syncId) }

            // J2K keeps the dialog open after a failed login so the user can fix the password.
            if (failure == null) {
                _state.update { it.copy(dialog = null) }
                load()
            } else {
                _state.update { it.copy(message = failure) }
            }
        }
    }

    private suspend fun onLogin(outcome: TrackingLoginOutcome) {
        _state.update { state ->
            val busy = if (outcome.isFinishing) state.busy + outcome.syncId else state.busy - outcome.syncId

            state.copy(busy = busy, message = outcome.failure ?: state.message)
        }

        if (!outcome.isFinishing) load()
    }

    // J2K refreshes in silence when offline, unless the user asked for it.
    private fun refresh(event: TrackingSheetEvent.Refresh) {
        val previous = refreshJob
        val only = (event as? TrackingSheetEvent.BrowserReturned)?.syncId

        refreshJob =
            viewModelScope.launch {
                previous?.join()
                load()

                val services = catalog.services.filter { (only == null || it.id == only) && linked(it) != null }

                if (!refresher.isOnline) {
                    if (event ==
                        TrackingSheetEvent.RefreshClicked
                    ) {
                        _state.update { it.copy(message = TrackingMessage.Offline) }
                    }
                } else if (services.isNotEmpty()) {
                    _state.update { it.copy(isRefreshing = true) }

                    try {
                        services.map { service -> run(service) { refresher.refresh(key, service.id) } }.joinAll()
                        withContext(ioDispatcher) { refresher.syncDetails(key) }
                    } finally {
                        _state.update { it.copy(isRefreshing = false) }
                    }
                }
            }
    }

    private fun onTitle(syncId: Int) {
        val service = catalog.service(syncId) ?: return

        if (service is EnhancedTrackService) {
            // J2K: an enhanced tracker's title unlinks it, since its match can't be changed.
            run(service) { tracking.delete(key, syncId) }
        } else {
            openSearch(service = service, isPrivate = false)
        }
    }

    private fun add(
        syncId: Int,
        isPrivate: Boolean,
    ) {
        val service = catalog.service(syncId) ?: return

        if (service is EnhancedTrackService) {
            match(service = service, enhanced = service)
        } else {
            openSearch(service = service, isPrivate = isPrivate)
        }
    }

    private fun openSearch(
        service: TrackService,
        isPrivate: Boolean,
    ) {
        val search =
            TrackSearchState(
                syncId = service.id,
                query = work?.title.orEmpty(),
                isPrivate = isPrivate,
                isPrivateSupported = service.supportsPrivateTracking,
                linkedUrl = linked(service)?.trackingUrl,
            )

        _state.update { it.copy(search = search) }
        search(search)
    }

    private fun search(search: TrackSearchState) {
        val service = catalog.service(search.syncId) ?: return
        val query = search.query.trim()

        if (query.isEmpty()) return

        searchJob?.cancel()
        searchJob =
            viewModelScope.launch {
                updateSearch { it.copy(isLoading = true, error = null, results = emptyList()) }

                try {
                    val found =
                        withContext(ioDispatcher) { service.search(query, novel = work?.kind == MediaKind.NOVEL) }

                    results = found
                    updateSearch { it.copy(isLoading = false, results = found.map(::toResult)) }

                    // J2K links a lone result right away when nothing is linked yet.
                    if (found.size == 1 && linked(service) == null) pick(index = 0, isPrivate = search.isPrivate)
                } catch (e: IOException) {
                    updateSearch { it.copy(isLoading = false, error = e.toTrackingError()) }
                }
            }
    }

    private fun pick(
        index: Int,
        isPrivate: Boolean,
    ) {
        val search = _state.value.search
        val service = search?.let { catalog.service(it.syncId) }
        val result = results.getOrNull(index)

        if (search == null || service == null || result == null) return

        val current = linked(service)
        val isPick = isPrivate || search.isPrivate

        if (current != null && service.canRemoveFromService && current.trackingUrl != result.track.trackingUrl) {
            val replace = TrackingDialog.Replace(syncId = service.id, resultIndex = index, isPrivate = isPick)

            _state.update { it.copy(dialog = replace) }
        } else {
            closeSearch()
            link(service = service, track = result.track, isPrivate = isPick)
        }
    }

    private fun replace(
        dialog: TrackingDialog.Replace,
        event: TrackingSheetEvent.ReplaceChosen,
    ) {
        val service = catalog.service(dialog.syncId) ?: return
        val result = results.getOrNull(dialog.resultIndex) ?: return
        val current = linked(service)

        closeSearch()
        run(service) {
            if (event.isRemovingOld && current != null) service.removeFromService(current)

            bind(service = service, track = result.track, isPrivate = dialog.isPrivate)
        }
    }

    private fun match(
        service: TrackService,
        enhanced: EnhancedTrackService,
    ) {
        run(service) {
            val match =
                try {
                    enhanced.match(key.path)
                } catch (_: IOException) {
                    null
                }

            if (match == null) {
                _state.update { it.copy(message = TrackingMessage.NoMatch) }
            } else {
                bind(service = service, track = match.track, isPrivate = false)
            }
        }
    }

    private fun link(
        service: TrackService,
        track: Track,
        isPrivate: Boolean,
    ) {
        run(service) { bind(service = service, track = track, isPrivate = isPrivate) }
    }

    // The caller starts the track from the library, which J2K's add did itself (D-141).
    private suspend fun bind(
        service: TrackService,
        track: Track,
        isPrivate: Boolean,
    ) {
        val picked = track.copy(isPrivate = isPrivate)
        val started = work?.let { service.withNewTrackInfo(picked, it.readInfo) } ?: picked

        tracking.link(key, service.bind(started))
    }

    // The pickers name their tracker through the dialog they close; the date menu and the overflow menu name it.
    private fun onEdit(
        event: TrackingSheetEvent.Edit,
        dialog: TrackingDialog?,
    ) {
        val syncId = dialog?.syncId

        when (event) {
            is TrackingSheetEvent.StatusPicked -> {
                syncId?.let { edit(it) { service, track -> status(service, track, event) } }
            }

            is TrackingSheetEvent.ScorePicked -> {
                syncId?.let { edit(it) { service, track -> track.copy(score = service.indexToScore(event.index)) } }
            }

            is TrackingSheetEvent.ChaptersPicked -> {
                syncId?.let { edit(it) { _, track -> track.copy(lastChapterRead = event.chapters.toFloat()) } }
            }

            is TrackingSheetEvent.ChaptersStepped -> {
                step(event)
            }

            is TrackingSheetEvent.DatePicked -> {
                (dialog as? TrackingDialog.ReadingDate)?.let {
                    setDate(syncId = it.syncId, date = it.date, millis = ReadingDates.fromPicker(event.utcMillis, zone))
                }
            }

            is TrackingSheetEvent.DateSuggestionUsed -> {
                useSuggestion(event)
            }

            is TrackingSheetEvent.DateRemoved -> {
                setDate(syncId = event.syncId, date = event.date, millis = 0L)
            }

            is TrackingSheetEvent.PrivateToggled -> {
                edit(event.syncId) { _, track -> track.copy(isPrivate = !track.isPrivate) }
            }
        }
    }

    private fun step(event: TrackingSheetEvent.ChaptersStepped) {
        val service = catalog.service(event.syncId) ?: return
        val entry = _state.value.item(event.syncId)?.entry
        val chapters = entry?.stepped(event.delta) ?: return

        steps[service.id] = chapters
        _state.update { it.copy(items = items()) }

        run(service) {
            // Null when a call before this one already sent the last tap.
            steps[service.id]?.let { target ->
                try {
                    change(service) { track -> track.copy(lastChapterRead = target.toFloat()) }
                } finally {
                    steps.remove(service.id, target)
                }
            }
        }
    }

    private fun useSuggestion(event: TrackingSheetEvent.DateSuggestionUsed) {
        val entry = _state.value.item(event.syncId)?.entry ?: return
        val suggestion =
            when (event.date) {
                TrackDate.STARTED -> entry.startSuggestion
                TrackDate.FINISHED -> entry.finishSuggestion
            } ?: return

        setDate(syncId = event.syncId, date = event.date, millis = suggestion)
    }

    private fun setDate(
        syncId: Int,
        date: TrackDate,
        millis: Long,
    ) {
        edit(syncId) { _, track ->
            when (date) {
                TrackDate.STARTED -> track.copy(startedReadingDate = millis)
                TrackDate.FINISHED -> track.copy(finishedReadingDate = millis)
            }
        }
    }

    private fun remove(
        syncId: Int,
        isAlsoFromService: Boolean,
    ) {
        val service = catalog.service(syncId) ?: return
        val track = linked(service) ?: return

        run(service) {
            tracking.delete(key, syncId)

            if (isAlsoFromService && service.canRemoveFromService) service.removeFromService(track)
        }
    }

    private fun edit(
        syncId: Int,
        change: (TrackService, Track) -> Track,
    ) {
        val service = catalog.service(syncId) ?: return

        run(service) { change(service) { track -> change(service, track) } }
    }

    // Reads the track again: a refresh may have changed it while this call waited.
    private suspend fun change(
        service: TrackService,
        edit: (Track) -> Track,
    ) {
        tracking
            .tracks(key)
            .firstOrNull { it.syncId == service.id }
            ?.let { track -> tracking.save(key, service.update(edit(track))) }
    }

    // A tracker call with J2K's progress over the logo; the list is read again whatever the outcome.
    private fun run(
        service: TrackService,
        call: suspend () -> Unit,
    ): Job =
        viewModelScope.launch {
            locks.computeIfAbsent(service.id) { Mutex() }.withLock {
                _state.update { it.copy(busy = it.busy + service.id) }

                val error =
                    try {
                        withContext(ioDispatcher) { call() }
                        null
                    } catch (e: IOException) {
                        e.toTrackingError()
                    }

                tracks = tracking.tracks(key)
                _state.update { state ->
                    val items = items()

                    state.copy(
                        items = items,
                        isEditing = state.isEditing && items.any { it.isLogged && it.entry != null },
                        busy = state.busy - service.id,
                        failed = if (error == null) state.failed - service.id else state.failed + service.id,
                        message = error?.let { TrackingMessage.Failed(service.name, it) } ?: state.message,
                    )
                }
            }
        }

    private fun closeSearch() {
        searchJob?.cancel()
        _state.update { it.copy(search = null) }
    }

    private fun updateSearch(change: (TrackSearchState) -> TrackSearchState) {
        _state.update { state -> state.copy(search = state.search?.let(change)) }
    }

    private fun linked(service: TrackService): Track? =
        tracks.firstOrNull { it.syncId == service.id }?.takeIf { service.isLogged }

    // J2K lists logged-in trackers; Tachi lists the logged-out ones after them with a way to log in (D-177). Both
    // follow the user's tracker order from the tracker details.
    private fun items(): List<TrackerItem> {
        val isNovel = work?.kind == MediaKind.NOVEL
        val sourceClass = catalog.sources.className(key.sourceId)

        val isShown = { service: TrackService ->
            (!isNovel || service.supportsNovels) && (service !is EnhancedTrackService || service.accepts(sourceClass))
        }

        val shown = catalog.ordered().filter(isShown)
        // As J2K, the sheet lists the trackers the user signed in to; with none, each one offers its login.
        val logged = shown.filter { service -> service.isLogged }

        return logged.ifEmpty { shown }.map(::item)
    }

    private fun item(service: TrackService): TrackerItem =
        TrackerItem(
            syncId = service.id,
            name = service.name,
            isLogged = service.isLogged,
            isEnhanced = service is EnhancedTrackService,
            entry = linked(service)?.let { track -> entry(service, track) },
            statuses = service.statuses.map { status -> StatusOption(status, service.statusLabel(status)) },
            scores = service.scoreList(),
            isPrivateSupported = service.supportsPrivateTracking,
            hasReadingDates = service.supportsReadingDates,
            isRemovableFromService = service.canRemoveFromService,
        )

    private fun entry(
        service: TrackService,
        track: Track,
    ): TrackedEntry {
        val score = service.displayScore(track)
        val readInfo = work?.readInfo

        return TrackedEntry(
            title = track.title,
            url = track.trackingUrl,
            status = service.statusLabel(track.status),
            lastChapterRead = steps[service.id] ?: track.lastChapterRead.toInt(),
            totalChapters = track.totalChapters,
            score = score.takeIf { track.score != 0f },
            scoreIndex = service.scoreList().indexOf(score).coerceAtLeast(0),
            startedAt = track.startedReadingDate,
            finishedAt = track.finishedReadingDate,
            startSuggestion =
                readInfo?.let {
                    ReadingDates.suggestion(current = track.startedReadingDate, suggested = it.firstReadAt, zone = zone)
                },
            finishSuggestion =
                readInfo?.let {
                    ReadingDates.suggestion(current = track.finishedReadingDate, suggested = it.lastReadAt, zone = zone)
                },
            isPrivate = track.isPrivate,
        )
    }

    private fun status(
        service: TrackService,
        track: Track,
        event: TrackingSheetEvent.StatusPicked,
    ): Track {
        val picked = track.copy(status = event.status)

        // J2K fills the progress in when the entry is marked completed.
        return if (event.status == service.completedStatus && track.totalChapters > 0) {
            picked.copy(lastChapterRead = track.totalChapters.toFloat())
        } else {
            picked
        }
    }

    private fun toResult(search: TrackSearch): TrackSearchResult =
        TrackSearchResult(
            title = search.track.title,
            url = search.track.trackingUrl,
            coverUrl = search.coverUrl,
            summary = search.summary,
            publishingStatus = search.publishingStatus,
            publishingType = search.publishingType,
            startDate = search.startDate,
        )
}
