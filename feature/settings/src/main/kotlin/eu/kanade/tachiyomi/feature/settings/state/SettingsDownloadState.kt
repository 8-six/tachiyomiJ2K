package eu.kanade.tachiyomi.feature.settings.state

import androidx.compose.runtime.Immutable

/** The Downloads page. `SettingsDownloadState()` holds J2K's defaults, so it also tells the page each default. */
@Immutable
data class SettingsDownloadState(
    val toggles: Map<SettingsDownloadToggle, Boolean> =
        SettingsDownloadToggle.entries.associateWith { toggle -> toggle.isOnByDefault },
    val choices: Map<SettingsDownloadChoice, Int> =
        SettingsDownloadChoice.entries.associateWith { choice -> choice.default },
    /** The picked folder as the user reads it, such as `TachiyomiJ2K/downloads`, or empty for the app's own storage. */
    val location: String = "",
    /** Category ids that remove after read skips, as J2K stores them. */
    val removeExcludedCategories: Set<String> = emptySet(),
    val downloadNewCategories: Set<String> = emptySet(),
    val downloadNewCategoriesExcluded: Set<String> = emptySet(),
    /** The bytes the downloads use, as the storage page totals them; null until the page has sized the folder. */
    val usedBytes: Long? = null,
)

fun SettingsDownloadState.isOn(toggle: SettingsDownloadToggle): Boolean = toggles[toggle] ?: toggle.isOnByDefault

fun SettingsDownloadState.value(choice: SettingsDownloadChoice): Int = choices[choice] ?: choice.default

internal fun SettingsDownloadState.reduce(event: SettingsEvent.Downloads): SettingsDownloadState =
    when (event) {
        is SettingsEvent.DownloadToggleChanged -> {
            copy(toggles = toggles + (event.toggle to event.isEnabled))
        }

        is SettingsEvent.DownloadChoiceChanged -> {
            copy(choices = choices + (event.choice to event.value))
        }

        is SettingsEvent.RemoveExcludedCategoriesChanged -> {
            copy(removeExcludedCategories = event.values)
        }

        // J2K's tri-state list: a category sits in at most one of the two sets.
        is SettingsEvent.DownloadNewCategoriesChanged -> {
            copy(
                downloadNewCategories = event.included - event.excluded,
                downloadNewCategoriesExcluded = event.excluded,
            )
        }
    }
