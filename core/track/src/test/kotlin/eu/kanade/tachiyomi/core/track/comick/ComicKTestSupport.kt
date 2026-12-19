package eu.kanade.tachiyomi.core.track.comick

import eu.kanade.tachiyomi.core.track.FakeTrackStore
import eu.kanade.tachiyomi.core.track.TrackCredentials
import eu.kanade.tachiyomi.core.track.TrackJson
import eu.kanade.tachiyomi.core.track.TrackPreferenceKeys
import eu.kanade.tachiyomi.core.track.TrackTestClients
import eu.kanade.tachiyomi.core.track.TrackerIds
import eu.kanade.tachiyomi.core.track.metadata.MetadataOptions
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer

/** Fixtures and a ComicK pointed at a MockWebServer. */
internal object ComicKTestSupport {
    const val FAKE_TOKEN = "fake-token"
    const val FAKE_REFRESH_TOKEN = "fake-refresh-token"
    const val USERNAME = "tachi_reader"
    const val USER_AGENT = "Tachiyomi J2K/1.0 (test)"

    private const val TOKEN_LIFETIME_SECONDS = 900L

    /** The HID of the series most tests use, and its id. */
    const val HID = "cjee7NwJ"

    val mediaId: Long = HID.asHidToLong()

    fun fixture(name: String): String =
        checkNotNull(javaClass.getResource("/trackers/comick/$name")) { "Missing fixture $name" }.readText()

    fun json(name: String): MockResponse =
        MockResponse
            .Builder()
            .addHeader(name = "Content-Type", value = "application/json; charset=utf-8")
            .body(fixture(name))
            .build()

    fun status(code: Int): MockResponse = MockResponse.Builder().code(code).build()

    /** A store logged in with a token received at [receivedAt] that lives 15 minutes. */
    fun loggedInStore(receivedAt: Long = System.currentTimeMillis()): FakeTrackStore {
        val store = FakeTrackStore()
        val oauth =
            ComickOAuth(
                accessToken = FAKE_TOKEN,
                tokenType = "Bearer",
                expiresIn = TOKEN_LIFETIME_SECONDS,
                refreshToken = FAKE_REFRESH_TOKEN,
                scope = ComicKApi.SCOPES,
                receivedAt = receivedAt,
            )

        store.putString(key = TrackPreferenceKeys.username(TrackerIds.COMICK), value = USERNAME)
        store.putString(key = TrackPreferenceKeys.password(TrackerIds.COMICK), value = FAKE_TOKEN)
        store.putString(key = TrackPreferenceKeys.token(TrackerIds.COMICK), value = TrackJson.encodeToString(oauth))

        return store
    }

    fun service(
        server: MockWebServer,
        store: FakeTrackStore = loggedInStore(),
        options: MetadataOptions = MetadataOptions(),
    ): ComicK =
        ComicK(
            credentials = TrackCredentials(store),
            client = TrackTestClients.client(),
            userAgent = USER_AGENT,
            oauthUrl = server.url("/api/auth/oauth2"),
            resourceUrl = server.url("/integrations/v1"),
            catalogUrl = server.url("/"),
            metadataOptions = { options },
        )

    /** The token stored in [store]. */
    fun storedToken(store: FakeTrackStore): ComickOAuth =
        TrackJson.decodeFromString(TrackCredentials(store).token(TrackerIds.COMICK))
}
