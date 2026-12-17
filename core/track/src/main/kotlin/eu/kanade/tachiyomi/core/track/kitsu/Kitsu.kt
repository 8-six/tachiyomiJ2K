package eu.kanade.tachiyomi.core.track.kitsu

import eu.kanade.tachiyomi.core.track.Track
import eu.kanade.tachiyomi.core.track.TrackCredentials
import eu.kanade.tachiyomi.core.track.TrackJson
import eu.kanade.tachiyomi.core.track.TrackSearch
import eu.kanade.tachiyomi.core.track.TrackService
import eu.kanade.tachiyomi.core.track.TrackStatusLabel
import eu.kanade.tachiyomi.core.track.TrackerIds
import eu.kanade.tachiyomi.core.track.metadata.MetadataOptions
import eu.kanade.tachiyomi.core.track.metadata.TrackWorkMetadata
import eu.kanade.tachiyomi.core.track.oauth.OAuthClient
import eu.kanade.tachiyomi.domain.library.TrackingStatus
import okhttp3.OkHttpClient
import java.text.DecimalFormat

/**
 * Kitsu, as J2K's `Kitsu`. It logs in with the user name or email and password (OAuth password grant);
 * the client credentials come in through [oauthClient], and the password slot keeps the Kitsu user id.
 *
 * As in J2K, a bound track's `mediaId` is the user's library entry on Kitsu, not the manga; `libraryId`
 * holds the same entry. [metadataOptions] gives the user's current choices for [metadata], which J2K read from
 * its preferences.
 */
