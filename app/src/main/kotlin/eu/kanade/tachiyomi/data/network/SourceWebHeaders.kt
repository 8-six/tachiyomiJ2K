package eu.kanade.tachiyomi.data.network

import eu.kanade.tachiyomi.extension.extensionCall
import eu.kanade.tachiyomi.source.Source
import eu.kanade.tachiyomi.source.online.HttpSource

/**
 * The headers a source sends, User-Agent included, so a page opened in the WebView looks like the source's own
 * requests; Cloudflare binds its clearance cookie to the User-Agent. Empty for a source without HTTP or whose headers
 * fail to build, as J2K then falls back to the default User-Agent.
 */
@Suppress("TooGenericExceptionCaught") // Extensions build their headers in their own code, which may throw anything.
fun webHeadersOf(source: Source?): Map<String, String> =
    try {
        val http = source as? HttpSource ?: return emptyMap()
        val headers = extensionCall { http.headers }.toMultimap()

        headers.mapNotNull { (name, values) -> values.firstOrNull()?.let { value -> name to value } }.toMap()
    } catch (_: Exception) {
        emptyMap()
    }
