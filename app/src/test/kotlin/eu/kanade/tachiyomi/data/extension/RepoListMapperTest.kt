package eu.kanade.tachiyomi.data.extension

import eu.kanade.tachiyomi.extension.RepoMetadata
import eu.kanade.tachiyomi.extension.novel.NovelPluginEntry
import eu.kanade.tachiyomi.extension.update.availableExtension
import eu.kanade.tachiyomi.feature.extensions.state.RepoCheck
import eu.kanade.tachiyomi.feature.extensions.state.RepoInfo
import eu.kanade.tachiyomi.feature.extensions.state.RepoKind
import org.junit.Assert.assertEquals
import org.junit.Test
import java.io.IOException

class RepoListMapperTest {
    @Test
    fun `stored repositories get their metadata, switch and read, plugin repositories follow`() {
        val repos =
            RepoListMapper.repos(
                stored = listOf(StoredRepo(KEIYOUSHI), StoredRepo(LEGACY, isEnabled = false)),
                metadata =
                    mapOf(
                        KEIYOUSHI to
                            RepoMetadata(
                                name = "Keiyoushi",
                                website = "https://keiyoushi.github.io",
                                discordUrl = "https://discord.gg/keiyoushi",
                            ),
                        LEGACY to RepoMetadata(name = " ", website = ""),
                    ),
                plugins = setOf(PLUGINS),
                checks = mapOf(KEIYOUSHI to RepoCheck.Read(3), PLUGINS to RepoCheck.Failed),
            )

        assertEquals(
            listOf(
                RepoInfo(
                    url = KEIYOUSHI,
                    kind = RepoKind.EXTENSION,
                    name = "Keiyoushi",
                    website = "https://keiyoushi.github.io",
                    discordUrl = "https://discord.gg/keiyoushi",
                    check = RepoCheck.Read(3),
                ),
                RepoInfo(
                    url = LEGACY,
                    kind = RepoKind.EXTENSION,
                    website = "https://github.com/suwayomi/tachiyomi-extension",
                    isEnabled = false,
                ),
                RepoInfo(
                    url = PLUGINS,
                    kind = RepoKind.PLUGIN,
                    website = "https://github.com/LNReader/lnreader-plugins",
                    check = RepoCheck.Failed,
                ),
            ),
            repos,
        )
    }

    @Test
    fun `the globe opens the index itself when it is not on GitHub`() {
        assertEquals(OTHER, RepoListMapper.website(OTHER, website = null))
    }

    @Test
    fun `an extension read counts the extensions of its index, a legacy one by its base URL`() {
        val checks =
            RepoListMapper.extensionChecks(
                enabled = listOf(KEIYOUSHI, LEGACY, OTHER),
                failed = setOf(OTHER),
                available =
                    listOf(
                        availableExtension("a").copy(repoUrl = KEIYOUSHI),
                        availableExtension("b").copy(repoUrl = KEIYOUSHI),
                        availableExtension("c").copy(repoUrl = LEGACY.removeSuffix("/index.min.json")),
                    ),
            )

        assertEquals(
            mapOf(KEIYOUSHI to RepoCheck.Read(2), LEGACY to RepoCheck.Read(1), OTHER to RepoCheck.Failed),
            checks,
        )
    }

    @Test
    fun `a plugin read counts the plugins of its index`() {
        val entry = NovelPluginEntry(id = "x", name = "X", url = "https://example.org/x.js")

        assertEquals(
            mapOf(PLUGINS to RepoCheck.Read(1), OTHER to RepoCheck.Failed),
            RepoListMapper.pluginChecks(
                mapOf(PLUGINS to Result.success(listOf(entry)), OTHER to Result.failure(IOException("offline"))),
            ),
        )
    }

    private companion object {
        const val KEIYOUSHI = "https://raw.githubusercontent.com/keiyoushi/extensions/repo/index.min.json"
        const val LEGACY = "https://raw.githubusercontent.com/suwayomi/tachiyomi-extension/repo/index.min.json"
        const val PLUGINS =
            "https://raw.githubusercontent.com/LNReader/lnreader-plugins/plugins/v3.0.0/.dist/plugins.min.json"
        const val OTHER = "https://example.org/index.min.json"
    }
}
