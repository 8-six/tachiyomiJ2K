package eu.kanade.tachiyomi.feature.extensions.state

import androidx.compose.runtime.Immutable

/**
 * The details screen. [isGone] turns true once the extension is not installed any more, after an uninstall or when
 * it was removed elsewhere, and the screen closes as J2K's does.
 */
@Immutable
data class ExtensionDetailsUiState(
    val isLoading: Boolean = true,
    val details: ExtensionDetails? = null,
    val step: InstallStep? = null,
    val isConfirmingUninstall: Boolean = false,
    val isGone: Boolean = false,
    val message: ExtensionsMessage? = null,
)
