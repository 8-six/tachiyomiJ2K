package eu.kanade.tachiyomi.network

/** A failure the user can fix in the WebView: pass a Cloudflare check or log in to the site. */
enum class WebAccessIssue {
    CLOUDFLARE,
    LOGIN,
    ;

    companion object {
        private const val HTTP_UNAUTHORIZED = 401
        private const val MAX_CAUSE_DEPTH = 8

        /** The issue behind [error] or one of its causes, or null when the WebView would not help. */
        fun from(error: Throwable): WebAccessIssue? =
            generateSequence(error) { it.cause?.takeIf { cause -> cause !== it } }
                .take(MAX_CAUSE_DEPTH)
                .firstNotNullOfOrNull(::direct)

        /** The issue an HTTP status means on its own, without the response headers. */
        fun ofStatus(code: Int): WebAccessIssue? = if (code == HTTP_UNAUTHORIZED) LOGIN else null

        private fun direct(error: Throwable): WebAccessIssue? =
            when (error) {
                is CloudflareChallengeException -> CLOUDFLARE
                is HttpException -> ofStatus(error.code)
                else -> null
            }
    }
}
