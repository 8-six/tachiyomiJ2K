package eu.kanade.tachiyomi.feature.settings.state

import androidx.compose.runtime.Immutable

/** The Novel tab of the Reader page. `SettingsNovelState()` holds J2K's defaults. */
@Immutable
data class SettingsNovelState(
    val toggles: Map<SettingsNovelToggle, Boolean> = SettingsNovelToggle.entries.associateWith { it.isOnByDefault },
    val choices: Map<SettingsNovelChoice, Int> = SettingsNovelChoice.entries.associateWith { it.default },
)

fun SettingsNovelState.isOn(toggle: SettingsNovelToggle): Boolean = toggles[toggle] ?: toggle.isOnByDefault

fun SettingsNovelState.value(choice: SettingsNovelChoice): Int = choices[choice] ?: choice.default

internal fun SettingsNovelState.reduce(event: SettingsEvent.NovelReader): SettingsNovelState =
    when (event) {
        is SettingsEvent.NovelToggleChanged -> copy(toggles = toggles + (event.toggle to event.isEnabled))
        is SettingsEvent.NovelChoiceChanged -> copy(choices = choices + (event.choice to event.value))
    }
