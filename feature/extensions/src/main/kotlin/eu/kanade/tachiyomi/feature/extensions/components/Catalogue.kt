package eu.kanade.tachiyomi.feature.extensions.components

import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import eu.kanade.tachiyomi.core.ui.components.TachiFoldTitle
import eu.kanade.tachiyomi.core.ui.components.tachiCardRow
import eu.kanade.tachiyomi.core.ui.components.tachiRowMotion
import eu.kanade.tachiyomi.feature.extensions.state.ExtensionsEvent
import eu.kanade.tachiyomi.feature.extensions.state.ExtensionsUiState
import eu.kanade.tachiyomi.feature.extensions.state.isOpen

const val EXTENSION_LANGUAGE_TAG = "extension_language_"

internal const val TITLE_TYPE = "title"
internal const val EXTENSION_TYPE = "extension"

/** What can still be installed: each language is a title over the card of its extensions, and folds. */
internal fun LazyListScope.catalogue(
    state: ExtensionsUiState,
    actions: ExtensionListActions,
) {
    state.groups.available.forEach { language ->
        val isOpen = state.isOpen(language)

        item(key = language.group, contentType = TITLE_TYPE) {
            TachiFoldTitle(
                title = languageLabel(language.lang, LocalConfiguration.current.locales[0]),
                count = language.items.size,
                isExpanded = isOpen,
                onExpandedChange = state.fold(language.group, actions),
                modifier = tachiRowMotion().testTag(EXTENSION_LANGUAGE_TAG + language.lang),
            )
        }

        if (isOpen) {
            itemsIndexed(
                items = language.items,
                key = { _, extension -> "${language.group}/${extension.id}" },
                contentType = { _, _ -> EXTENSION_TYPE },
            ) { row, extension ->
                ListedExtension(
                    extension = extension,
                    state = state,
                    actions = actions,
                    modifier =
                        tachiRowMotion().tachiCardRow(isFirst = row == 0, isLast = row == language.items.lastIndex),
                )
            }
        }
    }
}

// Nothing folds in a search, so its titles are not pressed.
private fun ExtensionsUiState.fold(
    group: String,
    actions: ExtensionListActions,
): ((Boolean) -> Unit)? = if (isSearching) null else { _ -> actions.onEvent(ExtensionsEvent.GroupToggled(group)) }
