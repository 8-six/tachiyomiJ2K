package eu.kanade.tachiyomi.core.track.mangaupdates

import eu.kanade.tachiyomi.core.track.Track
import eu.kanade.tachiyomi.core.track.TrackCredentials
import eu.kanade.tachiyomi.core.track.TrackRecommendations
import eu.kanade.tachiyomi.core.track.TrackSearch
import eu.kanade.tachiyomi.core.track.TrackService
import eu.kanade.tachiyomi.core.track.TrackStatusLabel
import eu.kanade.tachiyomi.core.track.TrackerException
import eu.kanade.tachiyomi.core.track.TrackerIds
import eu.kanade.tachiyomi.core.track.mangaupdates.dto.copyTo
import eu.kanade.tachiyomi.core.track.mangaupdates.dto.toTrackSearch
import eu.kanade.tachiyomi.core.track.metadata.TrackWorkMetadata
import eu.kanade.tachiyomi.domain.library.TrackingStatus
import okhttp3.OkHttpClient

/**
 * MangaUpdates, logged in with the user name and password. The session token MangaUpdates answers
 * with is kept as the password and the user id as the user name, as J2K keeps them.
 *
 * Calls go out with [client], which brings the app's User-Agent as J2K's shared client does.
 */
@Suppress("TooManyFunctions") // The whole tracker contract of J2K's TrackService.
class MangaUpdates(
    credentials: TrackCredentials,
    client: OkHttpClient,
    baseUrl: String = MangaUpdatesApi.BASE_URL,
) : TrackService(TrackerIds.MANGA_UPDATES, credentials) {
    private val interceptor by lazy { MangaUpdatesInterceptor(initialToken = restoreSession()) }

    private val api by lazy { MangaUpdatesApi(interceptor = interceptor, client = client, baseUrl = baseUrl) }

    private val scores: List<String> =
        (0..MAX_SCORE).flatMap { whole ->
            when (whole) {
                0 -> listOf(NO_SCORE)
                MAX_SCORE -> listOf("$MAX_SCORE.0")
                else -> (0..MAX_TENTH).map { tenth -> "$whole.$tenth" }
            }
        }

    override val name: String = "MangaUpdates"

    override val supportsNovels: Boolean = true

    override val supportsMetadata: Boolean = true

    // A series is public on MangaUpdates, so its details and recommendations need no login.
    override val supportsAnonymousMetadata: Boolean = true

    override val supportsRecommendations: Boolean = true

    override val canRemoveFromService: Boolean = true

    override val statuses: List<Int> =
        listOf(READING_LIST, COMPLETE_LIST, ON_HOLD_LIST, UNFINISHED_LIST, WISH_LIST)

    override val completedStatus: Int = COMPLETE_LIST

    override val readingStatus: Int = READING_LIST

    override val planningStatus: Int = WISH_LIST

    override val onHoldStatus: Int = ON_HOLD_LIST

    override val droppedStatus: Int = UNFINISHED_LIST

    override fun statusLabel(status: Int): TrackStatusLabel? =
        when (status) {
            READING_LIST -> TrackStatusLabel.READING_LIST
            WISH_LIST -> TrackStatusLabel.WISH_LIST
            COMPLETE_LIST -> TrackStatusLabel.COMPLETE_LIST
            ON_HOLD_LIST -> TrackStatusLabel.ON_HOLD_LIST
            UNFINISHED_LIST -> TrackStatusLabel.UNFINISHED_LIST
            else -> null
        }

    override fun globalStatus(status: Int): TrackingStatus? =
        when (status) {
            READING_LIST -> TrackingStatus.READING
            COMPLETE_LIST -> TrackingStatus.COMPLETED
            ON_HOLD_LIST -> TrackingStatus.ON_HOLD
            UNFINISHED_LIST -> TrackingStatus.DROPPED
            WISH_LIST -> TrackingStatus.PLANNED
            else -> null
        }

    /** "-" for no score, then 1.0 to 9.9 by tenths, then 10.0. */
    override fun scoreList(): List<String> = scores

    override fun indexToScore(index: Int): Float = if (index == 0) 0f else scores[index].toFloat()

    override fun displayScore(track: Track): String = track.score.toString()

    /**
     * Adds [track] to the user's lists with no score. The caller has already started it from the
     * library with `withNewTrackInfo`, where J2K's `add` read the database itself, so a list id it
     * holds is kept; anything else falls back to J2K's default, the reading list.
     */
    override suspend fun add(track: Track): Track {
        val added =
            track.copy(
                score = DEFAULT_SCORE.toFloat(),
                status = if (track.status in statuses) track.status else DEFAULT_STATUS,
            )

        api.addSeriesToList(added)

        return added
    }

    override suspend fun update(
        track: Track,
        setToRead: Boolean,
    ): Track {
        val updated =
            updateTrackStatus(
                track = track,
                setToReadStatus = setToRead,
                setToComplete = true,
                mustReadToComplete = true,
            )

        api.updateSeriesListItem(updated)

        return updated
    }

    /**
     * Binds [track] to the user's list entry, taking the list, chapter and rating from MangaUpdates.
     * A series the user's lists don't hold (MangaUpdates refuses it with an HTTP error) is added, so
     * the caller starts the track with `withNewTrackInfo` first, as for [add].
     */
    override suspend fun bind(track: Track): Track {
        val (item, rating) =
            try {
                api.getSeriesListItem(track)
            } catch (_: TrackerException.Http) {
                return add(track)
            }

        val bound = item.copyTo(track).copy(score = rating?.rating ?: 0f)

        return update(bound)
    }

    override suspend fun search(query: String): List<TrackSearch> = search(query = query, novel = false)

    /** With [novel], MangaUpdates' Novel type only; otherwise everything but novels and drama CDs. */
    override suspend fun search(
        query: String,
        novel: Boolean,
    ): List<TrackSearch> = api.search(query = query, isNovel = novel).map { it.toTrackSearch(id) }

    override suspend fun metadata(track: Track): TrackWorkMetadata =
        MangaUpdatesMetadata.parse(api.getSeries(track.mediaId))

    /** The series the readers recommend, then the ones MangaUpdates finds by its categories. */
    override suspend fun recommendations(track: Track): List<TrackSearch> =
        TrackRecommendations.mangaUpdates(syncId = id, series = api.getSeries(track.mediaId))

    override suspend fun refresh(track: Track): Track {
        val (item, rating) = api.getSeriesListItem(track)
        val refreshed = item.copyTo(track)

        return rating?.copyTo(refreshed) ?: refreshed
    }

    override suspend fun removeFromService(track: Track): Boolean = api.removeSeriesFromList(track)

    /** Logs in and keeps the session; an answer without a session is [TrackerException.InvalidResponse]. */
    override suspend fun login(
        username: String,
        password: String,
    ) {
        val authenticated =
            api.authenticate(username = username, password = password)
                ?: throw TrackerException.InvalidResponse(id)

        saveCredentials(username = authenticated.uid.toString(), password = authenticated.sessionToken)
        interceptor.newAuth(authenticated.sessionToken)
    }

    /** Forgets the session, and stops signing calls with it right away. */
    override fun logout() {
        super.logout()
        interceptor.newAuth(null)
    }

    // The stored session token, or null when logged out.
    private fun restoreSession(): String? = password.ifBlank { null }

    companion object {
        const val READING_LIST = 0
        const val WISH_LIST = 1
        const val COMPLETE_LIST = 2
        const val UNFINISHED_LIST = 3
        const val ON_HOLD_LIST = 4

        const val DEFAULT_STATUS = READING_LIST
        const val DEFAULT_SCORE = 0

        private const val MAX_SCORE = 10
        private const val MAX_TENTH = 9
        private const val NO_SCORE = "-"
    }
}
