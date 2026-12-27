package eu.kanade.tachiyomi.feature.extensions.state

import androidx.compose.runtime.Immutable

/**
 * One repository as the screen shows it. [name] and [discordUrl] come from the index once it was read; [website] is
 * the page its menu opens. Only an extension repository can be switched off.
 */
@Immutable
data class RepoInfo(
    val url: String,
    val kind: RepoKind,
    val name: String? = null,
    val website: String? = null,
    val discordUrl: String? = null,
    val isEnabled: Boolean = true,
    val check: RepoCheck? = null,
) {
    val title: String
        get() = name?.takeIf { it.isNotBlank() } ?: RepoUrls.shorten(url)

    val isSwitchable: Boolean
        get() = kind == RepoKind.EXTENSION
}
