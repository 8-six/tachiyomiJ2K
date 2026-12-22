package eu.kanade.tachiyomi.core.track.mangabaka

import eu.kanade.tachiyomi.core.track.Track
import eu.kanade.tachiyomi.core.track.TrackCredentials
import eu.kanade.tachiyomi.core.track.TrackRelation
import eu.kanade.tachiyomi.core.track.TrackSearch
import eu.kanade.tachiyomi.core.track.TrackService
import eu.kanade.tachiyomi.core.track.TrackStatusLabel
import eu.kanade.tachiyomi.core.track.TrackerException
import eu.kanade.tachiyomi.core.track.TrackerIds
import eu.kanade.tachiyomi.core.track.metadata.TrackWorkMetadata
import eu.kanade.tachiyomi.core.track.metadata.TrackWorkMetadata.CoverCandidate
import eu.kanade.tachiyomi.core.track.oauth.OAuthRedirect
import eu.kanade.tachiyomi.core.track.oauth.OAuthRequest
import eu.kanade.tachiyomi.core.track.oauth.OAuthTracker
import eu.kanade.tachiyomi.domain.library.TrackingStatus
import okhttp3.OkHttpClient
import java.io.IOException
import java.time.Clock
import java.time.ZoneId

/**
 * MangaBaka, as J2K's `MangaBaka`, logged in with OAuth (authorization code with S256 PKCE) with J2K's
 * public client id. Scores go from 0 to 100 in the steps the user chose on MangaBaka, read at login.
 * Every request carries [userAgent]; [Companion.userAgent] builds J2K's. [endpoints] are MangaBaka's
 * own by default; [clock] dates the token and [zone] converts reading dates. [metadataOptions] gives the
 * user's current choices for [metadata], J2K's MangaBaka metadata preferences.
 */
