package eu.kanade.tachiyomi.data.network

import eu.kanade.tachiyomi.core.data.merge.MERGED_SOURCE_ID
import eu.kanade.tachiyomi.core.ui.cover.SourceCover
import eu.kanade.tachiyomi.core.ui.cover.SourceCoverRequest
import eu.kanade.tachiyomi.core.ui.cover.SourceCoverRequests
import eu.kanade.tachiyomi.extension.SourceRegistry
import eu.kanade.tachiyomi.extension.extensionCall
import eu.kanade.tachiyomi.source.Source
import eu.kanade.tachiyomi.source.online.HttpSource
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.time.Duration.Companion.seconds

private val FIRST_LOAD_WAIT = 10.seconds

/**
 * The client and headers of each source for its covers, as J2K's `MangaCoverFetcher` uses them. A cover can be asked
 * for while the app is still loading its extensions, so an unknown source is looked up again after that load. The cover
 * of a merged work belongs to one of its members, which [memberSourceOf] finds by its address.
 */
class AppSourceCoverRequests(
    private val registry: SourceRegistry,
    private val memberSourceOf: suspend (url: String) -> Long?,
    private val awaitSources: suspend () -> Unit,
) : SourceCoverRequests {
    override suspend fun requestFor(cover: SourceCover): SourceCoverRequest? {
        val sourceId = if (cover.sourceId == MERGED_SOURCE_ID) memberSourceOf(cover.url) else cover.sourceId

        return sourceId?.let { id -> requestOf(id) }
    }

    private suspend fun requestOf(sourceId: Long): SourceCoverRequest? {
        val source =
            registry.get(sourceId) ?: run {
                withTimeoutOrNull(FIRST_LOAD_WAIT) { awaitSources() }
                registry.get(sourceId)
            }

        return coverRequestOf(source)
    }
}

// Extensions build their client and headers in their own code, which may throw anything; J2K then asks plainly.
@Suppress("TooGenericExceptionCaught", "SwallowedException")
private fun coverRequestOf(source: Source?): SourceCoverRequest? =
    try {
        (source as? HttpSource)?.let { http ->
            extensionCall { SourceCoverRequest(callFactory = http.client, headers = http.headers) }
        }
    } catch (e: Exception) {
        null
    }
