package eu.kanade.tachiyomi.core.ui.state

/**
 * Retries a failed load once when the user comes back from the WebView opened to fix it, as after solving a Cloudflare
 * check or logging in. Each visit allows one retry; a failure after it just shows the error again.
 */
class WebViewReturnRetry {
    private var isAwaitingReturn = false

    /** The user opened the WebView from a failure that it can fix. */
    fun onOpened() {
        isAwaitingReturn = true
    }

    /** The screen is shown again; true once after [onOpened], when the failed load should run again. */
    fun onReturned(): Boolean {
        val isDue = isAwaitingReturn

        isAwaitingReturn = false

        return isDue
    }
}
