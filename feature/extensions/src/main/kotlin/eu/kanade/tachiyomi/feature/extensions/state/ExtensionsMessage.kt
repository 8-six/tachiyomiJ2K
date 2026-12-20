package eu.kanade.tachiyomi.feature.extensions.state

import androidx.compose.runtime.Immutable

/** A snackbar the list or the details screen shows once. */
@Immutable
sealed interface ExtensionsMessage {
    @Immutable
    data class RepositoriesFailed(
        val count: Int,
    ) : ExtensionsMessage

    @Immutable
    data class InstallFailed(
        val name: String,
    ) : ExtensionsMessage

    @Immutable
    data class TrustFailed(
        val name: String,
    ) : ExtensionsMessage

    @Immutable
    data class UninstallFailed(
        val name: String,
    ) : ExtensionsMessage

    @Immutable
    data class CookiesCleared(
        val count: Int,
    ) : ExtensionsMessage

    @Immutable
    data object CookiesClearFailed : ExtensionsMessage
}
