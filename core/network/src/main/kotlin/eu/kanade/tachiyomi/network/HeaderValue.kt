package eu.kanade.tachiyomi.network

// OkHttp throws IllegalArgumentException for any other character in a header value.
internal fun Char.isHeaderValueChar(): Boolean = this == '\t' || this in ' '..'~'
