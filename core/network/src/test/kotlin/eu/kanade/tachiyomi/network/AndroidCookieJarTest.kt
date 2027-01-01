package eu.kanade.tachiyomi.network

import okhttp3.Cookie
import okhttp3.HttpUrl.Companion.toHttpUrl
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.concurrent.atomic.AtomicReference
import kotlin.concurrent.thread

@RunWith(RobolectricTestRunner::class)
class AndroidCookieJarTest {
    private val jar by lazy { AndroidCookieJar() }
    private val httpsUrl = "https://example.com/page".toHttpUrl()

    @Before
    fun setUp() {
        jar.removeAll()
    }

    @Test
    fun `saved cookies are returned for the same host only`() {
        val cookie =
            Cookie
                .Builder()
                .name("session")
                .value("s1")
                .domain("example.com")
                .path("/")
                .build()

        jar.saveFromResponse(httpsUrl, listOf(cookie))
        val sameHost = jar.loadForRequest(httpsUrl)
        val otherHost = jar.loadForRequest("https://other.example/page".toHttpUrl())

        assertEquals(listOf("s1"), sameHost.map { it.value })
        assertTrue(otherHost.isEmpty())
    }

    @Test
    @Config(shadows = [LooperCookieManager::class])
    fun `cookies are cleared from a thread without a looper`() {
        val failure = AtomicReference<Throwable>()

        jar.saveFromResponse(httpsUrl, listOf(checkNotNull(Cookie.parse(httpsUrl, "session=s1"))))
        thread { runCatching { jar.removeAll() }.onFailure(failure::set) }.join()

        assertNull(failure.get())
        assertTrue(jar.get(httpsUrl).isEmpty())
    }

    @Test
    fun `a cookie for another domain is not saved`() {
        val foreign =
            Cookie
                .Builder()
                .name("session")
                .value("secret")
                .domain("other.example")
                .path("/")
                .build()

        jar.saveFromResponse(httpsUrl, listOf(foreign))

        assertTrue(jar.get(httpsUrl).isEmpty())
    }

    @Test
    fun `a cookie whose path differs from the response path is kept`() {
        val scoped =
            Cookie
                .Builder()
                .name("session")
                .value("s1")
                .domain("example.com")
                .path("/app")
                .build()

        jar.saveFromResponse("https://example.com/login".toHttpUrl(), listOf(scoped))

        assertEquals(listOf("s1"), jar.get("https://example.com/app/home".toHttpUrl()).map { it.value })
    }

    @Test
    fun `a secure cookie is not saved for a plain http url`() {
        val secure =
            Cookie
                .Builder()
                .name("session")
                .value("secret")
                .domain("example.com")
                .path("/")
                .secure()
                .build()
        val httpUrl = "http://example.com/".toHttpUrl()

        jar.saveFromResponse(httpUrl, listOf(secure))

        assertTrue(jar.get(httpUrl).isEmpty())
    }

    @Test
    fun `remove counts only the selected cookie names`() {
        val dish =
            Cookie
                .Builder()
                .name("a")
                .value("1")
                .domain("example.com")
                .path("/")
                .build()
        val second =
            Cookie
                .Builder()
                .name("b")
                .value("2")
                .domain("example.com")
                .path("/")
                .build()

        jar.saveFromResponse(httpsUrl, listOf(dish, second))
        val removed = jar.remove(httpsUrl, listOf("a"), 0)
        val removedAll = jar.remove(httpsUrl)

        assertEquals(1, removed)
        assertEquals(2, removedAll)
    }

    @Test
    @Config(shadows = [MissingCookieManager::class])
    fun `a phone without a WebView sends its requests without cookies`() {
        val missing = AndroidCookieJar()
        val cookie = checkNotNull(Cookie.parse(httpsUrl, "session=s1"))

        missing.saveFromResponse(httpsUrl, listOf(cookie))
        missing.removeAll()

        assertTrue(missing.loadForRequest(httpsUrl).isEmpty())
        assertEquals(0, missing.remove(httpsUrl))
    }
}
