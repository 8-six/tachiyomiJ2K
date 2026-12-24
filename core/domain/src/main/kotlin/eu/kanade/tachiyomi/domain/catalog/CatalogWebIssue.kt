package eu.kanade.tachiyomi.domain.catalog

/** Why a source's site did not answer, when the app can say it better than the source's own message. */
enum class CatalogWebIssue {
    /** The WebView passes the check. */
    CLOUDFLARE,

    /** The WebView logs in to the site. */
    LOGIN,

    /** No internet, or the site is down; its message names hosts and addresses, and the WebView would fail too. */
    NETWORK,
}
