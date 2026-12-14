package eu.kanade.tachiyomi.novel.plugins

/** Loads a page in a hidden WebView (after any site check) and returns `{"ok": Boolean, "html": String}` as JSON. */
fun interface NovelWebviewFetcher {
    suspend fun fetch(
        url: String,
        site: String,
        optionsJson: String,
    ): String

    companion object {
        val Unavailable = NovelWebviewFetcher { _, _, _ -> """{"ok":false,"html":""}""" }
    }
}
