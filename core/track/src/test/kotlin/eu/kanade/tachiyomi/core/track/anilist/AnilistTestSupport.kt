package eu.kanade.tachiyomi.core.track.anilist

import eu.kanade.tachiyomi.core.track.FakeTrackStore
import eu.kanade.tachiyomi.core.track.TrackCredentials
import eu.kanade.tachiyomi.core.track.TrackJson
import eu.kanade.tachiyomi.core.track.TrackPreferenceKeys
import eu.kanade.tachiyomi.core.track.TrackTestClients
import eu.kanade.tachiyomi.core.track.TrackerIds
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import mockwebserver3.RecordedRequest
import java.io.IOException
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.util.concurrent.TimeUnit

/** The fixtures of the AniList tests and a service pointed at their MockWebServer. */
internal object AnilistTestSupport {
    const val FAKE_TOKEN = "fake-token"

    const val USER_ID = "4242"

    val now: Instant = Instant.parse("2026-12-16T10:00:00Z")

    val clock: Clock = Clock.fixed(now, ZoneOffset.UTC)

    fun fixture(name: String): String = checkNotNull(javaClass.getResource("/trackers/anilist/$name")).readText()

    fun json(name: String): MockResponse =
        MockResponse
            .Builder()
            .addHeader(name = "Content-Type", value = "application/json; charset=utf-8")
            .body(fixture(name))
            .build()

    fun status(code: Int): MockResponse = MockResponse.Builder().code(code).build()

    /** A service talking to [server], logged in when [store] holds a login. */
    fun service(
        server: MockWebServer,
        store: FakeTrackStore,
        clock: Clock = this.clock,
    ): Anilist =
        Anilist(
            credentials = TrackCredentials(store),
            client = TrackTestClients.client(),
            apiUrl = server.url("/").toString(),
            authUrl = "https://anilist.co/api/v2/",
            clock = clock,
            zone = ZoneOffset.UTC,
        )

    /** Stores a login as J2K leaves it: user id, token as password and the token JSON. */
    fun logIn(
        store: FakeTrackStore,
        expires: Long = now.toEpochMilli() + TimeUnit.DAYS.toMillis(30),
    ) {
        val oauth = AnilistOAuth(accessToken = FAKE_TOKEN, tokenType = "Bearer", expires = expires, expiresIn = 0)

        store.putString(key = TrackPreferenceKeys.username(TrackerIds.ANILIST), value = USER_ID)
        store.putString(key = TrackPreferenceKeys.password(TrackerIds.ANILIST), value = FAKE_TOKEN)
        store.putString(key = TrackPreferenceKeys.token(TrackerIds.ANILIST), value = TrackJson.encodeToString(oauth))
    }

    fun body(request: RecordedRequest): JsonObject =
        TrackJson.parseToJsonElement(checkNotNull(request.body).utf8()).jsonObject

    fun query(request: RecordedRequest): String = checkNotNull(body(request)["query"]).jsonPrimitive.content

    fun variables(request: RecordedRequest): JsonObject = checkNotNull(body(request)["variables"]).jsonObject

    fun epochMillis(
        year: Int,
        month: Int,
        day: Int,
    ): Long =
        LocalDate
            .of(year, month, day)
            .atStartOfDay(ZoneOffset.UTC)
            .toInstant()
            .toEpochMilli()

    /** The [IOException] that [block] fails with. */
    suspend fun ioFailure(block: suspend () -> Unit): IOException {
        try {
            block()
        } catch (error: IOException) {
            return error
        }

        throw AssertionError("Expected an IOException")
    }
}
