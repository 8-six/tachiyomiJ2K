package eu.kanade.tachiyomi.feature.browse.state

import androidx.compose.runtime.Immutable

/** What the settings of a source say once, after something was done. */
@Immutable
sealed interface SourceSettingsNotice {
    @Immutable
    data object SaveFailed : SourceSettingsNotice

    @Immutable
    data class CookiesCleared(
        val count: Int,
    ) : SourceSettingsNotice
}
