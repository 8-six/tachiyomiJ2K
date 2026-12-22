@file:Suppress("MissingUseCall") // MockWebServer owns the dispatcher and the response buffers.

package eu.kanade.tachiyomi.extension

import eu.kanade.tachiyomi.extension.ExtensionIndexDto.Store
import eu.kanade.tachiyomi.extension.ExtensionIndexDto.StoreContact
import eu.kanade.tachiyomi.extension.ExtensionIndexDto.StoreExtension
import eu.kanade.tachiyomi.extension.ExtensionIndexDto.StoreExtensionList
import eu.kanade.tachiyomi.extension.ExtensionIndexDto.StoreResources
import eu.kanade.tachiyomi.extension.ExtensionIndexDto.StoreSource
import eu.kanade.tachiyomi.network.HttpException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.encodeToByteArray
import kotlinx.serialization.protobuf.ProtoBuf
import mockwebserver3.Dispatcher
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import mockwebserver3.RecordedRequest
import okhttp3.OkHttpClient
import okio.Buffer
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test

@OptIn(ExperimentalSerializationApi::class, ExperimentalCoroutinesApi::class)
class ExtensionRepoClientTest {
    private val server = MockWebServer()
    private val routes = mutableMapOf<String, ByteArray>()
    private val requested = mutableListOf<String>()
    private val store = FakeStore()

    private lateinit var base: String

    @BeforeEach
    fun setUp() {
        server.dispatcher =
            object : Dispatcher() {
                override fun dispatch(request: RecordedRequest): MockResponse {
                    val path = request.url.encodedPath

                    synchronized(requested) { requested += path }

                    val body = routes[path] ?: return MockResponse.Builder().code(404).build()

                    return MockResponse.Builder().body(Buffer().write(body)).build()
                }
            }

        server.start()
        base = server.url("/").toString().removeSuffix("/")
    }

    @AfterEach
    fun tearDown() {
        server.close()
    }

    private fun client(maxBodyBytes: Long = 1024 * 1024) =
        ExtensionRepoClient(
            client = { OkHttpClient() },
            store = store,
            ioDispatcher = UnconfinedTestDispatcher(),
            maxBodyBytes = maxBodyBytes,
        )

    private fun storeIndex(pkg: String = "eu.kanade.tachiyomi.extension.en.demo"): ByteArray =
        ProtoBuf.encodeToByteArray(
            Store(
                name = "Demo repo",
                contact = StoreContact(website = "https://repo.example"),
                extensionList =
                    StoreExtensionList(
                        listOf(
                            StoreExtension(
                                name = "Tachiyomi: Demo",
                                packageName = pkg,
                                resources = StoreResources(apkUrl = "$base/demo.apk", iconUrl = "$base/demo.png"),
                                extensionLib = "1.6",
                                versionCode = 1,
                                versionName = "1.6.1",
                                sources = listOf(StoreSource(id = 1, name = "Demo", language = "en")),
                            ),
                        ),
                    ),
            ),
        )

    @Test
    fun `a protobuf index is fetched and its metadata saved`() =
        runTest {
            routes["/index.pb"] = storeIndex()
            store.repos += "$base/index.pb"

            val result = client().findExtensions()

            assertEquals(1, result.extensions.size)
            assertTrue(result.failures.isEmpty())
            assertEquals("Demo repo", store.metadata["$base/index.pb"]?.name)
        }

    @Test
    fun `a repo json pointer is followed and the stored address replaced`() =
        runTest {
            val meta = """{"name":"P","website":"https://p.example"}"""
            val pointer = """{"index_v2":"$base/index.pb","meta":$meta}"""

            routes["/repo.json"] = pointer.encodeToByteArray()
            routes["/index.pb"] = storeIndex()
            store.repos += "$base/repo.json"

            val result = client().findExtensions()

            assertEquals(1, result.extensions.size)
            assertEquals(listOf("$base/index.pb"), store.repos)
        }

    @Test
    fun `a bare base url is retried at repo json`() =
        runTest {
            routes["/repo.json"] = """{"index_v2":"$base/index.pb"}""".encodeToByteArray()
            routes["/index.pb"] = storeIndex()
            store.repos += base

            val result = client().findExtensions()

            assertEquals(1, result.extensions.size)
            assertEquals(listOf("$base/index.pb"), store.repos)
        }

