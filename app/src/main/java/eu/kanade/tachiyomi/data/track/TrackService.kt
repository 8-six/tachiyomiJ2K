package eu.kanade.tachiyomi.data.track

import androidx.annotation.CallSuper
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import eu.kanade.tachiyomi.data.database.DatabaseHelper
import eu.kanade.tachiyomi.data.database.models.Track
import eu.kanade.tachiyomi.data.track.model.TrackMangaMetadata
import eu.kanade.tachiyomi.data.track.model.TrackSearch
import eu.kanade.tachiyomi.network.NetworkHelper
import eu.kanade.tachiyomi.util.system.executeOnIO
import okhttp3.OkHttpClient
import uy.kohesive.injekt.injectLazy

abstract class TrackService(
    val id: Int,
) {
    val trackPreferences: TrackPreferences by injectLazy()
    val networkService: NetworkHelper by injectLazy()
    val db: DatabaseHelper by injectLazy()

    open fun canRemoveFromService() = false

    open val client: OkHttpClient
        get() = networkService.client

    // Name of the manga sync service to display
    @StringRes
    abstract fun nameRes(): Int

    // Application and remote support for reading dates
    open val supportsReadingDates: Boolean = false

    // Whether the remote service supports marking a tracked entry as private
    open val supportsPrivateTracking: Boolean = false

    @DrawableRes
    abstract fun getLogo(): Int

    abstract fun getTrackerColor(): Int

    abstract fun getLogoColor(): Int

    abstract fun getStatusList(): List<Int>

    abstract fun isCompletedStatus(index: Int): Boolean

    abstract fun completedStatus(): Int

    abstract fun readingStatus(): Int

    abstract fun planningStatus(): Int

    // KMK -->

    /** Status meaning "on hold", or -1 if the service has none. */
    open fun onHoldStatus(): Int = -1

    /** Status meaning "dropped", or -1 if the service has none. */
    open fun droppedStatus(): Int = -1

    /** Status meaning "rereading", or -1 if the service has none. */
    open fun rereadingStatus(): Int = -1
    // KMK <--

    abstract fun getStatus(status: Int): String

    abstract fun getGlobalStatus(status: Int): String

    abstract fun getScoreList(): List<String>

    open fun indexToScore(index: Int): Float = index.toFloat()

    open fun get10PointScore(score: Float): Float = score

    abstract fun displayScore(track: Track): String

    abstract suspend fun add(track: Track): Track

    abstract suspend fun update(
        track: Track,
        setToRead: Boolean = false,
    ): Track

    abstract suspend fun bind(track: Track): Track

    abstract suspend fun search(query: String): List<TrackSearch>

    // 8SIX -->

    /** Whether the service tracks novels too. Only these services are offered for a novel. */
    open val supportsNovels: Boolean = false

    /** Searches for [query]; with [novel], novels instead of manga. A service without novels searches manga. */
    open suspend fun search(
        query: String,
        novel: Boolean,
    ): List<TrackSearch> = search(query)
    // 8SIX <--

    abstract suspend fun refresh(track: Track): Track

    /** Whether [getMangaMetadata] is implemented by this service. */
    open val supportsMetadata: Boolean = false

    // 8SIX -->

    /** Whether [search] and [getMangaMetadata] also work without an account, so details can be synced when not logged in. */
    open val supportsAnonymousMetadata: Boolean = false

    /** Whether [getRecommendations] is implemented by this service. */
    open val supportsRecommendations: Boolean = false

    /** The series the tracker recommends for [track], for the manga page's suggestions. Works without an account. */
    open suspend fun getRecommendations(track: Track): List<TrackSearch> = emptyList()
    // 8SIX <--

    /**
     * Fetches the series information of a tracked entry so the manga's details can be filled in or synced.
     */
    open suspend fun getMangaMetadata(track: Track): TrackMangaMetadata = throw UnsupportedOperationException()

    abstract suspend fun login(
        username: String,
        password: String,
    )

    open suspend fun removeFromService(track: Track): Boolean = false

    open fun updateTrackStatus(
        track: Track,
        setToReadStatus: Boolean,
        setToComplete: Boolean = false,
        mustReadToComplete: Boolean = false,
    ) {
        if (setToReadStatus && track.status == planningStatus() && track.last_chapter_read != 0f) {
            track.status = readingStatus()
        }
        if (setToComplete &&
            // 8SIX: a finished reread completes the entry again too
            (!mustReadToComplete || track.status == readingStatus() || track.status == rereadingStatus()) &&
            track.total_chapters != 0 &&
            track.last_chapter_read.toInt() == track.total_chapters
        ) {
            track.status = completedStatus()
        }
    }

    @CallSuper
    open fun logout() {
        trackPreferences.setCredentials(this, "", "")
    }

    open val isLogged: Boolean
        get() =
            getUsername().isNotEmpty() &&
                getPassword().isNotEmpty()

    fun getUsername() = trackPreferences.trackUsername(this).get()

    fun getPassword() = trackPreferences.trackPassword(this).get()

    fun saveCredentials(
        username: String,
        password: String,
    ) {
        trackPreferences.setCredentials(this, username, password)
    }
}

suspend fun TrackService.updateNewTrackInfo(track: Track) {
    val manga = db.getManga(track.manga_id).executeOnIO()
    val allRead =
        manga?.isOneShotOrCompleted(db) == true &&
            db.getChapters(track.manga_id).executeOnIO().all { it.read }
    if (supportsReadingDates) {
        track.started_reading_date = getStartDate(track)
        track.finished_reading_date = getCompletedDate(track, allRead)
    }
    track.last_chapter_read = getLastChapterRead(track).takeUnless {
        it == 0f && allRead
    } ?: 1f
    if (track.last_chapter_read == 0f) {
        track.status = planningStatus()
    }
    if (allRead) {
        track.status = completedStatus()
    }
}

suspend fun TrackService.getStartDate(track: Track): Long {
    if (db.getChapters(track.manga_id).executeOnIO().any { it.read }) {
        val chapters = db.getHistoryByMangaId(track.manga_id).executeOnIO().filter { it.last_read > 0 }
        val date = chapters.minOfOrNull { it.last_read } ?: return 0L
        return if (date <= 0L) 0L else date
    }
    return 0L
}

suspend fun TrackService.getCompletedDate(
    track: Track,
    allRead: Boolean,
): Long {
    if (allRead) {
        val chapters = db.getHistoryByMangaId(track.manga_id).executeOnIO()
        val date = chapters.maxOfOrNull { it.last_read } ?: return 0L
        return if (date <= 0L) 0L else date
    }
    return 0L
}

suspend fun TrackService.getLastChapterRead(track: Track): Float {
    val chapters = db.getChapters(track.manga_id).executeOnIO()
    val lastChapterRead = chapters.filter { it.read }.minByOrNull { it.source_order }
    return lastChapterRead?.takeIf { it.isRecognizedNumber }?.chapter_number ?: 0f
}
