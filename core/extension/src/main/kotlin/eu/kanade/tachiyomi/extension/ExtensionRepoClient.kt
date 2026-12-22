package eu.kanade.tachiyomi.extension

import eu.kanade.tachiyomi.network.GET
import eu.kanade.tachiyomi.network.HttpException
import eu.kanade.tachiyomi.network.awaitSuccess
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import java.io.IOException

/**
 * Fetches the repository indexes. A repository stored as a bare base URL is retried at `/repo.json` and then at
 * `/index.pb`, and a `repo.json` or a legacy index that is gone (404) is retried at its sibling `index.pb`. A
 * `repo.json` or a legacy index is followed to the real index. The repositories are fetched at the same time.
 *
 * The [client] provider is read on every fetch, so a changed network setting applies to the next fetch. A body
 * above [maxBodyBytes] is rejected.
 */
class ExtensionRepoClient(
    private val client: () -> OkHttpClient,
    private val store: ExtensionRepoStore,
    private val ioDispatcher: CoroutineDispatcher,
    private val maxBodyBytes: Long = ExtensionIndexParser.MAX_INDEX_BYTES.toLong(),
) {
    private val parser = ExtensionIndexParser()

    // The store is a read-modify-write list: concurrent repositories must not interleave their updates.
    private val storeLock = Mutex()

    /** A failing repository does not stop the others: it is reported in [RepoFetchResult.failures]. */
    suspend fun findExtensions(): RepoFetchResult =
        coroutineScope {
            val outcomes = store.enabledRepos().map { repo -> async { fetchRepo(repo) } }.awaitAll()

            RepoFetchResult(
                extensions = outcomes.flatMap { it.extensions },
                failures = outcomes.mapNotNull { it.failure },
            )
        }

    /**
     * Fetches [indexUrl] and returns the URL to store: the final index when a pointer was followed, else [indexUrl].
     * Unlike [findExtensions] it throws, so a bad URL is rejected when the user adds it.
     */
    suspend fun validateRepo(indexUrl: String): String = resolve(indexUrl).indexUrl

    private suspend fun fetchRepo(indexUrl: String): RepoOutcome {
        val resolved =
            attempt { resolve(indexUrl) }.getOrElse { return RepoOutcome(emptyList(), RepoFailure(indexUrl, it)) }

        storeLock.withLock {
            if (resolved.indexUrl != indexUrl) {
                store.replaceRepo(oldUrl = indexUrl, newUrl = resolved.indexUrl)
            }

            resolved.metadata?.let { store.saveMetadata(resolved.indexUrl, it) }
        }

        return RepoOutcome(resolved.extensions, failure = null)
    }

    private suspend fun resolve(indexUrl: String): ResolvedRepo {
        val first = attempt { fetch(indexUrl, fallbackMetadata = null, hops = 0) }

        return first.getOrNull() ?: resolveElsewhere(indexUrl, checkNotNull(first.exceptionOrNull()))
    }

    private suspend fun resolveElsewhere(
        indexUrl: String,
        error: Throwable,
    ): ResolvedRepo {
        val fileName = indexUrl.substringAfterLast('/')
        val isGone = (error as? HttpException)?.code == HTTP_NOT_FOUND

        return when {
            // A bare base URL is how every repository was stored before the index file name was kept.
            !fileName.contains('.') -> {
                resolveBase(indexUrl)
            }

            // Keiyoushi removed repo.json and index.min.json: the links that name them still find the store.
            fileName in REMOVABLE_INDEXES && isGone -> {
                fetchStore(
                    "${indexUrl.removeSuffix(fileName)}$STORE_INDEX",
                    error,
                )
            }

            else -> {
                throw error
            }
        }
    }

    private suspend fun resolveBase(baseUrl: String): ResolvedRepo {
        val pointer = attempt { fetch("$baseUrl/$REPO_JSON", fallbackMetadata = null, hops = 0) }

        return pointer.getOrNull()
            ?: fetchStore("$baseUrl/$STORE_INDEX", checkNotNull(pointer.exceptionOrNull()))
    }

    // When there is no store either, the failure of the URL the user gave is the one to report.
    private suspend fun fetchStore(
        url: String,
        original: Throwable,
    ): ResolvedRepo = attempt { fetch(url, fallbackMetadata = null, hops = 0) }.getOrElse { throw original }

    private suspend fun fetch(
        url: String,
        fallbackMetadata: RepoMetadata?,
        hops: Int,
    ): ResolvedRepo =
        when (val index = parser.parse(download(url), url, fallbackMetadata)) {
            is ExtensionIndex.Entries -> {
                if (index.isLegacy) {
                    followLegacy(url, index, hops)
                } else {
                    ResolvedRepo(
                        url,
                        index.extensions,
                        index.metadata,
                    )
                }
            }

            is ExtensionIndex.Pointer -> {
                follow(index.indexUrl, index.metadata, hops)
            }
        }

    // A legacy index carries no absolute URLs and no Discord link: a sibling repo.json may point to a richer index.
    private suspend fun followLegacy(
        url: String,
        index: ExtensionIndex.Entries,
        hops: Int,
    ): ResolvedRepo {
        val baseUrl = url.removeSuffix(ExtensionIndexParser.LEGACY_INDEX_FILENAME)
        val repoJson =
            attempt { parser.parseRepoJson(download("$baseUrl/$REPO_JSON"), "$baseUrl/$REPO_JSON") }.getOrNull()
        val target = repoJson?.indexUrl

        return if (target != null) {
            follow(target, repoJson.metadata, hops)
        } else {
            ResolvedRepo(url, index.extensions, repoJson?.metadata)
        }
    }

    private suspend fun follow(
        target: String,
        metadata: RepoMetadata?,
        hops: Int,
    ): ResolvedRepo {
        if (hops >= MAX_POINTER_HOPS) {
            throw ExtensionIndexException("More than $MAX_POINTER_HOPS index pointers in a row at $target")
        }

        return fetch(target, metadata, hops + 1)
    }

    private suspend fun download(url: String): ByteArray {
        val response = client().newCall(GET(url)).awaitSuccess()

        return withContext(ioDispatcher) {
            response.use { result ->
                result.body.source().use { source ->
                    if (source.request(maxBodyBytes + 1)) {
                        throw ExtensionIndexException("$url is larger than $maxBodyBytes bytes")
                    }

                    source.readByteArray()
                }
            }
        }
    }

    // HttpException is an IllegalStateException and a malformed URL an IllegalArgumentException. Cancellation is an
    // IllegalStateException too and must pass.
    private suspend fun <T> attempt(block: suspend () -> T): Result<T> =
        try {
            Result.success(block())
        } catch (e: CancellationException) {
            throw e
        } catch (e: IOException) {
            Result.failure(e)
        } catch (e: IllegalStateException) {
            Result.failure(e)
        } catch (e: IllegalArgumentException) {
            Result.failure(e)
        }

    private data class ResolvedRepo(
        val indexUrl: String,
        val extensions: List<AvailableExtension>,
        val metadata: RepoMetadata?,
    )

    private data class RepoOutcome(
        val extensions: List<AvailableExtension>,
        val failure: RepoFailure?,
    )

    private companion object {
        const val REPO_JSON = "repo.json"
        const val STORE_INDEX = "index.pb"
        const val HTTP_NOT_FOUND = 404
        val REMOVABLE_INDEXES = setOf(REPO_JSON, "index.min.json")

        // J2K follows pointers without a limit, so two repo.json files that point at each other never end.
        const val MAX_POINTER_HOPS = 4
    }
}
