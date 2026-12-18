package eu.kanade.tachiyomi.updater

import mockwebserver3.MockResponse
import okio.Buffer

/** Release JSON from `src/test/resources/updater` and responses for MockWebServer. */
object UpdaterFixtures {
    fun fixture(name: String): String =
        checkNotNull(javaClass.getResource("/updater/$name")) { "Missing fixture $name" }.readText()

    fun json(name: String): MockResponse =
        MockResponse
            .Builder()
            .code(200)
            .addHeader(name = "Content-Type", value = "application/json")
            .body(fixture(name))
            .build()

    @Suppress("MissingUseCall") // The response owns the buffer; MockWebServer reads it later.
    fun bytes(content: ByteArray): MockResponse {
        val body = Buffer()

        body.write(content)

        return MockResponse
            .Builder()
            .code(200)
            .body(body)
            .build()
    }

    fun text(content: String): MockResponse =
        MockResponse
            .Builder()
            .code(200)
            .body(content)
            .build()

    fun status(code: Int): MockResponse = MockResponse.Builder().code(code).build()

    fun release(name: String): GithubRelease = UpdaterJson.decodeFromString(fixture(name))
}
