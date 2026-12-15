package eu.kanade.tachiyomi.novel.plugins

import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class AndroidNovelWebviewFetcherTest {
    @Test
    fun `allows pages of the plugin origin`() {
        assertTrue(
            AndroidNovelWebviewFetcher.isSameOrigin(
                url = "https://example.org/chapter/1",
                site = "https://example.org/",
            ),
        )
        assertTrue(
            AndroidNovelWebviewFetcher.isSameOrigin(
                url = "http://example.org:8080/chapter/1",
                site = "http://example.org:8080/series/",
            ),
        )
    }

    @Test
    fun `rejects other origins and non-http schemes`() {
        assertFalse(
            AndroidNovelWebviewFetcher.isSameOrigin(
                url = "https://evil.org/chapter/1",
                site = "https://example.org/",
            ),
        )
        assertFalse(
            AndroidNovelWebviewFetcher.isSameOrigin(
                url = "http://example.org/chapter/1",
                site = "https://example.org/",
            ),
        )
        assertFalse(
            AndroidNovelWebviewFetcher.isSameOrigin(
                url = "https://example.org:8443/chapter/1",
                site = "https://example.org/",
            ),
        )
        assertFalse(
            AndroidNovelWebviewFetcher.isSameOrigin(
                url = "file:///data/local/tmp/page.html",
                site = "file:///data/local/tmp/",
            ),
        )
    }
}
