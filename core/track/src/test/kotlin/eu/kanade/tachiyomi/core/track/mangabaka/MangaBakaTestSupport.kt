package eu.kanade.tachiyomi.core.track.mangabaka

import eu.kanade.tachiyomi.core.track.FakeTrackStore
import eu.kanade.tachiyomi.core.track.TrackCredentials
import eu.kanade.tachiyomi.core.track.TrackPreferenceKeys
import eu.kanade.tachiyomi.core.track.TrackTestClients
import eu.kanade.tachiyomi.core.track.TrackerIds
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset

/** Fixtures and a MangaBaka pointed at a MockWebServer, at a fixed time and in UTC. */
internal object MangaBakaTestSupport {
    const val FAKE_TOKEN = "fake-token"
    const val FAKE_REFRESH_TOKEN = "fake-refresh-token"
    const val USERNAME = "tachi_reader"

    /** When the token of `oauth_token.json` expires, in epoch seconds. */
    const val TOKEN_EXPIRES_AT = 1_781_616_000L

    val USER_AGENT = MangaBaka.userAgent(versionName = "1.0-test", applicationId = "eu.kanade.tachiyomi")

    /** An hour before the stored token expires. */
    val clock: Clock = Clock.fixed(Instant.ofEpochSecond(TOKEN_EXPIRES_AT - 3600L), ZoneOffset.UTC)

    /** When the stored token has expired. */
    val expiredClock: Clock = Clock.fixed(Instant.ofEpochSecond(TOKEN_EXPIRES_AT), ZoneOffset.UTC)

    fun fixture(name: String): String =
        checkNotNull(javaClass.getResource("/trackers/mangabaka/$name")) { "Missing fixture $name" }.readText()

    fun json(name: String): MockResponse =
        MockResponse
            .Builder()
            .addHeader(name = "Content-Type", value = "application/json; charset=utf-8")
            .body(fixture(name))
            .build()

    fun status(code: Int): MockResponse = MockResponse.Builder().code(code).build()

    /** A store logged in with the token of `oauth_token.json` and, when given, a score type. */
    fun loggedInStore(scoreType: String? = null): FakeTrackStore {
        val store = FakeTrackStore()

        store.putString(key = TrackPreferenceKeys.username(TrackerIds.MANGABAKA), value = USERNAME)
        store.putString(key = TrackPreferenceKeys.password(TrackerIds.MANGABAKA), value = FAKE_TOKEN)
        store.putString(key = TrackPreferenceKeys.token(TrackerIds.MANGABAKA), value = fixture("oauth_token.json"))

        if (scoreType != null) {
            store.putString(key = MangaBaka.SCORE_TYPE_KEY, value = scoreType)
        }

        return store
    }

    fun service(
        server: MockWebServer,
        store: FakeTrackStore = loggedInStore(),
        clock: Clock = this.clock,
        zone: ZoneId = ZoneOffset.UTC,
    ): MangaBaka =
        MangaBaka(
            credentials = TrackCredentials(store),
            client = TrackTestClients.client(),
            userAgent = USER_AGENT,
            endpoints =
                MangaBakaEndpoints(
                    apiUrl = server.url("/").toString(),
                    oauthUrl = server.url("/auth/oauth2").toString(),
                ),
            clock = clock,
            zone = zone,
        )

    /** The start of [day] in UTC, as the tests' MangaBaka reads dates. */
    fun epochMillis(day: String): Long =
        LocalDate
            .parse(day)
            .atStartOfDay(ZoneOffset.UTC)
            .toInstant()
            .toEpochMilli()
}
