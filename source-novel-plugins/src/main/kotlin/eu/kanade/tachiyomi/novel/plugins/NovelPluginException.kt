package eu.kanade.tachiyomi.novel.plugins

// The coroutine stack trace recovery interface is not on the compile classpath.

/** A plugin call failed: [code] is the plugin's PluginError value (Cloudflare, NotFound...) when it gave one. */
@Suppress("MissingStackTraceRecoverable")
class NovelPluginException(
    message: String,
    val code: String? = null,
    val status: Int? = null,
    val url: String? = null,
    val jsStack: String? = null,
    cause: Throwable? = null,
) : Exception(message, cause) {
    /** The site asked for a check (Cloudflare, captcha) or a login that only its WebView can pass. */
    @Suppress("BooleanPropertyNaming") // Ported J2K exception API name.
    val needsWebView: Boolean
        get() = code == CAPTCHA || code == CLOUDFLARE || code == AUTH_REQUIRED

    companion object {
        const val CAPTCHA = "Captcha error, please open in webview"
        const val CLOUDFLARE = "Cloudflare is blocking requests. Try again later."
        const val AUTH_REQUIRED = "Authentication required. Please log in via WebView."
    }
}
