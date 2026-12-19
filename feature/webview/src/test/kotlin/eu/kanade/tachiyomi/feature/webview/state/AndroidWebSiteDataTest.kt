package eu.kanade.tachiyomi.feature.webview.state

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class AndroidWebSiteDataTest {
    @Test
    fun `cookie names come from the header without their values`() {
        assertEquals(
            listOf("cf_clearance", "session", "empty"),
            AndroidWebSiteData.cookieNames("cf_clearance=abc; session=x=y; empty=; session=z"),
        )
        assertEquals(emptyList<String>(), AndroidWebSiteData.cookieNames(null))
    }

    @Test
    fun `cookies expire for the host and its parent domain`() {
        assertEquals(
            listOf(
                "a=; Max-Age=0",
                "a=; Max-Age=0; Domain=www.example.com",
                "a=; Max-Age=0; Domain=example.com",
            ),
            AndroidWebSiteData.expiredCookies(name = "a", host = "www.example.com"),
        )
        assertEquals(
            listOf("a=; Max-Age=0", "a=; Max-Age=0; Domain=example.com"),
            AndroidWebSiteData.expiredCookies(name = "a", host = "example.com"),
        )
    }
}
