package eu.kanade.tachiyomi.core.track.kavita

import eu.kanade.tachiyomi.core.track.EnhancedSourceSettings
import eu.kanade.tachiyomi.core.track.EnhancedTrackService
import eu.kanade.tachiyomi.core.track.Track
import eu.kanade.tachiyomi.core.track.TrackCredentials
import eu.kanade.tachiyomi.core.track.TrackSearch
import eu.kanade.tachiyomi.core.track.TrackService
import eu.kanade.tachiyomi.core.track.TrackStatusLabel
import eu.kanade.tachiyomi.core.track.TrackerIds
import eu.kanade.tachiyomi.domain.library.TrackingStatus
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import java.io.IOException
import java.security.MessageDigest

/**
 * Kavita (https://www.kavitareader.com), an enhanced tracker of the Kavita sources: it syncs the progress of a series
 * with the Kavita server the source reads it from. Each of the three Kavita source instances has its own server; the
 * API key in the source's settings ([sourceSettings]) is traded for a JWT of that server.
 *
 * Kavita servers are often on the local network, so [client] must not resolve names over DNS-over-HTTPS: J2K forced
 * the system DNS for this tracker, and the app passes a client that uses it. [userAgent] is the app's, as
 * [userAgent] in the companion builds it.
 */
@Suppress("TooManyFunctions") // The whole tracker contract of J2K's TrackService and EnhancedTrackService.
class Kavita(
    credentials: TrackCredentials,
    client: OkHttpClient,
    userAgent: String,
    private val sourceSettings: EnhancedSourceSettings,
) : TrackService(TrackerIds.KAVITA, credentials),
    EnhancedTrackService {
    private val interceptor = KavitaInterceptor(userAgent = userAgent, loadOAuth = ::loadOAuth)

    private val api = KavitaApi(client = client, interceptor = interceptor)

    override val name: String = "Kavita"

    override val statuses: List<Int> = listOf(UNREAD, READING, COMPLETED)

    override val completedStatus: Int = COMPLETED

    override val readingStatus: Int = READING

    override val planningStatus: Int = UNREAD

    override val acceptedSources: List<String> = listOf(SOURCE_CLASS_NAME)

    override fun statusLabel(status: Int): TrackStatusLabel? =
        when (status) {
            UNREAD -> TrackStatusLabel.UNREAD
            READING -> TrackStatusLabel.READING
            COMPLETED -> TrackStatusLabel.COMPLETED
            else -> null
        }

    override fun globalStatus(status: Int): TrackingStatus? =
        when (status) {
            UNREAD -> TrackingStatus.PLANNED
            READING -> TrackingStatus.READING
            COMPLETED -> TrackingStatus.COMPLETED
            else -> null
        }

    /** Kavita has no scores. */
    override fun scoreList(): List<String> = emptyList()

    override fun displayScore(track: Track): String = ""

    /**
     * Marks the series read up to [track]'s last chapter read. The caller applies
     * [eu.kanade.tachiyomi.core.track.withNewTrackInfo] first, as J2K's add did with `updateNewTrackInfo`; a status it
     * left unset becomes reading. Kavita works the status out from the pages read, and the answer has it.
     */
    override suspend fun add(track: Track): Track {
        val status = if (track.status in statuses) track.status else READING

        return sync(track.copy(status = status))
    }

    override suspend fun update(
        track: Track,
        setToRead: Boolean,
    ): Track = sync(updateTrackStatus(track = track, setToReadStatus = setToRead))

    /** The series is the source's own, so there is nothing to look up: [track] is bound as it is. */
    override suspend fun bind(track: Track): Track = track

    /** Kavita can't be searched: the source's work URL names the series, see [match]. J2K left it unimplemented. */
    override suspend fun search(query: String): List<TrackSearch> = emptyList()

    override suspend fun refresh(track: Track): Track {
        val remote = api.getTrackSearch(track.trackingUrl).track

        return track.withPersonalFrom(remote).copy(totalChapters = remote.totalChapters)
    }

    /** Turns the tracker on, as [loginNoop]: Kavita logs in with the sources' API keys, not with these. */
    override suspend fun login(
        username: String,
        password: String,
    ) {
        loginNoop()
    }

    // isLogged checks that credentials are saved: dummy, unused ones turn the tracker on.
    override fun loginNoop() {
        interceptor.reset()
        saveCredentials(username = DUMMY_USERNAME, password = DUMMY_PASSWORD)
    }

    override fun logout() {
        super.logout()
        interceptor.reset()
    }

    /** The series at [workUrl], or null when its server doesn't have it or can't be reached. */
    override suspend fun match(workUrl: String): TrackSearch? =
        try {
            api.getTrackSearch(workUrl)
        } catch (_: IOException) {
            null
        }

    // Kavita's answer has the progress, title and chapters; the ids and the rest stay the local track's.
    private suspend fun sync(track: Track): Track {
        val remote = api.updateProgress(track).track

        return track.withPersonalFrom(remote).copy(title = remote.title, totalChapters = remote.totalChapters)
    }

    // The JWT of each Kavita source instance that has a server address and an API key, fetched on [chain]. An
    // instance that is not set up, or whose server gives no token, is skipped.
    private fun loadOAuth(chain: Interceptor.Chain): OAuth {
        val authentications = mutableListOf<SourceAuth>()

        for (instance in 1..INSTANCE_COUNT) {
            val sourceId = sourceId(instance)
            val prefApiKey = sourceSettings.string(sourceId = sourceId, key = API_KEY_KEY)
            // The same form as the request URLs it is compared with.
            val apiUrl =
                sourceSettings.string(sourceId = sourceId, key = API_URL_KEY)?.toHttpUrlOrNull()?.run {
                    toString().removeSuffix("/")
                }

            if (apiUrl.isNullOrEmpty() || prefApiKey.isNullOrEmpty()) {
                // Source not configured: skip it.
                continue
            }

            val token = api.getNewToken(chain = chain, apiUrl = apiUrl, apiKey = prefApiKey)

            if (!token.isNullOrEmpty()) {
                authentications += SourceAuth(sourceId = instance, apiUrl = apiUrl, jwtToken = token)
            }
        }

        return OAuth(authentications)
    }

    companion object {
        const val UNREAD = 1
        const val READING = 2
        const val COMPLETED = 3

        /** The Kavita extension's source, which the three instances share. */
        const val SOURCE_CLASS_NAME = "eu.kanade.tachiyomi.extension.all.kavita.Kavita"

        /** The source settings with the server's API address and the user's API key. */
        const val API_URL_KEY = "APIURL"
        const val API_KEY_KEY = "APIKEY"

        private const val INSTANCE_COUNT = 3
        private const val DUMMY_USERNAME = "user"
        private const val DUMMY_PASSWORD = "pass"
        private const val ID_BYTES = 8
        private const val BITS_PER_BYTE = 8
        private const val BYTE_MASK = 0xffL

        /** J2K's User-Agent for Kavita, from the app's version name. */
        fun userAgent(versionName: String): String = "Tachiyomi Kavita v$versionName"

        /**
         * The source id of the Kavita instance [instance] (1 to 3), as the extension computes it: the first 8 bytes of
         * the MD5 of `kavita_<instance>/all/1` (version 1, hardcoded as in J2K), positive.
         */
        fun sourceId(instance: Int): Long {
            val bytes = MessageDigest.getInstance("MD5").digest("kavita_$instance/all/1".toByteArray())

            return (0 until ID_BYTES)
                .map { bytes[it].toLong() and BYTE_MASK shl BITS_PER_BYTE * (ID_BYTES - 1 - it) }
                .reduce(Long::or) and Long.MAX_VALUE
        }
    }
}