@Suppress("TooManyFunctions") // The whole tracker contract of J2K's TrackService.
class Kitsu(
    credentials: TrackCredentials,
    client: OkHttpClient,
    oauthClient: OAuthClient,
    endpoints: KitsuEndpoints = KitsuEndpoints(),
    private val metadataOptions: () -> MetadataOptions = { MetadataOptions() },
) : TrackService(TrackerIds.KITSU, credentials) {
    override val name: String = "Kitsu"

    override val supportsReadingDates: Boolean = true

    override val supportsPrivateTracking: Boolean = true

    override val supportsNovels: Boolean = true

    override val canRemoveFromService: Boolean = true

    override val supportsMetadata: Boolean = true

    override val statuses: List<Int> = listOf(READING, PLAN_TO_READ, COMPLETED, ON_HOLD, DROPPED)

    override val completedStatus: Int = COMPLETED

    override val readingStatus: Int = READING

    override val planningStatus: Int = PLAN_TO_READ

    override val onHoldStatus: Int = ON_HOLD

    override val droppedStatus: Int = DROPPED

    private val interceptor: KitsuInterceptor by lazy {
        KitsuInterceptor(
            restoreToken = ::restoreToken,
            saveToken = ::saveToken,
            refreshTokenRequest = {
                KitsuApi.refreshTokenRequest(endpoints = endpoints, oauthClient = oauthClient, refreshToken = it)
            },
        )
    }

    private val api: KitsuApi by lazy {
        KitsuApi(client = client, interceptor = interceptor, oauthClient = oauthClient, endpoints = endpoints)
    }

    // J2K keeps the Kitsu user id in the password slot.
    private val userId: String
        get() = password

    override fun statusLabel(status: Int): TrackStatusLabel? =
        when (status) {
            READING -> TrackStatusLabel.CURRENTLY_READING
            PLAN_TO_READ -> TrackStatusLabel.WANT_TO_READ
            COMPLETED -> TrackStatusLabel.COMPLETED
            ON_HOLD -> TrackStatusLabel.ON_HOLD
            DROPPED -> TrackStatusLabel.DROPPED
            else -> null
        }

    override fun globalStatus(status: Int): TrackingStatus? =
        when (status) {
            READING -> TrackingStatus.READING
            PLAN_TO_READ -> TrackingStatus.PLANNED
            COMPLETED -> TrackingStatus.COMPLETED
            ON_HOLD -> TrackingStatus.ON_HOLD
            DROPPED -> TrackingStatus.DROPPED
            else -> null
        }

    /** "0" then 1 to 10 in half points. */
    override fun scoreList(): List<String> {
        val format = DecimalFormat(SCORE_PATTERN)

        return listOf("0") +
            IntRange(start = MIN_RATING, endInclusive = MAX_RATING).map { format.format(it / HALF_POINTS) }
    }

    override fun indexToScore(index: Int): Float = if (index > 0) (index + 1) / HALF_POINTS else 0f

    override fun displayScore(track: Track): String = DecimalFormat(SCORE_PATTERN).format(track.score)

    override suspend fun update(
        track: Track,
        setToRead: Boolean,
    ): Track =
        api.updateLibManga(
            updateTrackStatus(track = track, setToReadStatus = setToRead, setToComplete = true),
        )

    /**
     * Adds [track] to the user's list with J2K's default score, and J2K's default status unless the track
     * already has one of Kitsu's statuses. J2K starts the track from the library's history here; in this
     * port the caller does that first with [eu.kanade.tachiyomi.core.track.withNewTrackInfo].
     */
    override suspend fun add(track: Track): Track {
        val status = if (track.status in statuses) track.status else DEFAULT_STATUS

        return api.addLibManga(track.copy(score = DEFAULT_SCORE, status = status), userId)
    }

    override suspend fun bind(track: Track): Track {
        val remoteTrack = api.findLibManga(track, userId)

        return if (remoteTrack != null) {
            update(
                track
                    .withPersonalFrom(remoteTrack)
                    .copy(mediaId = remoteTrack.mediaId, libraryId = remoteTrack.libraryId),
            )
        } else {
            add(track)
        }
    }

    override suspend fun removeFromService(track: Track): Boolean = api.remove(track)

    override suspend fun search(query: String): List<TrackSearch> = api.search(query)

    override suspend fun search(
        query: String,
        novel: Boolean,
    ): List<TrackSearch> = api.search(query = query, novel = novel)

    /** Kitsu's details of the manga of [track]'s library entry. Needs the login, as in J2K. */
    override suspend fun metadata(track: Track): TrackWorkMetadata =
        KitsuMetadata.parse(response = api.getMangaDetails(track), options = metadataOptions())

    override suspend fun refresh(track: Track): Track {
        val remoteTrack = api.getLibManga(track)

        return track.withPersonalFrom(remoteTrack).copy(totalChapters = remoteTrack.totalChapters)
    }

    /** Logs in and keeps the user id; a login that fails part way logs out again, as J2K's login dialog does. */
    override suspend fun login(
        username: String,
        password: String,
    ) {
        var isLoggedIn = false

        try {
            val oauth = api.login(username = username, password = password)

            interceptor.newAuth(oauth)

            val userId = api.getCurrentUser()

            saveCredentials(username = username, password = userId)
            isLoggedIn = true
        } finally {
            if (!isLoggedIn) logout()
        }
    }

    override fun logout() {
        super.logout()
        interceptor.newAuth(null)
    }

    private fun saveToken(oauth: KitsuOAuth?) {
        credentials.saveToken(id, oauth?.let { TrackJson.encodeToString(KitsuOAuth.serializer(), it) }.orEmpty())
    }

    private fun restoreToken(): KitsuOAuth? =
        // A token that no longer decodes is no token, as in J2K; the user logs in again.
        try {
            credentials
                .token(id)
                .takeIf { it.isNotEmpty() }
                ?.let { TrackJson.decodeFromString(KitsuOAuth.serializer(), it) }
        } catch (_: IllegalArgumentException) {
            null
        }

    companion object {
        const val READING = 1
        const val COMPLETED = 2
        const val ON_HOLD = 3
        const val DROPPED = 4
        const val PLAN_TO_READ = 5

        const val DEFAULT_STATUS = READING
        const val DEFAULT_SCORE = 0f

        private const val SCORE_PATTERN = "0.#"
        private const val MIN_RATING = 2
        private const val MAX_RATING = 20
        private const val HALF_POINTS = 2f
    }
}