@Suppress(
    "TooManyFunctions", // The whole tracker contract of J2K's TrackService plus the OAuth login.
    "LongParameterList", // What J2K took from the app (preferences, time, zone) is passed in, each on its own.
)
class MangaBaka(
    credentials: TrackCredentials,
    client: OkHttpClient,
    userAgent: String,
    endpoints: MangaBakaEndpoints = MangaBakaEndpoints(),
    clock: Clock = Clock.systemUTC(),
    zone: ZoneId = ZoneId.systemDefault(),
    private val metadataOptions: () -> MangaBakaMetadataOptions = { MangaBakaMetadataOptions() },
) : TrackService(TrackerIds.MANGABAKA, credentials),
    OAuthTracker {
    private val api =
        MangaBakaApi(
            client = client,
            credentials = credentials,
            userAgent = userAgent,
            endpoints = endpoints,
            clock = clock,
            zone = zone,
        )

    override val name: String = "MangaBaka"

    override val supportsReadingDates: Boolean = true

    override val supportsPrivateTracking: Boolean = true

    override val canRemoveFromService: Boolean = true

    override val supportsMetadata: Boolean = true

    // The series' details and similar series are public on MangaBaka.
    override val supportsAnonymousMetadata: Boolean = true

    override val supportsRecommendations: Boolean = true

    override val supportsRelations: Boolean = true

    override val statuses: List<Int> =
        listOf(CONSIDERING, PLAN_TO_READ, READING, COMPLETED, REREADING, PAUSED, DROPPED)

    override val completedStatus: Int = COMPLETED

    override val readingStatus: Int = READING

    override val planningStatus: Int = PLAN_TO_READ

    override val onHoldStatus: Int = PAUSED

    override val droppedStatus: Int = DROPPED

    override val rereadingStatus: Int = REREADING

    override val redirectUri: String = MangaBakaApi.REDIRECT_URI

    /** The score steps the user chose on MangaBaka, one of the `STEP_` constants, read at login. */
    val scoreType: String
        get() = credentials.setting(key = SCORE_TYPE_KEY, defaultValue = STEP_1)

    override fun statusLabel(status: Int): TrackStatusLabel? =
        when (status) {
            CONSIDERING -> TrackStatusLabel.CONSIDERING
            COMPLETED -> TrackStatusLabel.COMPLETED
            DROPPED -> TrackStatusLabel.DROPPED
            PAUSED -> TrackStatusLabel.PAUSED
            PLAN_TO_READ -> TrackStatusLabel.PLAN_TO_READ
            READING -> TrackStatusLabel.READING
            REREADING -> TrackStatusLabel.REREADING
            else -> null
        }

    /** J2K groups by the status name itself; considering, which the library has no group for, counts as planned. */
    override fun globalStatus(status: Int): TrackingStatus? =
        when (status) {
            CONSIDERING, PLAN_TO_READ -> TrackingStatus.PLANNED
            COMPLETED -> TrackingStatus.COMPLETED
            DROPPED -> TrackingStatus.DROPPED
            PAUSED -> TrackingStatus.ON_HOLD
            READING -> TrackingStatus.READING
            REREADING -> TrackingStatus.REREADING
            else -> null
        }

    /** The scores from 0 to 100 in the user's steps. */
    override fun scoreList(): List<String> = (MIN_SCORE..MAX_SCORE step scoreStep()).map(Int::toString)

    /** The score at [index] of [scoreList]: J2K stored the index itself, which is wrong for steps above 1. */
    override fun indexToScore(index: Int): Float = (index * scoreStep()).toFloat()

    /** Scores are out of 100. J2K counted them as out of 10 in its stats. */
    override fun get10PointScore(score: Float): Float = score / POINTS_PER_10_POINT_SCORE

    override fun displayScore(track: Track): String = track.score.toInt().toString()

    /**
     * Adds [track] to the user's library with a score of 0. The caller applies
     * [eu.kanade.tachiyomi.core.track.withNewTrackInfo] first, as J2K's add did with `updateNewTrackInfo`;
     * a status it left unset becomes reading.
     */
    override suspend fun add(track: Track): Track {
        val status = if (track.status in statuses) track.status else DEFAULT_STATUS

        return api.addLibManga(track.copy(status = status, score = DEFAULT_SCORE.toFloat()))
    }

    override suspend fun update(
        track: Track,
        setToRead: Boolean,
    ): Track {
        val moved = updateTrackStatus(track = track, setToReadStatus = setToRead, setToComplete = true)

        return api.updateLibManga(moved)
    }

    override suspend fun bind(track: Track): Track {
        val remote = api.findLibManga(track) ?: return add(track)

        return update(track.withPersonalFrom(remote).copy(title = remote.title))
    }

    /** Whether MangaBaka deleted [track] from the library; false on any failure, as in J2K. */
    override suspend fun removeFromService(track: Track): Boolean =
        try {
            api.deleteLibManga(track)
            true
        } catch (_: IOException) {
            false
        }

    /** Searches manga by title, or with `id:` the series of that id. */
    override suspend fun search(query: String): List<TrackSearch> {
        val id = if (query.startsWith(SEARCH_ID_PREFIX)) query.substringAfter(SEARCH_ID_PREFIX).toLongOrNull() else null

        return if (id != null) listOfNotNull(api.getMangaDetails(id)) else api.search(query)
    }

    /** The series MangaBaka finds similar to [track]'s, most similar first. Works without an account. */
    override suspend fun recommendations(track: Track): List<TrackSearch> = api.getSimilar(track.mediaId)

    override suspend fun relations(track: Track): List<TrackRelation> = api.getRelations(track.mediaId)

    /**
     * The details of [track]'s series, following [metadataOptions]. Works without an account;
     * [TrackerException.NotFound] when MangaBaka has no such series.
     */
    override suspend fun metadata(track: Track): TrackWorkMetadata {
        val item = api.getSeriesDetails(track.mediaId) ?: throw TrackerException.NotFound(id)

        return MangaBakaMetadataBuilder(api = api, options = metadataOptions()).build(item)
    }

    /** The series cover and every volume, season or other cover MangaBaka keeps for it. */
    override suspend fun covers(track: Track): List<CoverCandidate> {
        val item = api.getSeriesDetails(track.mediaId) ?: throw TrackerException.NotFound(id)
        val options = metadataOptions()
        val raw = item.cover.raw
        val series = raw?.url?.let { url -> CoverCandidate(url = url, width = raw.width, height = raw.height) }
        val extras =
            api
                .getSeriesImages(item.id)
                .filter { !options.isCoverSafeOnly || it.contentRating == null || it.contentRating == "safe" }
                .mapNotNull(::candidate)

        return listOfNotNull(series) + extras
    }

    private fun candidate(image: MangaBakaImage): CoverCandidate? {
        val file = image.raw
        val url = file?.url ?: return null

        return CoverCandidate(
            url = url,
            width = file.width,
            height = file.height,
            type = image.type,
            index = image.index,
            language = image.language,
            note = image.note,
        )
    }

    /** [track] with the user's library entry; [TrackerException.NotFound] when it isn't in the library. */
    override suspend fun refresh(track: Track): Track {
        val remote = api.findLibManga(track) ?: throw TrackerException.NotFound(id)

        return track.withPersonalFrom(remote).copy(title = remote.title)
    }

    /** MangaBaka logs in in the browser only: use [authorizationUrl] and [completeLogin]. */
    override suspend fun login(
        username: String,
        password: String,
    ): Unit = throw TrackerException.OAuthFailed(syncId = id, reason = "MangaBaka logs in in the browser")

    override fun authorizationUrl(request: OAuthRequest): String = api.authUrl(request)

    /**
     * Exchanges the code of [redirect] for a token, reads the user's name and score steps and saves
     * them; a failed login logs out, as in J2K.
     */
    override suspend fun completeLogin(
        redirect: String,
        request: OAuthRequest,
    ) {
        val params = OAuthRedirect.parse(syncId = id, redirect = redirect, redirectUri = redirectUri, request = request)
        val code =
            params["code"]?.takeIf { it.isNotEmpty() }
                ?: throw TrackerException.OAuthFailed(syncId = id, reason = "no code")
        var isLoggedIn = false

        try {
            val oauth = api.getAccessToken(code = code, codeVerifier = request.codeVerifier)

            api.setAuth(oauth)
            val user = api.getCurrentUser()
            val scoreType = SCORE_TYPES[user.ratingSteps] ?: throw TrackerException.InvalidResponse(id)

            credentials.saveSetting(key = SCORE_TYPE_KEY, value = scoreType)
            saveCredentials(username = user.displayName, password = oauth.accessToken)
            isLoggedIn = true
        } finally {
            // Also when cancelled: the token the interceptor already holds must not outlive a failed login.
            if (!isLoggedIn) {
                logout()
            }
        }
    }

    override fun logout() {
        super.logout()
        api.setAuth(null)
    }

    private fun scoreStep(): Int =
        SCORE_TYPES.entries.firstOrNull { it.value == scoreType }?.key ?: error("Unknown score type")

    companion object {
        const val READING = 1
        const val COMPLETED = 2
        const val PAUSED = 3
        const val DROPPED = 4
        const val PLAN_TO_READ = 5
        const val REREADING = 6
        const val CONSIDERING = 7

        const val DEFAULT_STATUS = READING
        const val DEFAULT_SCORE = 0

        const val STEP_1 = "STEP_1"
        const val STEP_5 = "STEP_5"
        const val STEP_10 = "STEP_10"
        const val STEP_20 = "STEP_20"
        const val STEP_25 = "STEP_25"

        /** J2K's preference key of the score steps, one of the `STEP_` constants. */
        const val SCORE_TYPE_KEY = "mangabaka_score_type"

        private const val MIN_SCORE = 0
        private const val MAX_SCORE = 100
        private const val POINTS_PER_10_POINT_SCORE = 10f

        private const val SEARCH_ID_PREFIX = "id:"

        // The score type of each step size MangaBaka's profile gives in `rating_steps`.
        @Suppress("MagicNumber") // The step sizes are what the STEP_ names say.
        private val SCORE_TYPES = mapOf(1 to STEP_1, 5 to STEP_5, 10 to STEP_10, 20 to STEP_20, 25 to STEP_25)

        /** J2K's User-Agent for [versionName] of the app [applicationId]. */
        fun userAgent(
            versionName: String,
            applicationId: String,
        ): String = "Tachiyomi J2K/$versionName ($applicationId) (Android) (https://github.com/8-six/tachiyomiJ2K)"
    }
}
