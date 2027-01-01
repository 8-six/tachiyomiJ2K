package eu.kanade.tachiyomi.feature.extensions.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTokens
import eu.kanade.tachiyomi.core.ui.components.TachiDropdownMenu
import eu.kanade.tachiyomi.core.ui.components.TachiListItem
import eu.kanade.tachiyomi.core.ui.components.TachiMenuItem
import eu.kanade.tachiyomi.core.ui.components.TachiSwitchRow
import eu.kanade.tachiyomi.feature.extensions.R
import eu.kanade.tachiyomi.feature.extensions.state.ExtensionChoices
import eu.kanade.tachiyomi.feature.extensions.state.ExtensionInfo
import eu.kanade.tachiyomi.feature.extensions.state.ExtensionSourceInfo
import eu.kanade.tachiyomi.feature.extensions.state.ExtensionsEvent
import eu.kanade.tachiyomi.feature.extensions.state.ExtensionsUiState
import eu.kanade.tachiyomi.feature.extensions.state.isShown
import eu.kanade.tachiyomi.feature.extensions.state.sourceToOpen

const val EXTENSION_PIN_TAG = "extension_pin"
const val EXTENSION_INCOGNITO_TAG = "extension_incognito"
const val EXTENSION_SETTINGS_TAG = "extension_settings"
const val EXTENSION_WEBSITE_TAG = "extension_website"
const val EXTENSION_UNINSTALL_TAG = "extension_uninstall"
const val EXTENSION_ALL_SOURCES_TAG = "extension_all_sources"

/** The tag of the switch of the source whose id follows. */
const val EXTENSION_SOURCE_TAG = "extension_source_"

// Fewer are quick to switch one by one.
private const val SOURCES_WITH_ALL = 4

/** Which sources show in Browse and in the searches, by their language. */
@Suppress("UnstableCollections") // The sources of one extension, which change with it.
@Composable
internal fun SourceSwitches(
    sources: List<ExtensionSourceInfo>,
    choices: ExtensionChoices,
    onEvent: (ExtensionsEvent) -> Unit,
) {
    if (sources.size >= SOURCES_WITH_ALL) {
        SheetSwitch(
            label = stringResource(R.string.extensions_all_languages),
            isChecked = sources.all(choices::isShown),
            onCheckedChange = { isShown -> onEvent(ExtensionsEvent.SourcesShown(sources, isShown)) },
            modifier = Modifier.testTag(EXTENSION_ALL_SOURCES_TAG),
        )
    }

    val labels = sourceLabels(sources)

    sources.forEachIndexed { index, source ->
        SheetSwitch(
            label = labels[index],
            isChecked = choices.isShown(source),
            onCheckedChange = { isShown -> onEvent(ExtensionsEvent.SourcesShown(listOf(source), isShown)) },
            modifier = Modifier.testTag(EXTENSION_SOURCE_TAG + source.id),
        )
    }
}

/** The settings of its source. With several of them, a menu asks which. */
@Composable
internal fun SettingsAction(
    extension: ExtensionInfo,
    state: ExtensionsUiState,
    actions: ExtensionListActions,
    onLeave: (then: () -> Unit) -> Unit,
) {
    val configurable = extension.sources.filter { source -> source.isConfigurable && state.choices.isShown(source) }
    val only =
        configurable.singleOrNull() ?: state.choices.sourceToOpen(extension = extension, locale = state.locale)
    val labels = sourceLabels(configurable)
    var isOpen by remember { mutableStateOf(false) }

    Box {
        SheetAction(
            label = stringResource(R.string.extensions_source_settings),
            onClick = {
                if (configurable.size > 1) isOpen = true else only?.let { onLeave { actions.onSourceSettings(it) } }
            },
            modifier = Modifier.testTag(EXTENSION_SETTINGS_TAG),
        )

        TachiDropdownMenu(expanded = isOpen, onDismissRequest = { isOpen = false }) {
            configurable.forEachIndexed { index, source ->
                TachiMenuItem(
                    text = { Text(text = labels[index]) },
                    onClick = {
                        isOpen = false
                        onLeave { actions.onSourceSettings(source) }
                    },
                )
            }
        }
    }
}

@Composable
internal fun WebsiteAction(
    extension: ExtensionInfo,
    state: ExtensionsUiState,
    actions: ExtensionListActions,
    onLeave: (then: () -> Unit) -> Unit,
) {
    val preferred = state.choices.sourceToOpen(extension = extension, locale = state.locale)
    val source =
        preferred?.takeIf { it.baseUrl != null } ?: extension.sources.firstOrNull { it.baseUrl != null } ?: return
    val url = source.baseUrl ?: return

    SheetAction(
        label = stringResource(R.string.extensions_open_website),
        onClick = { onLeave { actions.onWebsite(url, source.name, source.id) } },
        modifier = Modifier.testTag(EXTENSION_WEBSITE_TAG),
    )
}

@Composable
internal fun SheetSwitch(
    label: String,
    isChecked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    TachiSwitchRow(
        isChecked = isChecked,
        onCheckedChange = onCheckedChange,
        modifier = modifier,
        edge = TachiTokens.ListHorizontalMargin,
    ) {
        Text(text = label, modifier = Modifier.weight(1f))
    }
}

@Composable
internal fun SheetAction(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified,
) {
    TachiListItem(
        modifier = modifier.clickable(role = Role.Button, onClick = onClick),
        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
    ) {
        Text(text = label, color = color)
    }
}

// The language is enough, unless two of them share it.
@Suppress("UnstableCollections") // The sources of one extension, which change with it.
@Composable
private fun sourceLabels(sources: List<ExtensionSourceInfo>): List<String> {
    val locale = LocalConfiguration.current.locales[0]
    val languages = sources.map { source -> languageLabel(source.lang, locale) }
    val areLanguagesUnique = languages.distinct().size == languages.size
    val areNamesUnique = sources.distinctBy { source -> source.name }.size == sources.size

    return sources.mapIndexed { index, source ->
        when {
            areLanguagesUnique -> languages[index]
            areNamesUnique -> source.name
            else -> stringResource(R.string.extensions_source_language, source.name, languages[index])
        }
    }
}
