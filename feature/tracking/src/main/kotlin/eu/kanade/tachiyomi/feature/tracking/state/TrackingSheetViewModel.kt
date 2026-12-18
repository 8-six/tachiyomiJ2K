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
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.IOException
import java.time.ZoneId

/**
 * J2K's tracking sheet of one work: which trackers link it, and the calls that link, edit and unlink its entries.
 * Every tracker call runs on [ioDispatcher]; a failure marks its tracker and shows a message, as J2K's toast did.
 */
@Suppress("TooManyFunctions") // One handler per sheet action, as J2K's presenter has one per tracking call.
class TrackingSheetViewModel(
    private val key: WorkKey,
    private val catalog: TrackerCatalog,
    private val tracking: WorkTracking,
    private val ioDispatcher: CoroutineDispatcher,
    private val zone: ZoneId = ZoneId.systemDefault(),
) : ViewModel() {
    private val _state = MutableStateFlow(TrackingSheetUiState())
    private var work: TrackedWork? = null
    private var tracks: List<Track> = emptyList()
    private var results: List<TrackSearch> = emptyList()
    private var searchJob: Job? = null

    val state: StateFlow<TrackingSheetUiState> = _state.asStateFlow()

    init {
        load()
    }

    fun onEvent(event: TrackingSheetEvent) {
        val dialog = _state.value.dialog

        _state.update { it.reduce(event) }

        when (event) {
            TrackingSheetEvent.Opened -> load()

            is TrackingSheetEvent.AddClicked -> add(syncId = event.syncId, isPrivate = event.isPrivate)

            is TrackingSheetEvent.TitleClicked -> onTitle(event.syncId)

            TrackingSheetEvent.SearchSubmitted -> _state.value.search?.let(::search)

            TrackingSheetEvent.SearchClosed -> searchJob?.cancel()

            is TrackingSheetEvent.ResultPicked -> pick(index = event.index, isPrivate = event.isPrivate)

            is TrackingSheetEvent.ReplaceChosen -> (dialog as? TrackingDialog.Replace)?.let { replace(it, event) }

            is TrackingSheetEvent.RemoveConfirmed -> dialog?.let { remove(it.syncId, event.isAlsoFromService) }

            is TrackingSheetEvent.Edit -> onEdit(event = event, dialog = dialog)

            // The reducer already applied these.
            is TrackingSheetEvent.QueryChanged,
            is TrackingSheetEvent.StatusClicked,
            is TrackingSheetEvent.ScoreClicked,
            is TrackingSheetEvent.ChaptersClicked,
            is TrackingSheetEvent.DateEditClicked,
            is TrackingSheetEvent.RemoveClicked,
            TrackingSheetEvent.DialogDismissed,
            TrackingSheetEvent.MessageShown,
            -> Unit
        }
    }

    private fun load() {
        viewModelScope.launch {
            work = tracking.work(key)
            tracks = tracking.tracks(key)
            _state.update { it.copy(isLoading = false, items = items()) }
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
        val track = linked(service) ?: return

        run(service) { tracking.save(key, service.update(change(service, track))) }
    }

    // A tracker call with J2K's progress over the logo; the list is read again whatever the outcome.
    private fun run(
        service: TrackService,
        call: suspend () -> Unit,
    ) {
        viewModelScope.launch {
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
                state.copy(
                    items = items(),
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

        return catalog
            .ordered()
            .asSequence()
            .filter(isShown)
            .sortedByDescending { service -> service.isLogged }
            .map(::item)
            .toList()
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
            lastChapterRead = track.lastChapterRead.toInt(),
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
