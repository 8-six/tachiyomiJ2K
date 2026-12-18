package eu.kanade.tachiyomi.feature.settings.state

sealed interface SettingsAdvancedEvent {
    /** The Clear WebView data row: asks first, as clearing signs the user out of every source. */
    data object ClearWebViewRequested : SettingsAdvancedEvent

    data object ClearWebViewConfirmed : SettingsAdvancedEvent

    data object ClearWebViewDismissed : SettingsAdvancedEvent

    data object ResultShown : SettingsAdvancedEvent

    /** The Clear database row; the screen hands it to navigation. */
    data object ClearDatabaseOpened : SettingsAdvancedEvent
}
