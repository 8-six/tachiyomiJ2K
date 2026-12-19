package eu.kanade.tachiyomi.core.track.myanimelist

import eu.kanade.tachiyomi.core.track.FakeTrackStore
import eu.kanade.tachiyomi.core.track.TrackCredentials
import eu.kanade.tachiyomi.core.track.TrackJson
import eu.kanade.tachiyomi.core.track.TrackPreferenceKeys
import eu.kanade.tachiyomi.core.track.TrackTestClients
import eu.kanade.tachiyomi.core.track.TrackerIds
import mockwebserver3.Dispatcher
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import mockwebserver3.RecordedRequest
import java.time.LocalDate
import java.time.ZoneId

/** Fixtures and a MyAnimeList pointed at a MockWebServer. */
internal object MyAnimeListTestSupport {
    const val FAKE_TOKEN = "fake-token"
    const val FAKE_REFRESH_TOKEN = "fake-refresh-token"
    const val USERNAME = "tachi_reader"

    private const val HTTP_NOT_FOUND = 404
    private const val ONE_HOUR_SECONDS = 3600L

    fun fixture(name: String): String =
        checkNotNull(javaClass.getResource("/trackers/myanimelist/$name")) { "Missing fixture $name" }.readText()

    fun json(name: String): MockResponse =
        MockResponse
            .Builder()
            .addHeader(name = "Content-Type", value = "application/json; charset=utf-8")
            .body(fixture(name))
            .build()

    fun status(code: Int): MockResponse = MockResponse.Builder().code(code).build()

    /** Answers each request with the fixture [fixtureFor] names, for calls MyAnimeList makes in parallel. */
    @Suppress("MissingUseCall") // The server closes its dispatcher when it closes.
    fun MockWebServer.serve(fixtureFor: (RecordedRequest) -> String?) {
        dispatcher =
            object : Dispatcher() {
                override fun dispatch(request: RecordedRequest): MockResponse =
                    fixtureFor(request)?.let(::json) ?: status(HTTP_NOT_FOUND)
            }
    }

    /** Answers each request with the fixture of its path. */
    fun MockWebServer.serve(vararg routes: Pair<String, String>) {
        serve { request -> routes.firstOrNull { (path, _) -> path == request.url.encodedPath }?.second }
    }

    /** A store logged in with a token received at [createdAt] that lives [expiresIn] seconds. */
    fun loggedInStore(
        createdAt: Long = System.currentTimeMillis(),
        expiresIn: Long = ONE_HOUR_SECONDS,
    ): FakeTrackStore {
        val store = FakeTrackStore()
        val oauth =
            MyAnimeListOAuth(
                refreshToken = FAKE_REFRESH_TOKEN,
                accessToken = FAKE_TOKEN,
                tokenType = "Bearer",
                createdAt = createdAt,
                expiresIn = expiresIn,
            )

        store.putString(key = TrackPreferenceKeys.username(TrackerIds.MYANIMELIST), value = USERNAME)
        store.putString(key = TrackPreferenceKeys.password(TrackerIds.MYANIMELIST), value = FAKE_TOKEN)
        store
            .putString(key = TrackPreferenceKeys.token(TrackerIds.MYANIMELIST), value = TrackJson.encodeToString(oauth))

        return store
    }

    fun service(
        server: MockWebServer,
        store: FakeTrackStore = loggedInStore(),
    ): MyAnimeList =
        MyAnimeList(
            credentials = TrackCredentials(store),
            client = TrackTestClients.client(),
            apiUrl = server.url("/v2"),
            oauthUrl = server.url("/v1/oauth2"),
        )

    /** The start of [day] in the device's time zone, as MyAnimeList dates are read. */
    fun epochMillis(day: String): Long =
        LocalDate
            .parse(day)
            .atStartOfDay(ZoneId.systemDefault())
            .toInstant()
            .toEpochMilli()
}
