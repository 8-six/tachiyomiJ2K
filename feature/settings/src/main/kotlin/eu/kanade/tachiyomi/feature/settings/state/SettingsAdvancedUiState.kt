package eu.kanade.tachiyomi.feature.settings.state

import androidx.compose.runtime.Immutable
import eu.kanade.tachiyomi.core.preferences.PreferenceDefaults

@Immutable
data class SettingsAdvancedUiState(
    val isClearWebViewConfirmVisible: Boolean = false,
    val isClearingWebView: Boolean = false,
    /** The result to show once: true cleared, false failed, null nothing to show. */
    val isWebViewCleared: Boolean? = null,
    /** J2K's persisted DoH provider: -1 off, 1..8 the providers of core:network. */
    val dohProvider: Int = SETTINGS_DOH_DISABLED,
    val userAgent: String = PreferenceDefaults.DEFAULT_USER_AGENT,
    val isUserAgentModified: Boolean = false,
    val notice: SettingsAdvancedNotice? = null,
)

const val SETTINGS_DOH_DISABLED = -1