    @Test
    fun `a failing repository is reported and does not stop the others`() =
        runTest {
            routes["/index.pb"] = storeIndex()
            store.repos += listOf("$base/missing.pb", "$base/index.pb")

            val result = client().findExtensions()

            assertEquals(1, result.extensions.size)
            assertEquals(listOf("$base/missing.pb"), result.failures.map { it.indexUrl })
        }

    @Test
    fun `two pointers that point at each other end with an error`() =
        runTest {
            routes["/a.json"] = """{"index_v2":"$base/b.json"}""".encodeToByteArray()
            routes["/b.json"] = """{"index_v2":"$base/a.json"}""".encodeToByteArray()
            store.repos += "$base/a.json"

            val result = client().findExtensions()

            assertTrue(result.extensions.isEmpty())
            assertEquals(1, result.failures.size)
        }

    @Test
    fun `a body above the limit is rejected`() =
        runTest {
            routes["/index.pb"] = storeIndex()
            store.repos += "$base/index.pb"

            val result = client(maxBodyBytes = 10).findExtensions()

            assertEquals(1, result.failures.size)
        }

    @Test
    fun `a legacy index is replaced by the repo json next to it`() =
        runTest {
            routes["/index.min.json"] = "[]".encodeToByteArray()
            routes["/repo.json"] = """{"index_v2":"$base/index.pb"}""".encodeToByteArray()
            routes["/index.pb"] = storeIndex()
            store.repos += "$base/index.min.json"

            val result = client().findExtensions()

            assertEquals(1, result.extensions.size)
            assertEquals(listOf("$base/index.pb"), store.repos)
        }

    @Test
    fun `a legacy index without a repo json stays as it is`() =
        runTest {
            routes["/index.min.json"] = "[]".encodeToByteArray()
            store.repos += "$base/index.min.json"

            val result = client().findExtensions()

            assertTrue(result.failures.isEmpty())
            assertEquals(listOf("$base/index.min.json"), store.repos)
        }

    @Test
    fun `a removed repo json or legacy index falls back to the store beside it`() =
        runTest {
            routes["/repo/index.pb"] = storeIndex()

            for (removed in listOf("repo.json", "index.min.json")) {
                store.repos.clear()
                store.repos += "$base/repo/$removed"

                val result = client().findExtensions()

                assertEquals(1, result.extensions.size, removed)
                assertEquals(listOf("$base/repo/index.pb"), store.repos, removed)
            }
        }

    @Test
    fun `a bare base url without a repo json is retried at the store`() =
        runTest {
            routes["/index.pb"] = storeIndex()
            store.repos += base

            val result = client().findExtensions()

            assertEquals(1, result.extensions.size)
            assertEquals(listOf("$base/index.pb"), store.repos)
        }

    @Test
    fun `without a store either the removed address is the one reported`() =
        runTest {
            store.repos += "$base/repo.json"

            val result = client().findExtensions()

            assertEquals(listOf("$base/repo.json"), result.failures.map { it.indexUrl })
            assertEquals(404, (result.failures.single().cause as HttpException).code)
        }

    @Test
    fun `validateRepo throws for an unreachable repository`() =
        runTest {
            val error =
                try {
                    client().validateRepo("$base/none.pb")
                    null
                } catch (e: HttpException) {
                    e
                }

            assertTrue(error is HttpException)
        }

    private class FakeStore : ExtensionRepoStore {
        val repos = mutableListOf<String>()
        val metadata = mutableMapOf<String, RepoMetadata>()

        override fun enabledRepos(): List<String> = repos.toList()

        override fun replaceRepo(
            oldUrl: String,
            newUrl: String,
        ) {
            val index = repos.indexOf(oldUrl)

            if (index >= 0) {
                repos[index] = newUrl
            }
        }

        override fun saveMetadata(
            indexUrl: String,
            metadata: RepoMetadata,
        ) {
            this.metadata[indexUrl] = metadata
        }
    }
}
