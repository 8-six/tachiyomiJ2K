package eu.kanade.tachiyomi.feature.settings.state

import androidx.compose.runtime.Immutable

@Immutable
data class SettingsAdvancedUiState(
    val isClearWebViewConfirmVisible: Boolean = false,
    val isClearingWebView: Boolean = false,
    /** The result to show once: true cleared, false failed, null nothing to show. */
    val isWebViewCleared: Boolean? = null,
)
