package eu.kanade.tachiyomi.feature.settings.state

import androidx.compose.runtime.Immutable

/** The Novel tab of the Reader page. `SettingsNovelState()` holds J2K's defaults. */
@Immutable
data class SettingsNovelState(
    val toggles: Map<SettingsNovelToggle, Boolean> = SettingsNovelToggle.entries.associateWith { it.isOnByDefault },
    val choices: Map<SettingsNovelChoice, Int> = SettingsNovelChoice.entries.associateWith { it.default },
    val colors: Map<SettingsNovelColor, Int> = SettingsNovelColor.entries.associateWith { it.default },
    /** What `novel_font` stores. */
    val font: String = NOVEL_FONT_NAMES.first(),
    val importedFonts: List<SettingsNovelFont> = emptyList(),
    val fontStatus: SettingsNovelFontStatus? = null,
)

fun SettingsNovelState.isOn(toggle: SettingsNovelToggle): Boolean = toggles[toggle] ?: toggle.isOnByDefault

fun SettingsNovelState.value(choice: SettingsNovelChoice): Int = choices[choice] ?: choice.default

fun SettingsNovelState.color(color: SettingsNovelColor): Int = colors[color] ?: color.default

internal fun SettingsNovelState.reduce(event: SettingsEvent.NovelReader): SettingsNovelState =
    when (event) {
        is SettingsEvent.NovelToggleChanged -> copy(toggles = toggles + (event.toggle to event.isEnabled))
        is SettingsEvent.NovelChoiceChanged -> copy(choices = choices + (event.choice to event.value))
        is SettingsEvent.NovelColorChanged -> copy(colors = colors + (event.color to event.value))
        is SettingsEvent.NovelFontChanged -> copy(font = event.name)
        is SettingsEvent.NovelFontsLoaded -> copy(importedFonts = event.fonts)
        is SettingsEvent.NovelFontImported -> withImport(event.result)
        is SettingsEvent.NovelFontDeleted -> withoutFont(event.name)
    }

private fun SettingsNovelState.withImport(result: SettingsNovelFontImport): SettingsNovelState {
    val font = result.font ?: return copy(fontStatus = result.status)
    val others = importedFonts.filterNot { known -> known.name == font.name }

    return copy(
        font = font.preferenceValue,
        importedFonts = (others + font).sortedBy { known -> known.label.lowercase() },
        fontStatus = result.status,
    )
}

private fun SettingsNovelState.withoutFont(name: String): SettingsNovelState =
    copy(
        font = if (font == NOVEL_FONT_FILE_PREFIX + name) NOVEL_FONT_NAMES.first() else font,
        importedFonts = importedFonts.filterNot { known -> known.name == name },
        fontStatus = null,
    )
