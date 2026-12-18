package eu.kanade.tachiyomi.feature.reader.shared

enum class ChapterContentFailure {
    SOURCE_MISSING,
    UNSUPPORTED_SOURCE,
    FILE_NOT_FOUND,
    PAGE_MISSING,
    UNREADABLE,
    EMPTY,

    /** No connection: the host could not be reached or the connection dropped. */
    NETWORK,
    TOO_LARGE,

    /** The source or plugin failed: it threw, or the site answered with an HTTP error other than 429. */
    SOURCE_ERROR,

    /** The site answered HTTP 429: it limits how often the app may ask. */
    RATE_LIMITED,

    /** The site or the plugin took too long to answer. */
    TIMEOUT,

    /** A Cloudflare check the app could not pass by itself: the user passes it in the WebView. */
    CLOUDFLARE,

    /** The site answered HTTP 401: the user logs in to it in the WebView. */
    LOGIN_REQUIRED,
}
