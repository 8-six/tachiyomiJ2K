package eu.kanade.tachiyomi.core.track.bangumi

import eu.kanade.tachiyomi.core.track.Track
import eu.kanade.tachiyomi.core.track.TrackerException
import eu.kanade.tachiyomi.core.track.TrackerIds
import eu.kanade.tachiyomi.core.track.bangumi.BangumiTestEnvironment.Companion.FAKE_TOKEN
import eu.kanade.tachiyomi.core.track.bangumi.BangumiTestEnvironment.Companion.USER_AGENT
import eu.kanade.tachiyomi.core.track.bangumi.BangumiTestEnvironment.Companion.fixture
import eu.kanade.tachiyomi.core.track.metadata.MetadataOptions
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.async
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject
import mockwebserver3.MockResponse
import mockwebserver3.SocketEffect
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows

class BangumiMetadataTest {
    private var titleStyle = MetadataOptions.TITLE_AUTO

    private val env = BangumiTestEnvironment(metadataOptions = { MetadataOptions(titleStyle = titleStyle) })

    private val bangumi = env.bangumi

    private val deathNote = Track(syncId = TrackerIds.BANGUMI, mediaId = 1872, title = "死亡笔记")

    @AfterEach
    fun tearDown() {
        env.close()
    }

    @Test
    fun `Bangumi gives metadata with a login and no recommendations, as in J2K`() =
        runTest {
            assertTrue(bangumi.supportsMetadata)
            assertFalse(bangumi.supportsAnonymousMetadata)
            assertFalse(bangumi.supportsRecommendations)
            assertEquals(emptyList<Any>(), bangumi.recommendations(deathNote))
            assertEquals(0, env.server.requestCount)
        }

    @Test
    fun `metadata reads the subject with the token`() =
        runTest {
            env.logIn()
            env.enqueueFixture("subject_death_note.json")

            val metadata = bangumi.metadata(deathNote)
            val request = env.takeRequest()

            assertEquals("GET", request.method)
            assertEquals("/v0/subjects/1872", request.url.encodedPath)
            assertEquals("Bearer $FAKE_TOKEN", request.headers["Authorization"])
            assertEquals(USER_AGENT, request.headers["User-Agent"])

            assertEquals(1872L, metadata.remoteId)
            assertEquals("死亡笔记", metadata.title)
            assertEquals("https://lain.bgm.tv/pic/cover/l/5e/2a/1872_Y8gRw.jpg", metadata.coverUrl)
            assertEquals(
                listOf(""""死神之笔记本"是死神用来杀人的工具。""", "名字被写在笔记本上的人类就会死亡。", "", "天才高中生夜神月捡到了死神琉克掉落的笔记本……")
                    .joinToString("\n"),
                metadata.description,
            )
            assertEquals("大場つぐみ", metadata.authors)
            assertEquals("小畑健", metadata.artists)
            // Most agreed on first, without the media type, blanks or repeats.
            assertEquals(listOf("推理", "小畑健", "大场鸫", "JUMP"), metadata.tags)
            assertEquals(listOf("DEATH NOTE"), metadata.alternativeTitles)
            // Bangumi says neither.
            assertNull(metadata.status)
            assertNull(metadata.seriesType)
        }

    @Test
    fun `the native title comes first when the user prefers native titles`() =
        runTest {
            env.logIn()
            titleStyle = MetadataOptions.TITLE_NATIVE
            env.enqueueFixture("subject_death_note.json")

            val metadata = bangumi.metadata(deathNote)

            assertEquals("DEATH NOTE", metadata.title)
            assertEquals(listOf("死亡笔记"), metadata.alternativeTitles)
        }

    @Test
    fun `a 401 is unauthorized`() =
        runTest {
            env.logIn()
            env.enqueue(body = """{"title":"Unauthorized"}""", code = 401)

            val error = assertThrows<TrackerException.Unauthorized> { bangumi.metadata(deathNote) }

            assertEquals(TrackerIds.BANGUMI, error.syncId)
            assertFalse(FAKE_TOKEN in error.message.orEmpty())
        }

    @Test
    fun `a subject Bangumi doesn't have is an HTTP 404`() =
        runTest {
            env.logIn()
            env.enqueue(body = """{"title":"Not Found","description":"resource can't be found"}""", code = 404)

            val error = assertThrows<TrackerException.Http> { bangumi.metadata(deathNote) }

            assertEquals(404, error.code)
        }

    @Test
    fun `a malformed subject is an invalid response`() =
        runTest {
            env.logIn()
            env.enqueueFixture("malformed.txt")

            assertThrows<TrackerException.InvalidResponse> { bangumi.metadata(deathNote) }
        }

    @Test
    fun `logged out, metadata is unauthorized before any request`() =
        runTest {
            assertThrows<TrackerException.Unauthorized> { bangumi.metadata(deathNote) }
            assertEquals(0, env.server.requestCount)
        }

    @Test
    fun `cancelling the coroutine cancels the request`() =
        runTest {
            env.logIn()
            env.server.enqueue(MockResponse.Builder().onResponseStart(SocketEffect.Stall).build())

            val metadata = async(start = CoroutineStart.UNDISPATCHED) { bangumi.metadata(deathNote) }

            env.takeRequest()
            metadata.cancel()

            assertThrows<CancellationException> { metadata.await() }
            assertTrue(metadata.isCancelled)
        }

    // J2K's TrackerMetadataTest, on a real subject.
    @Test
    fun `J2K's real subject`() {
        val metadata = BangumiMetadata.parse(subject("subject.json"))

        assertEquals(280_788L, metadata.remoteId)
        assertEquals("Schoolday 学院岛", metadata.title)
        assertEquals("kai", metadata.authors)
        assertNull(metadata.artists)
        assertEquals(listOf("香港", "中国"), metadata.tags)
        assertTrue(metadata.coverUrl.orEmpty().endsWith("280788_a58NH.jpg"))
        // The name and the Chinese name are the same, so there is no other title.
        assertNull(metadata.alternativeTitles)
        assertFalse(metadata.description.orEmpty().contains('\r'))
    }

    @Test
    fun `infobox values can be a list`() {
        val authors = """{"key":"作者","value":[{"v":"A"},{"v":"B"}]}"""
        val artists = """{"key":"作画","value":"C"}"""
        val metadata = BangumiMetadata.parse(json("""{"name":"N","infobox":[$authors,$artists]}"""))

        assertEquals("A, B", metadata.authors)
        assertEquals("C", metadata.artists)
        assertEquals("N", metadata.title)
    }

    @Test
    fun `the common cover stands in for a missing large one`() {
        val subject =
            Json
                .parseToJsonElement("""{"images":{"large":null,"common":"https://lain.bgm.tv/r/400/c.jpg"}}""")
                .jsonObject

        assertEquals("https://lain.bgm.tv/r/400/c.jpg", BangumiMetadata.parse(subject).coverUrl)
    }

    @Test
    fun `missing fields never crash the parser`() {
        val metadata = BangumiMetadata.parse(JsonObject(emptyMap()))

        assertNull(metadata.title)
        assertNull(metadata.tags)
        assertNull(metadata.authors)
        assertNull(metadata.coverUrl)
        assertNull(metadata.description)
    }

    private fun subject(name: String): JsonObject = json(fixture(name))

    private fun json(text: String): JsonObject = Json.parseToJsonElement(text).jsonObject
}
