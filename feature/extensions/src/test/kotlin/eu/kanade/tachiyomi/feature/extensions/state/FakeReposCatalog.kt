package eu.kanade.tachiyomi.feature.extensions.state

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.update
import java.io.IOException

/** Repositories in memory; [readable] lists what [validate] accepts and [pointers] where a URL leads. */
internal class FakeReposCatalog(
    initial: List<RepoInfo>,
) : ReposCatalog {
    val list = MutableStateFlow(initial)
    val readable = mutableSetOf<String>()
    val pointers = mutableMapOf<String, String>()
    val validated = mutableListOf<String>()
    var loadFailure: Throwable? = null

    override val repos: Flow<List<RepoInfo>> =
        flow {
            loadFailure?.let { error -> throw error }
            list.collect { repos -> emit(repos) }
        }

    override suspend fun validate(
        kind: RepoKind,
        url: String,
    ): String {
        validated += url

        if (url !in readable) throw IOException("$url is not an index")

        return pointers[url] ?: url
    }

    override suspend fun save(
        kind: RepoKind,
        url: String,
        replaced: String?,
    ) {
        list.update { repos ->
            repos.filterNot { repo -> repo.kind == kind && repo.url == replaced } + RepoInfo(url = url, kind = kind)
        }
    }

    override suspend fun remove(
        kind: RepoKind,
        url: String,
    ) {
        list.update { repos -> repos.filterNot { repo -> repo.kind == kind && repo.url == url } }
    }

    override suspend fun setEnabled(
        url: String,
        isEnabled: Boolean,
    ) {
        list.update { repos ->
            repos.map { repo -> if (repo.url == url) repo.copy(isEnabled = isEnabled) else repo }
        }
    }
}
