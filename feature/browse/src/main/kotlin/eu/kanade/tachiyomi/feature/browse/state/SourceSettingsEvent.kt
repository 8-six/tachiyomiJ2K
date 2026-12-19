package eu.kanade.tachiyomi.feature.browse.state

import eu.kanade.tachiyomi.domain.browse.SourceSettingChange

sealed interface SourceSettingsEvent {
    /** A list or text setting was tapped; its dialog opens. */
    data class DialogOpened(
        val key: String,
    ) : SourceSettingsEvent

    data object DialogDismissed : SourceSettingsEvent

    /** A new value from a switch, a checkbox or a dialog; the dialog closes. */
    data class Changed(
        val change: SourceSettingChange,
    ) : SourceSettingsEvent

    data object NoticeShown : SourceSettingsEvent
}
