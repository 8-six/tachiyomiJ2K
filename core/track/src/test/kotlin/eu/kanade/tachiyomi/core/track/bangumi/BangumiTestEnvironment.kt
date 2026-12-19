package eu.kanade.tachiyomi.core.track.bangumi

import eu.kanade.tachiyomi.core.track.FakeTrackStore
import eu.kanade.tachiyomi.core.track.TrackCredentials
import eu.kanade.tachiyomi.core.track.TrackPreferenceKeys
import eu.kanade.tachiyomi.core.track.TrackTestClients
import eu.kanade.tachiyomi.core.track.TrackerIds
import eu.kanade.tachiyomi.core.track.metadata.MetadataOptions
import eu.kanade.tachiyomi.core.track.oauth.OAuthClient
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import mockwebserver3.RecordedRequest
import java.io.Closeable
import java.net.URLDecoder
import java.util.concurrent.TimeUnit

/** A [Bangumi] pointed at a [MockWebServer], with its store and helpers to read what it sent. */
class BangumiTestEnvironment(
    oauthClient: OAuthClient = OAuthClient(clientId = "test-client", clientSecret = "test-secret"),
    metadataOptions: () -> MetadataOptions = { MetadataOptions() },
) : Closeable {
    val server = MockWebServer().apply { start() }

    val store = FakeTrackStore()

    val credentials = TrackCredentials(store)

    val bangumi =
        Bangumi(
            credentials = credentials,
            client = TrackTestClients.client(),
            oauthClient = oauthClient,
            userAgent = USER_AGENT,
            apiUrl = server.url("/").toString(),
            oauthUrl = server.url("/oauth/access_token").toString(),
            metadataOptions = metadataOptions,
        )

    val storedToken: String
        get() = store.getString(TrackPreferenceKeys.token(TrackerIds.BANGUMI))

    /** Stores a login whose token is [createdAt] seconds old, as a finished login leaves it. */
    fun logIn(createdAt: Long = System.currentTimeMillis() / OAuth.MILLIS_PER_SECOND) {
        val oauth =
            OAuth(
                accessToken = FAKE_TOKEN,
                tokenType = "Bearer",
                createdAt = createdAt,
                expiresIn = TOKEN_LIFETIME_SECONDS,
                refreshToken = FAKE_REFRESH_TOKEN,
                userId = USER_ID,
            )

        credentials.saveCredentials(syncId = TrackerIds.BANGUMI, username = USERNAME, password = FAKE_TOKEN)
        credentials.saveToken(TrackerIds.BANGUMI, Json.encodeToString(OAuth.serializer(), oauth))
    }

    fun enqueueFixture(name: String) {
        enqueue(body = fixture(name))
    }

    fun enqueue(
        body: String,
        code: Int = HTTP_OK,
    ) {
        server.enqueue(
            MockResponse
                .Builder()
                .code(code)
                .addHeader(name = "Content-Type", value = "application/json")
                .body(body)
                .build(),
        )
    }

    fun takeRequest(): RecordedRequest = checkNotNull(server.takeRequest(REQUEST_WAIT_SECONDS, TimeUnit.SECONDS))

    override fun close() {
        server.close()
    }

    companion object {
        const val USER_AGENT = "Tachi/test (eu.kanade.tachiyomi) (Android) (https://example.invalid)"
        const val FAKE_TOKEN = "fake-token"
        const val FAKE_REFRESH_TOKEN = "fake-refresh-token"
        const val USERNAME = "tachi_tester"

        private const val USER_ID = 123_456L
        private const val TOKEN_LIFETIME_SECONDS = 604_800L
        private const val HTTP_OK = 200
        private const val REQUEST_WAIT_SECONDS = 5L

        fun fixture(name: String): String =
            checkNotNull(BangumiTestEnvironment::class.java.getResource("/trackers/bangumi/$name")).readText()

        fun RecordedRequest.bodyText(): String = body?.utf8().orEmpty()

        fun RecordedRequest.json(): JsonElement = Json.parseToJsonElement(bodyText())

        /** The fields of a form body, decoded. */
        fun RecordedRequest.form(): Map<String, String> =
            bodyText()
                .split('&')
                .filter { it.isNotEmpty() }
                .associate { pair ->
                    URLDecoder.decode(pair.substringBefore('='), Charsets.UTF_8) to
                        URLDecoder.decode(pair.substringAfter('='), Charsets.UTF_8)
                }
    }
}
