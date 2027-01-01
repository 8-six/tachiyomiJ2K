package eu.kanade.tachiyomi.core.ui.cover

import androidx.compose.runtime.Immutable

/**
 * Image model for a cover that a source serves, fetched with that source's client and headers. It is cached under
 * [url] alone, so every page that shows the picture finds it. Another [revision] draws it again from that cache, for a
 * source that put a new picture under the same address.
 */
@Immutable
data class SourceCover(
    val sourceId: Long,
    val url: String,
    val revision: Int = 0,
)

/**
 * What to load for the cover [url] of the source [sourceId]. A cover kept on the device is loaded as it is: there is
 * nothing to send with it.
 */
fun sourceCover(
    sourceId: Long,
    url: String?,
    revision: Int = 0,
): Any? =
    url?.let { address ->
        val isRemote =
            address.startsWith("http://", ignoreCase = true) || address.startsWith("https://", ignoreCase = true)

        if (isRemote) {
            SourceCover(sourceId = sourceId, url = address, revision = revision)
        } else {
            address
        }
    }
