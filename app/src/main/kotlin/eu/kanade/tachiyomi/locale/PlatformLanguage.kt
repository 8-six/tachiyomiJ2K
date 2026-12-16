package eu.kanade.tachiyomi.locale

import eu.kanade.tachiyomi.core.preferences.AppLanguage

internal sealed interface PlatformLanguage {
    data object System : PlatformLanguage

    data class Supported(
        val language: AppLanguage,
    ) : PlatformLanguage

    data object Unsupported : PlatformLanguage
}
