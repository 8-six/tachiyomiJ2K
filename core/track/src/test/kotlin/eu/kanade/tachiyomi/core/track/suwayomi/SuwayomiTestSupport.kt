package eu.kanade.tachiyomi.core.track.suwayomi

import eu.kanade.tachiyomi.core.track.EnhancedSourceSettings
import eu.kanade.tachiyomi.core.track.FakeTrackStore
import eu.kanade.tachiyomi.core.track.TrackCredentials
import eu.kanade.tachiyomi.core.track.TrackTestClients
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer

/** Fixtures, fake Tachidesk source settings and a Suwayomi pointed at a MockWebServer. */
internal object SuwayomiTestSupport {
    const val LOGIN = "reader"
    const val FAKE_PASSWORD = "test-password"

    // Base64 of "reader:test-password", as Basic auth sends it.
    const val BASIC_AUTH = "Basic cmVhZGVyOnRlc3QtcGFzc3dvcmQ="

    // The first 8 bytes of MD5("tachidesk/en/1"), made positive, computed apart from the code under test.
    const val TACHIDESK_SOURCE_ID = 3_100_117_499_901_280_806L

    /** The Tachidesk source's settings in memory, recording which sources were asked for. */
    class FakeSourceSettings(
        values: Map<String, String> = emptyMap(),
    ) : EnhancedSourceSettings {
        val values: MutableMap<String, String> = values.toMutableMap()

        val askedSourceIds: MutableSet<Long> = mutableSetOf()

        override fun string(
            sourceId: Long,
            key: String,
        ): String? {
            askedSourceIds += sourceId

            return if (sourceId == TACHIDESK_SOURCE_ID) values[key] else null
        }
    }

    fun fixture(name: String): String =
        checkNotNull(javaClass.getResource("/trackers/suwayomi/$name")) { "Missing fixture $name" }.readText()

    fun json(name: String): MockResponse =
        MockResponse
            .Builder()
            .addHeader(name = "Content-Type", value = "application/json")
            .body(fixture(name))
            .build()

    fun status(code: Int): MockResponse = MockResponse.Builder().code(code).build()

    /** The server address as the Tachidesk source keeps it, without a trailing slash. */
    fun baseUrl(server: MockWebServer): String = server.url("/").toString().trimEnd('/')

    fun settings(
        server: MockWebServer,
        login: String = LOGIN,
        password: String = FAKE_PASSWORD,
    ): FakeSourceSettings =
        FakeSourceSettings(
            mapOf(
                TachideskApi.ADDRESS_TITLE to baseUrl(server),
                TachideskApi.LOGIN_TITLE to login,
                TachideskApi.PASSWORD_TITLE to password,
            ),
        )

    fun service(
        settings: EnhancedSourceSettings,
        store: FakeTrackStore = FakeTrackStore(),
    ): Suwayomi =
        Suwayomi(
            credentials = TrackCredentials(store),
            client = TrackTestClients.client(),
            sourceSettings = settings,
        )

    fun service(server: MockWebServer): Suwayomi = service(settings(server))
}
