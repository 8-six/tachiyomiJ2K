@file:Suppress("TooManyFunctions") // J2K's whole tracker contract plus AniList's login and score type.

package eu.kanade.tachiyomi.core.track.anilist

import eu.kanade.tachiyomi.core.track.Track
import eu.kanade.tachiyomi.core.track.TrackCredentials
import eu.kanade.tachiyomi.core.track.TrackPreferenceKeys
import eu.kanade.tachiyomi.core.track.TrackRecommendations
import eu.kanade.tachiyomi.core.track.TrackRelation
import eu.kanade.tachiyomi.core.track.TrackRelations
import eu.kanade.tachiyomi.core.track.TrackSearch
import eu.kanade.tachiyomi.core.track.TrackService
import eu.kanade.tachiyomi.core.track.TrackStatusLabel
import eu.kanade.tachiyomi.core.track.TrackerException
import eu.kanade.tachiyomi.core.track.TrackerIds
import eu.kanade.tachiyomi.core.track.metadata.MetadataOptions
import eu.kanade.tachiyomi.core.track.metadata.TrackWorkMetadata
import eu.kanade.tachiyomi.core.track.oauth.OAuthRedirect
import eu.kanade.tachiyomi.core.track.oauth.OAuthRequest
import eu.kanade.tachiyomi.core.track.oauth.OAuthTracker
import eu.kanade.tachiyomi.domain.library.TrackingStatus
import okhttp3.OkHttpClient
import java.io.IOException
import java.time.Clock
import java.time.ZoneId
import java.util.concurrent.TimeUnit

/**
 * AniList, as J2K's `Anilist`. The login is OAuth's implicit grant with J2K's public client id; the
 * user name stored is the AniList user id and the password the access token. [apiUrl] and [authUrl]
 * are AniList's own by default; [clock] dates the token and [zone] converts reading dates.
 * [metadataOptions] gives the user's current choices for [metadata], which J2K read from its preferences.
 */
