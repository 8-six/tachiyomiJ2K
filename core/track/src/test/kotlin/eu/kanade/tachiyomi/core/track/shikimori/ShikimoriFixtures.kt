package eu.kanade.tachiyomi.core.track.shikimori

import eu.kanade.tachiyomi.core.track.FakeTrackStore
import eu.kanade.tachiyomi.core.track.TrackCredentials
import eu.kanade.tachiyomi.core.track.TrackPreferenceKeys
import eu.kanade.tachiyomi.core.track.TrackTestClients
import eu.kanade.tachiyomi.core.track.TrackerIds
import eu.kanade.tachiyomi.core.track.oauth.OAuthClient
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import mockwebserver3.RecordedRequest
import okhttp3.OkHttpClient
import org.junit.jupiter.api.Assertions.assertInstanceOf
import java.util.concurrent.TimeUnit

/** Fixtures, a logged-in store and a service pointed at a MockWebServer, for the Shikimori tests. */
internal object ShikimoriFixtures {
    const val TOKEN = "fake-token"
    const val REFRESH_TOKEN = "fake-refresh-token"
    const val REFRESHED_TOKEN = "fake-token-refreshed"
    const val USER_ID = "123456"

    /** A minute after the `created_at` of `oauth_token.json`. */
    const val NOW_MILLIS = 1_765_843_260_000L

    /** Two days after [NOW_MILLIS], when the token of `oauth_token.json` has expired. */
    const val LATER_MILLIS = NOW_MILLIS + 2 * 24 * 60 * 60 * 1000L

    private const val TAKE_TIMEOUT_SECONDS = 5L

    val oauthClient: OAuthClient = OAuthClient(clientId = "test-client", clientSecret = "test-secret")

    fun read(name: String): String = checkNotNull(javaClass.getResource("/trackers/shikimori/$name")).readText()

    fun json(name: String): MockResponse =
        MockResponse
            .Builder()
            .addHeader(name = "Content-Type", value = "application/json; charset=utf-8")
            .body(read(name))
            .build()

    fun code(code: Int): MockResponse = MockResponse.Builder().code(code).build()

    fun logIn(store: FakeTrackStore) {
        store.values[TrackPreferenceKeys.username(TrackerIds.SHIKIMORI)] = USER_ID
        store.values[TrackPreferenceKeys.password(TrackerIds.SHIKIMORI)] = TOKEN
        store.values[TrackPreferenceKeys.token(TrackerIds.SHIKIMORI)] = read("oauth_token.json")
    }

    fun service(
        server: MockWebServer,
        store: FakeTrackStore,
        nowMillis: Long = NOW_MILLIS,
        oauthClient: OAuthClient = this.oauthClient,
        client: OkHttpClient = TrackTestClients.client(),
    ): Shikimori =
        Shikimori(
            credentials = TrackCredentials(store),
            client = client,
            oauthClient = oauthClient,
            baseUrl = server.url("/").toString(),
            clock = { nowMillis },
        )

    fun take(server: MockWebServer): RecordedRequest =
        checkNotNull(server.takeRequest(timeout = TAKE_TIMEOUT_SECONDS, unit = TimeUnit.SECONDS))

    fun RecordedRequest.bodyText(): String = checkNotNull(body).utf8()

    /** The exception [block] fails with, checked to be a [T]; a cancellation too, so tests can assert on it. */
    @Suppress("SuspendFunSwallowedCancellation") // Capturing every failure, cancellation included, is the point.
    suspend inline fun <reified T : Throwable> failureOf(crossinline block: suspend () -> Unit): T =
        assertInstanceOf(T::class.java, runCatching { block() }.exceptionOrNull())
}
