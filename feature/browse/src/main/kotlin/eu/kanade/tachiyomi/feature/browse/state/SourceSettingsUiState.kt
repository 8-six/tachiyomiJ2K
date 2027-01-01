package eu.kanade.tachiyomi.feature.browse.state

import androidx.compose.runtime.Immutable
import eu.kanade.tachiyomi.domain.browse.SourceSettingItem

/** [items] holds only the visible settings; [openDialog] is the key of the setting whose dialog is open. */
@Immutable
data class SourceSettingsUiState(
    val isLoading: Boolean = true,
    val isUnavailable: Boolean = false,
    val items: List<SourceSettingItem> = emptyList(),
    val openDialog: String? = null,
    val notice: SourceSettingsNotice? = null,
) {
    val dialogItem: SourceSettingItem? get() = openDialog?.let { key -> items.firstOrNull { item -> item.key == key } }
}

fun SourceSettingsUiState.reduce(event: SourceSettingsEvent): SourceSettingsUiState =
    when (event) {
        is SourceSettingsEvent.DialogOpened -> {
            if (items.any { item -> item.key == event.key && item.isEnabled }) copy(openDialog = event.key) else this
        }

        SourceSettingsEvent.DialogDismissed,
        is SourceSettingsEvent.Changed,
        -> {
            copy(openDialog = null)
        }

        SourceSettingsEvent.NoticeShown -> {
            copy(notice = null)
        }

        SourceSettingsEvent.ClearCookiesClicked -> {
            this
        }
    }

/**
 * The settings as read or after a change; null means they could not be read or stored. Keys name the rows of a
 * lazy list, so a repeated key keeps only its first setting.
 */
fun SourceSettingsUiState.loaded(settings: List<SourceSettingItem>?): SourceSettingsUiState =
    when {
        settings != null -> {
            val visible = settings.filter { item -> item.isVisible }.distinctBy { item -> item.key }

            copy(isLoading = false, isUnavailable = false, items = visible)
        }

        isLoading -> {
            copy(isLoading = false, isUnavailable = true)
        }

        else -> {
            copy(notice = SourceSettingsNotice.SaveFailed)
        }
    }
