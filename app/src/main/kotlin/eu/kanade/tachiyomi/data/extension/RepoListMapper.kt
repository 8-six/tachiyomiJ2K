package eu.kanade.tachiyomi.data.extension

import eu.kanade.tachiyomi.extension.AvailableExtension
import eu.kanade.tachiyomi.extension.RepoMetadata
import eu.kanade.tachiyomi.extension.novel.NovelPluginEntry
import eu.kanade.tachiyomi.feature.extensions.state.RepoCheck
import eu.kanade.tachiyomi.feature.extensions.state.RepoInfo
import eu.kanade.tachiyomi.feature.extensions.state.RepoKind

/** The stored repositories, their metadata and their last reads as rows of the repositories screen. */
internal object RepoListMapper {
    private val githubRepo = Regex("""https://(?:raw\.githubusercontent\.com|github\.com)/(.+?)/(.+?)/.+""")

    // A legacy index names its extensions by the base URL, while the store keeps the index file.
    private const val LEGACY_INDEX = "/index.min.json"

    fun repos(
        stored: List<StoredRepo>,
        metadata: Map<String, RepoMetadata>,
        plugins: Set<String>,
        checks: Map<String, RepoCheck>,
    ): List<RepoInfo> {
        val extensions =
            stored.map { repo ->
                val meta = metadata[repo.url]

                RepoInfo(
                    url = repo.url,
                    kind = RepoKind.EXTENSION,
                    name = meta?.run { name.takeIf { value -> value.isNotBlank() } },
                    website = website(url = repo.url, website = meta?.website),
                    discordUrl = meta?.discordUrl,
                    isEnabled = repo.isEnabled,
                    check = checks[repo.url],
                )
            }

        val novels =
            plugins.map { url ->
                RepoInfo(
                    url = url,
                    kind = RepoKind.PLUGIN,
                    website = website(url = url, website = null),
                    check = checks[url],
                )
            }

        return extensions + novels
    }

    /** J2K's link for the globe: the index's own website, else the GitHub project it is served from, else itself. */
    fun website(
        url: String,
        website: String?,
    ): String {
        val github =
            githubRepo.find(url)?.run {
                val (user, project) = destructured

                "https://github.com/$user/$project"
            }

        return website?.takeIf { it.isNotBlank() } ?: github ?: url
    }

    /** The read of every enabled extension repository: failed, or how many extensions it lists. */
    fun extensionChecks(
        enabled: List<String>,
        failed: Set<String>,
        available: List<AvailableExtension>,
    ): Map<String, RepoCheck> =
        enabled.associateWith { url ->
            if (url in failed) {
                RepoCheck.Failed
            } else {
                RepoCheck.Read(available.count { extension -> extension.isFrom(url) })
            }
        }

    fun pluginChecks(results: Map<String, Result<List<NovelPluginEntry>>>): Map<String, RepoCheck> =
        results.mapValues { (_, result) ->
            result.fold(onSuccess = { entries -> RepoCheck.Read(entries.size) }, onFailure = { RepoCheck.Failed })
        }

    private fun AvailableExtension.isFrom(url: String): Boolean =
        repoUrl == url || url.removeSuffix(LEGACY_INDEX) == repoUrl
}
