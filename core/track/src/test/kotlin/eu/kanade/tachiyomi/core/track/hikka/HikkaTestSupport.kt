package eu.kanade.tachiyomi.core.track.hikka

import eu.kanade.tachiyomi.core.track.FakeTrackStore
import eu.kanade.tachiyomi.core.track.TrackCredentials
import eu.kanade.tachiyomi.core.track.TrackJson
import eu.kanade.tachiyomi.core.track.TrackPreferenceKeys
import eu.kanade.tachiyomi.core.track.TrackTestClients
import eu.kanade.tachiyomi.core.track.TrackerIds
import eu.kanade.tachiyomi.core.track.hikka.dto.HKOAuth
import eu.kanade.tachiyomi.core.track.oauth.OAuthClient
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import mockwebserver3.RecordedRequest

/** Fixtures and a Hikka pointed at a MockWebServer. */
internal object HikkaTestSupport {
    const val FAKE_TOKEN = "fake-token"
    const val FAKE_SECRET = "test-secret"
    const val FAKE_CLIENT = "test-client"
    const val USERNAME = "tachi_reader"

    // 2100-01-01, far from expiring.
    const val FAR_EXPIRATION = 4_102_444_800L

    val oauthClient = OAuthClient(clientId = FAKE_CLIENT, clientSecret = FAKE_SECRET)

    fun fixture(name: String): String =
        checkNotNull(javaClass.getResource("/trackers/hikka/$name")) { "Missing fixture $name" }.readText()

    fun json(name: String): MockResponse =
        MockResponse
            .Builder()
            .addHeader(name = "Content-Type", value = "application/json")
            .body(fixture(name))
            .build()

    fun status(code: Int): MockResponse = MockResponse.Builder().code(code).build()

    /** A store logged in with a token that expires at [expiration], in epoch seconds. */
    fun loggedInStore(expiration: Long = FAR_EXPIRATION): FakeTrackStore {
        val store = FakeTrackStore()
        val oauth = HKOAuth(accessToken = FAKE_TOKEN, expiration = expiration, created = 0L)

        store.putString(key = TrackPreferenceKeys.username(TrackerIds.HIKKA), value = USERNAME)
        store.putString(key = TrackPreferenceKeys.password(TrackerIds.HIKKA), value = FAKE_TOKEN)
        store.putString(
            key = TrackPreferenceKeys.token(TrackerIds.HIKKA),
            value = TrackJson.encodeToString(HKOAuth.serializer(), oauth),
        )

        return store
    }

    fun storedOAuth(store: FakeTrackStore): HKOAuth =
        TrackJson.decodeFromString(HKOAuth.serializer(), TrackCredentials(store).token(TrackerIds.HIKKA))

    fun service(
        server: MockWebServer,
        store: FakeTrackStore = loggedInStore(),
        client: OAuthClient = oauthClient,
    ): Hikka =
        Hikka(
            credentials = TrackCredentials(store),
            client = TrackTestClients.client(),
            oauthClient = client,
            apiUrl = server.url("/"),
        )

    fun RecordedRequest.bodyJson(): String = checkNotNull(body).utf8()
}
