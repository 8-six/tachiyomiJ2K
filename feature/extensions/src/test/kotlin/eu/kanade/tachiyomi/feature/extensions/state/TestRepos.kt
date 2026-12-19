package eu.kanade.tachiyomi.feature.extensions.state

/** Repositories shared by the screen tests. */
internal object TestRepos {
    val keiyoushi =
        RepoInfo(
            url = "https://raw.githubusercontent.com/keiyoushi/extensions/repo/index.min.json",
            kind = RepoKind.EXTENSION,
            name = "Keiyoushi",
            website = "https://keiyoushi.github.io",
            discordUrl = "https://discord.gg/keiyoushi",
            check = RepoCheck.Read(count = 1214),
        )

    val offline =
        RepoInfo(
            url = "https://example.org/broken/index.min.json",
            kind = RepoKind.EXTENSION,
            check = RepoCheck.Failed,
        )

    val disabled =
        RepoInfo(
            url = "https://raw.githubusercontent.com/suwayomi/tachiyomi-extension/repo/index.min.json",
            kind = RepoKind.EXTENSION,
            name = "Suwayomi",
            isEnabled = false,
        )

    val plugins =
        RepoInfo(
            url = "https://raw.githubusercontent.com/LNReader/lnreader-plugins/plugins/v3.0.0/.dist/plugins.min.json",
            kind = RepoKind.PLUGIN,
            website = "https://github.com/LNReader/lnreader-plugins",
            check = RepoCheck.Read(count = 212),
        )

    val all = listOf(keiyoushi, offline, disabled, plugins)
}
