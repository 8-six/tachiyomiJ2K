package eu.kanade.tachiyomi.data.library.update

import android.app.Application
import android.content.Context
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.core.preferences.AndroidPreferenceStore
import eu.kanade.tachiyomi.core.preferences.PreferenceDefaults
import eu.kanade.tachiyomi.core.preferences.Preferences
import eu.kanade.tachiyomi.domain.library.update.LibraryUpdateNewChapters
import eu.kanade.tachiyomi.domain.library.update.LibraryUpdateWork
import eu.kanade.tachiyomi.network.NetworkHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import okhttp3.OkHttpClient
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import java.util.concurrent.TimeUnit

@RunWith(RobolectricTestRunner::class)
@Suppress("InjectDispatcher") // The delivery blocks on a real socket.
class WebhookNotifierTest {
    private val application = RuntimeEnvironment.getApplication() as Application
    private val server = MockWebServer()
    private val preferences =
        Preferences(
            AndroidPreferenceStore(
                application.getSharedPreferences("webhook-${System.nanoTime()}", Context.MODE_PRIVATE),
            ),
            PreferenceDefaults(),
        )
    private val webhook =
        WebhookNotifier(
            preferences = preferences,
            network =
                object : NetworkHelper() {
                    override val client = OkHttpClient()
                },
            scope = CoroutineScope(Dispatchers.Unconfined),
            ioDispatcher = Dispatchers.IO,
        )
    private val update =
        LibraryUpdateNewChapters(
            work = LibraryUpdateWork(key = WorkKey(sourceId = 1L, path = "/work"), title = "Work"),
            chapterPaths = listOf("/2", "/1"),
            chapterTitles = listOf("Chapter 2", "Chapter 1"),
        )

    @Before
    fun setUp() {
        server.start()
        server.enqueue(MockResponse.Builder().build())
    }

    @After
    fun tearDown() {
        server.close()
    }

    @Test
    fun `an enabled webhook receives the new chapters of each work`() {
        preferences.webhookEnabled().set(true)
        preferences.webhookUrl().set(" ${server.url("/hook")} ")

        webhook.notifyNewChapters(listOf(update))

        val request = checkNotNull(server.takeRequest(WAIT_SECONDS, TimeUnit.SECONDS))

        assertEquals("POST", request.method)
        assertEquals("/hook", request.url.encodedPath)
        assertEquals(
            """{"event":"new_chapters","manga":"Work","chapter_count":2,"chapters":["Chapter 2","Chapter 1"]}""",
            request.body?.utf8(),
        )
    }

    @Test
    fun `a webhook that is off receives nothing`() {
        preferences.webhookUrl().set(server.url("/hook").toString())

        webhook.notifyNewChapters(listOf(update))

        assertEquals(null, server.takeRequest(1, TimeUnit.SECONDS))
    }

    @Test
    fun `a Discord webhook gets an embed`() {
        assertEquals(
            """{"embeds":[{"title":"Work","description":"Chapter 1","footer":{"text":"1 new chapter(s)"}}]}""",
            webhookPayload(
                url = "https://discord.com/api/webhooks/1/x",
                title = "Work",
                chapters = listOf("Chapter 1"),
            ).toString(),
        )
    }

    private companion object {
        const val WAIT_SECONDS = 10L
    }
}
