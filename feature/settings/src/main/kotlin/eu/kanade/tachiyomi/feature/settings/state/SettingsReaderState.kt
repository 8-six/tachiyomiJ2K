package eu.kanade.tachiyomi.feature.settings.state

import androidx.compose.runtime.Immutable

/** The Reader page. `SettingsReaderState()` holds J2K's defaults, so it also tells the page each default. */
@Immutable
data class SettingsReaderState(
    val toggles: Map<SettingsReaderToggle, Boolean> = SettingsReaderToggle.entries.associateWith { it.isOnByDefault },
    val choices: Map<SettingsReaderChoice, Int> = SettingsReaderChoice.entries.associateWith { it.default },
)

fun SettingsReaderState.isOn(toggle: SettingsReaderToggle): Boolean = toggles[toggle] ?: toggle.isOnByDefault

fun SettingsReaderState.value(choice: SettingsReaderChoice): Int = choices[choice] ?: choice.default

internal fun SettingsReaderState.reduce(event: SettingsEvent.Reader): SettingsReaderState =
    when (event) {
        is SettingsEvent.ReaderToggleChanged -> copy(toggles = toggles + (event.toggle to event.isEnabled))
        is SettingsEvent.ReaderChoiceChanged -> copy(choices = choices + (event.choice to event.value))
    }
