package eu.kanade.tachiyomi.feature.settings.state

import androidx.compose.runtime.Immutable

/**
 * The Reader page. `SettingsReaderState()` holds J2K's defaults, so it also tells the page each default. [lutName] is
 * the reader's chosen LUT file, blank until one was chosen. The HDR and LUT rows show only where the reader can use
 * them: HDR pages from Android 14, the page shader that applies a LUT from Android 13.
 */
@Immutable
data class SettingsReaderState(
    val toggles: Map<SettingsReaderToggle, Boolean> = SettingsReaderToggle.entries.associateWith { it.isOnByDefault },
    val choices: Map<SettingsReaderChoice, Int> = SettingsReaderChoice.entries.associateWith { it.default },
    val sets: Map<SettingsReaderSet, Set<String>> = SettingsReaderSet.entries.associateWith { it.default },
    val lutName: String = "",
    val lutStatus: SettingsLutStatus? = null,
    val isHdrAvailable: Boolean = false,
    val isLutAvailable: Boolean = false,
)

fun SettingsReaderState.isOn(toggle: SettingsReaderToggle): Boolean = toggles[toggle] ?: toggle.isOnByDefault

fun SettingsReaderState.value(choice: SettingsReaderChoice): Int = choices[choice] ?: choice.default

fun SettingsReaderState.values(set: SettingsReaderSet): Set<String> = sets[set] ?: set.default

internal fun SettingsReaderState.reduce(event: SettingsEvent.Reader): SettingsReaderState =
    when (event) {
        is SettingsEvent.ReaderToggleChanged -> copy(toggles = toggles + (event.toggle to event.isEnabled))
        is SettingsEvent.ReaderChoiceChanged -> copy(choices = choices + (event.choice to event.value))
        is SettingsEvent.ReaderSetChanged -> copy(sets = sets + (event.set to event.values))
        is SettingsEvent.ReaderLutFileChosen -> copy(lutStatus = null)
        is SettingsEvent.ReaderLutImported -> imported(event.name)
    }

private fun SettingsReaderState.imported(name: String?): SettingsReaderState =
    if (name == null) {
        copy(lutStatus = SettingsLutStatus.INVALID)
    } else {
        copy(lutName = name, lutStatus = SettingsLutStatus.LOADED)
    }
