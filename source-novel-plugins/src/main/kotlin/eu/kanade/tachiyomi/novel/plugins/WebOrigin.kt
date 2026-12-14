package eu.kanade.tachiyomi.novel.plugins

import okhttp3.HttpUrl

/** Returns the web origin of this URL: scheme, host and port, with path `/` and no query or credentials. */
fun HttpUrl.webOrigin(): String =
    newBuilder()
        .encodedPath("/")
        .query(null)
        .fragment(null)
        .username("")
        .password("")
        .build()
        .toString()
