package eu.kanade.tachiyomi.core.track.kavita

import eu.kanade.tachiyomi.core.track.EnhancedSourceSettings
import eu.kanade.tachiyomi.core.track.FakeTrackStore
import eu.kanade.tachiyomi.core.track.TrackCredentials
import eu.kanade.tachiyomi.core.track.TrackTestClients
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer

/** Fixtures, fake source settings and a Kavita pointed at MockWebServers. */
internal object KavitaTestSupport {
    const val FAKE_TOKEN = "fake-token"
    const val FAKE_API_KEY = "fake-api-key"
    const val USER_AGENT = "Tachiyomi Kavita v1.0-test"
    const val SERIES_ID = 12

    fun fixture(name: String): String =
        checkNotNull(javaClass.getResource("/trackers/kavita/$name")) { "Missing fixture $name" }.readText()

    fun json(name: String): MockResponse =
        MockResponse
            .Builder()
            .addHeader(name = "Content-Type", value = "application/json; charset=utf-8")
            .body(fixture(name))
            .build()

    fun status(code: Int): MockResponse = MockResponse.Builder().code(code).build()

    /** The API address of [server], as the source settings hold it. */
    fun apiUrl(server: MockWebServer): String = server.url("/api").toString()

    /** The work URL of the test series on [server], as the Kavita source names it. */
    fun seriesUrl(server: MockWebServer): String = "${apiUrl(server)}/Series/$SERIES_ID"

    /** Settings where instance n of the Kavita source points at the n-th of [servers]; null leaves one unset. */
    fun settings(vararg servers: MockWebServer?): FakeSourceSettings {
        val settings = FakeSourceSettings()

        servers.forEachIndexed { index, server ->
            if (server != null) {
                val sourceId = Kavita.sourceId(index + 1)

                settings.values[sourceId to Kavita.API_URL_KEY] = apiUrl(server)
                settings.values[sourceId to Kavita.API_KEY_KEY] = FAKE_API_KEY
            }
        }

        return settings
    }

    /** Enqueues what reading the test series takes: the series, its volumes and the last chapter read. */
    fun enqueueSeries(
        server: MockWebServer,
        series: String = "series.json",
    ) {
        server.enqueue(json(series))
        server.enqueue(json("volumes.json"))
        server.enqueue(json("latest_chapter.json"))
    }

    fun service(
        settings: EnhancedSourceSettings,
        store: FakeTrackStore = FakeTrackStore(),
    ): Kavita =
        Kavita(
            credentials = TrackCredentials(store),
            client = TrackTestClients.client(),
            userAgent = USER_AGENT,
            sourceSettings = settings,
        )

    /** Source settings in memory, by source id and key. */
    class FakeSourceSettings : EnhancedSourceSettings {
        val values: MutableMap<Pair<Long, String>, String> = mutableMapOf()

        override fun string(
            sourceId: Long,
            key: String,
        ): String? = values[sourceId to key]
    }
}