@Suppress("LongParameterList") // The endpoints, clock and zone are test seams; the options come from the app.
class Anilist(
    credentials: TrackCredentials,
    client: OkHttpClient,
    apiUrl: String = AnilistApi.API_URL,
    private val authUrl: String = AnilistApi.BASE_URL,
    private val clock: Clock = Clock.systemUTC(),
    zone: ZoneId = ZoneId.systemDefault(),
    private val metadataOptions: () -> MetadataOptions = { MetadataOptions() },
) : TrackService(TrackerIds.ANILIST, credentials),
    OAuthTracker {
    private val interceptor = AnilistInterceptor(credentials = credentials, clock = clock)

    private val api = AnilistApi(client = client, interceptor = interceptor, apiUrl = apiUrl, zone = zone)

    override val name: String = "AniList"

    override val supportsReadingDates: Boolean = true

    override val supportsPrivateTracking: Boolean = true

    override val supportsNovels: Boolean = true

    override val canRemoveFromService: Boolean = true

    override val supportsMetadata: Boolean = true

    override val supportsAnonymousMetadata: Boolean = true

    override val supportsRecommendations: Boolean = true

    override val supportsRelations: Boolean = true

    override val statuses: List<Int> = listOf(READING, PLAN_TO_READ, COMPLETED, REREADING, PAUSED, DROPPED)

    override val completedStatus: Int = COMPLETED

    override val readingStatus: Int = READING

    override val planningStatus: Int = PLAN_TO_READ

    override val onHoldStatus: Int = PAUSED

    override val droppedStatus: Int = DROPPED

    override val rereadingStatus: Int = REREADING

    override val redirectUri: String = REDIRECT_URI

    /** The user's score format on AniList, one of the `POINT_` constants, read at login. */
    val scoreType: String
        get() = credentials.setting(key = TrackPreferenceKeys.ANILIST_SCORE_TYPE, defaultValue = POINT_10)

    override fun statusLabel(status: Int): TrackStatusLabel? =
        when (status) {
            READING -> TrackStatusLabel.READING
            PLAN_TO_READ -> TrackStatusLabel.PLAN_TO_READ
            COMPLETED -> TrackStatusLabel.COMPLETED
            PAUSED -> TrackStatusLabel.PAUSED
            DROPPED -> TrackStatusLabel.DROPPED
            REREADING -> TrackStatusLabel.REREADING
            else -> null
        }

    override fun globalStatus(status: Int): TrackingStatus? =
        when (status) {
            READING -> TrackingStatus.READING
            PLAN_TO_READ -> TrackingStatus.PLANNED
            COMPLETED -> TrackingStatus.COMPLETED
            PAUSED -> TrackingStatus.ON_HOLD
            DROPPED -> TrackingStatus.DROPPED
            REREADING -> TrackingStatus.REREADING
            else -> null
        }

    override fun scoreList(): List<String> =
        when (scoreType) {
            POINT_10 -> (0..TEN_POINTS).map(Int::toString)
            POINT_100 -> (0..HUNDRED_POINTS).map(Int::toString)
            POINT_5 -> (0..FIVE_STARS).map { "$it ★" }
            POINT_3 -> listOf("-", "😦", "😐", "😊")
            POINT_10_DECIMAL -> (0..HUNDRED_POINTS).map { (it / DECIMAL_DIVISOR).toString() }
            else -> unknownScoreType()
        }

    override fun indexToScore(index: Int): Float =
        when (scoreType) {
            POINT_10 -> index * POINT_10_STEP
            POINT_100 -> index.toFloat()
            POINT_5 -> if (index == 0) 0f else index * POINT_5_STEP - POINT_5_OFFSET
            POINT_3 -> if (index == 0) 0f else index * POINT_3_STEP + POINT_3_OFFSET
            POINT_10_DECIMAL -> index.toFloat()
            else -> unknownScoreType()
        }

    override fun get10PointScore(score: Float): Float = score / POINT_10_STEP

    override fun displayScore(track: Track): String {
        val score = track.score

        return when (scoreType) {
            POINT_5 -> {
                if (score == 0f) "0 ★" else "${((score + POINT_5_OFFSET) / POINT_5_STEP).toInt()} ★"
            }

            POINT_3 -> {
                when {
                    score == 0f -> "0"
                    score <= SAD_MAX -> "😦"
                    score <= NEUTRAL_MAX -> "😐"
                    else -> "😊"
                }
            }

            POINT_10 -> {
                (score.toInt() / TEN_POINTS).toString()
            }

            POINT_100 -> {
                score.toInt().toString()
            }

            POINT_10_DECIMAL -> {
                (score / POINT_10_STEP).toString()
            }

            else -> {
                unknownScoreType()
            }
        }
    }

    /**
     * Adds [track] to the user's list with J2K's default score, and J2K's default status unless the
     * track already has an AniList status. The caller starts the track from the library first, with
     * [eu.kanade.tachiyomi.core.track.withNewTrackInfo], as J2K's `updateNewTrackInfo` did here.
     */
    override suspend fun add(track: Track): Track {
        val status = if (track.status in statuses) track.status else DEFAULT_STATUS

        return api.addLibManga(track.copy(score = DEFAULT_SCORE, status = status))
    }

    /** Saves [track]; finishing a reread counts one more reread on AniList, as its own reread button does. */
    override suspend fun update(
        track: Track,
        setToRead: Boolean,
    ): Track {
        val isRereading = track.status == REREADING
        val moved =
            updateTrackStatus(
                track = track,
                setToReadStatus = setToRead,
                setToComplete = true,
                mustReadToComplete = true,
            )
        val listed =
            if (moved.libraryId == null || moved.libraryId == 0L) {
                val libManga = api.findLibManga(track = moved, userId = userId()) ?: throw TrackerException.NotFound(id)

                moved.copy(libraryId = libManga.libraryId)
            } else {
                moved
            }

        val updated = api.updateLibraryManga(listed)
        val listId = listed.libraryId

        if (isRereading && updated.status == COMPLETED && listId != null) {
            countReread(listId)
        }

        return updated
    }

    override suspend fun bind(track: Track): Track {
        val remoteTrack = api.findLibManga(track = track, userId = userId())

        return if (remoteTrack != null) {
            update(track.withPersonalFrom(remoteTrack).copy(libraryId = remoteTrack.libraryId))
        } else {
            add(track)
        }
    }

    override suspend fun removeFromService(track: Track): Boolean = api.remove(track)

    override suspend fun search(query: String): List<TrackSearch> = api.search(query)

    override suspend fun search(
        query: String,
        novel: Boolean,
    ): List<TrackSearch> = api.search(search = query, novel = novel)

    /** AniList's details of [track]'s manga. Works without a login. */
    override suspend fun metadata(track: Track): TrackWorkMetadata =
        AniListMetadata.parse(media = api.getMediaDetails(track.mediaId), options = metadataOptions())

    override suspend fun recommendations(track: Track): List<TrackSearch> =
        TrackRecommendations.anilist(syncId = id, response = api.getRecommendations(track.mediaId))

    override suspend fun relations(track: Track): List<TrackRelation> =
        TrackRelations.anilist(syncId = id, response = api.getRelations(track.mediaId))

    override suspend fun refresh(track: Track): Track {
        val remoteTrack = api.findLibManga(track = track, userId = userId()) ?: throw TrackerException.NotFound(id)

        return track
            .withPersonalFrom(remoteTrack)
            .copy(title = remoteTrack.title, totalChapters = remoteTrack.totalChapters)
    }

    /** Logs in with an access token passed as [password], as J2K's settings do. */
    override suspend fun login(
        username: String,
        password: String,
    ) {
        login(token = password)
    }

    /**
     * Logs in with the access [token]: stores it, then the user id and score format. Any failure
     * logs out again before it is rethrown.
     */
    suspend fun login(
        token: String,
        expiresInSeconds: Long = DEFAULT_TOKEN_LIFETIME_SECONDS,
    ) {
        var isLoggedIn = false

        try {
            val lifetime = TimeUnit.SECONDS.toMillis(expiresInSeconds)

            interceptor.setAuth(
                AnilistOAuth(
                    accessToken = token,
                    tokenType = "Bearer",
                    expires = clock.millis() + lifetime,
                    expiresIn = lifetime,
                ),
            )

            val (userId, scoreType) = api.getCurrentUser()

            credentials.saveSetting(key = TrackPreferenceKeys.ANILIST_SCORE_TYPE, value = scoreType)
            saveCredentials(username = userId.toString(), password = token)
            isLoggedIn = true
        } finally {
            if (!isLoggedIn) {
                logout()
            }
        }
    }

    /** Reads the user's score format again, after they changed it on AniList (J2K's `updatingScoring`). */
    suspend fun updateScoreType() {
        val (_, scoreType) = api.getCurrentUser()

        credentials.saveSetting(key = TrackPreferenceKeys.ANILIST_SCORE_TYPE, value = scoreType)
    }

    override fun authorizationUrl(request: OAuthRequest): String =
        AnilistApi.authUrl(state = request.state, baseUrl = authUrl).toString()

    /** Reads the token from the redirect's fragment, as AniList's implicit grant sends it, and logs in with it. */
    override suspend fun completeLogin(
        redirect: String,
        request: OAuthRequest,
    ) {
        val params =
            OAuthRedirect.parse(syncId = id, redirect = redirect, redirectUri = redirectUri, request = request)
        val token = params["access_token"]

        if (token.isNullOrEmpty()) {
            throw TrackerException.OAuthFailed(syncId = id, reason = "no access token")
        }

        val expiresIn = params["expires_in"]?.toLongOrNull()?.takeIf { it > 0 } ?: DEFAULT_TOKEN_LIFETIME_SECONDS

        login(token = token, expiresInSeconds = expiresIn)
    }

    override fun logout() {
        super.logout()
        interceptor.setAuth(null)
    }

    // The stored AniList user id; without one the user isn't logged in.
    private fun userId(): Int = username.toIntOrNull() ?: throw TrackerException.Unauthorized(id)

    private suspend fun countReread(listId: Long) {
        try {
            api.incrementRepeat(listId)
        } catch (_: IOException) {
            // The entry itself is saved; a reread that wasn't counted is not worth failing the update, as in J2K.
        }
    }

    private fun unknownScoreType(): Nothing = error("Unknown score type")

    companion object {
        const val READING = 1
        const val COMPLETED = 2
        const val PAUSED = 3
        const val DROPPED = 4
        const val PLAN_TO_READ = 5
        const val REREADING = 6

        const val DEFAULT_STATUS = READING
        const val DEFAULT_SCORE = 0f

        const val POINT_100 = "POINT_100"
        const val POINT_10 = "POINT_10"
        const val POINT_10_DECIMAL = "POINT_10_DECIMAL"
        const val POINT_5 = "POINT_5"
        const val POINT_3 = "POINT_3"

        const val REDIRECT_URI = "tachiyomij2k://anilist-auth"

        // AniList's implicit-grant tokens last a year, which J2K assumes for every token.
        private val DEFAULT_TOKEN_LIFETIME_SECONDS = TimeUnit.DAYS.toSeconds(365)

        private const val TEN_POINTS = 10
        private const val HUNDRED_POINTS = 100
        private const val FIVE_STARS = 5
        private const val DECIMAL_DIVISOR = 10f
        private const val POINT_10_STEP = 10f
        private const val POINT_5_STEP = 20f
        private const val POINT_5_OFFSET = 10f
        private const val POINT_3_STEP = 25f
        private const val POINT_3_OFFSET = 10f
        private const val SAD_MAX = 35
        private const val NEUTRAL_MAX = 60
    }
}
