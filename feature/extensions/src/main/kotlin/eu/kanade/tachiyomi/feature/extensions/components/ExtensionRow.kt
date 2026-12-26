package eu.kanade.tachiyomi.feature.extensions.components

import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.LocalTachiSpacing
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTokens
import eu.kanade.tachiyomi.core.designsystem.theme.scaled
import eu.kanade.tachiyomi.core.ui.components.TachiIconButton
import eu.kanade.tachiyomi.core.ui.components.TachiSourceIcon
import eu.kanade.tachiyomi.core.ui.components.trailingIconEdge
import eu.kanade.tachiyomi.core.ui.text.languageName
import eu.kanade.tachiyomi.feature.extensions.R
import eu.kanade.tachiyomi.feature.extensions.state.ExtensionInfo
import eu.kanade.tachiyomi.feature.extensions.state.ExtensionKind
import eu.kanade.tachiyomi.feature.extensions.state.ExtensionLoadError
import eu.kanade.tachiyomi.feature.extensions.state.ExtensionState
import eu.kanade.tachiyomi.feature.extensions.state.InstallStep
import java.util.Locale

const val EXTENSION_ROW_TAG = "extension_row_"

private val IconSize = 32.dp

// What the row leaves over and under its icon, so the room is the same on every side.
private val IconRoom = 8.dp
private val TextRoom = 4.dp

/**
 * One row of J2K's extension list: icon, name, then language, version and the 18+ mark, a warning line for an
 * obsolete or untrusted extension, and the action at the end.
 */
@Suppress("LongParameterList", "LongMethod") // One row: its texts, its actions and its two presses.
@Composable
internal fun ExtensionRow(
    extension: ExtensionInfo,
    step: InstallStep?,
    onInstall: () -> Unit,
    onTrust: () -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
    isInstallingPrivately: Boolean = false,
    onClick: (() -> Unit)? = null,
    onLongClick: (() -> Unit)? = null,
    onUninstall: (() -> Unit)? = null,
    onWebsiteClick: (() -> Unit)? = null,
) {
    val clickable =
        when {
            onClick != null && onLongClick != null -> {
                Modifier.combinedClickable(onClick = onClick, onLongClick = onLongClick)
            }

            onClick != null -> {
                Modifier.combinedClickable(onClick = onClick)
            }

            onLongClick != null -> {
                Modifier.combinedClickable(onClick = {}, onLongClick = onLongClick)
            }

            else -> {
                Modifier
            }
        }

    val spacing = LocalTachiSpacing.current
    val rowModifier =
        modifier
            .fillMaxWidth()
            .then(clickable)
            .heightIn(min = spacing.rowHeight)
            .padding(start = spacing.scaled(IconRoom), end = spacing.trailingIconEdge)
            .testTag(EXTENSION_ROW_TAG + extension.id)

    Row(
        horizontalArrangement = Arrangement.spacedBy(TachiTokens.ListHorizontalMargin),
        verticalAlignment = Alignment.CenterVertically,
        modifier = rowModifier,
    ) {
        TachiSourceIcon(name = extension.name, url = extension.iconUrl, size = IconSize)

        Column(modifier = Modifier.weight(1f).padding(vertical = spacing.scaled(TextRoom))) {
            Text(
                text = extension.name,
                style = MaterialTheme.typography.bodyLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = details(extension),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            warning(extension)?.let { warning ->
                Text(
                    text = stringResource(warning),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.error,
                )
            }
        }

        if (onWebsiteClick != null && step?.isWorking != true) {
            TachiIconButton(
                icon = ImageVector.vectorResource(R.drawable.ic_open_in_webview_24dp),
                contentDescription = stringResource(R.string.extensions_open_webview),
                onClick = onWebsiteClick,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        ExtensionAction(
            extension = extension,
            onUninstall = onUninstall,
            step = step,
            onInstall = onInstall,
            onTrust = onTrust,
            onCancel = onCancel,
            isInstallingPrivately = isInstallingPrivately,
        )
    }
}

@Composable
private fun details(extension: ExtensionInfo): String {
    val locale = LocalConfiguration.current.locales[0]

    return buildList {
        add(languageLabel(extension.lang, locale))
        add(extension.versionName)

        if (extension.kind == ExtensionKind.NOVEL) add(stringResource(R.string.extensions_plugin))
        if (extension.isNsfw) add(stringResource(R.string.extensions_nsfw))
    }.filter { it.isNotEmpty() }
        .joinToString(" • ")
}

@Composable
@ReadOnlyComposable
internal fun languageLabel(
    lang: String,
    locale: Locale,
): String =
    when (lang) {
        "all" -> stringResource(R.string.extensions_all_languages)
        "", "other" -> stringResource(R.string.extensions_other)
        else -> languageName(lang, locale)
    }

// Why it did not load says more than what the repositories say of it.
internal fun warning(extension: ExtensionInfo): Int? =
    extension.loadError?.let(::loadErrorText) ?: stateWarning(extension.state)

internal fun loadErrorText(error: ExtensionLoadError): Int =
    when (error) {
        ExtensionLoadError.COULD_NOT_LOAD -> R.string.extensions_failed_load
        ExtensionLoadError.UNSUPPORTED_VERSION -> R.string.extensions_failed_version
        ExtensionLoadError.NOT_SIGNED -> R.string.extensions_failed_unsigned
    }

private fun stateWarning(state: ExtensionState): Int? =
    when (state) {
        ExtensionState.OBSOLETE -> R.string.extensions_obsolete
        ExtensionState.UNTRUSTED -> R.string.extensions_untrusted
        ExtensionState.AVAILABLE, ExtensionState.INSTALLED, ExtensionState.HAS_UPDATE -> null
    }
