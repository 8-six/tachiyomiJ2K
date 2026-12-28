package eu.kanade.tachiyomi.feature.extensions.components

import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.scaled
import eu.kanade.tachiyomi.core.ui.components.TachiCompactRow
import eu.kanade.tachiyomi.core.ui.components.TachiIconButton
import eu.kanade.tachiyomi.core.ui.components.TachiSourceIcon
import eu.kanade.tachiyomi.core.ui.components.TachiSourceIconSize
import eu.kanade.tachiyomi.core.ui.text.languageName
import eu.kanade.tachiyomi.feature.extensions.R
import eu.kanade.tachiyomi.feature.extensions.state.ExtensionInfo
import eu.kanade.tachiyomi.feature.extensions.state.ExtensionKind
import eu.kanade.tachiyomi.feature.extensions.state.ExtensionLoadError
import eu.kanade.tachiyomi.feature.extensions.state.ExtensionState
import eu.kanade.tachiyomi.feature.extensions.state.InstallStep
import java.util.Locale
import eu.kanade.tachiyomi.core.ui.R as UiR

const val EXTENSION_ROW_TAG = "extension_row_"

private val GearSize = 20.dp

/**
 * One extension: its name, then its version, or what is wrong with it. [onClick] opens the details of one on the
 * device, and [onUninstall] asks to remove it, on a long press too. [isShowingLanguage] is for a row outside the group
 * of its language.
 */
@Suppress("LongParameterList") // One row: its state and what can be done with it.
@Composable
internal fun ExtensionRow(
    extension: ExtensionInfo,
    step: InstallStep?,
    onInstall: () -> Unit,
    onTrust: () -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
    isInstallingPrivately: Boolean = false,
    isShowingLanguage: Boolean = true,
    onClick: (() -> Unit)? = null,
    onUninstall: (() -> Unit)? = null,
    onWebsiteClick: (() -> Unit)? = null,
) {
    val warning = warning(extension)
    val press =
        if (onClick == null) {
            Modifier
        } else {
            Modifier.combinedClickable(
                onClick = onClick,
                onLongClick = onUninstall,
                onLongClickLabel = stringResource(R.string.extensions_uninstall),
            )
        }

    TachiCompactRow(
        title = extension.name,
        summary = warning?.let { stringResource(it) } ?: details(extension, isShowingLanguage),
        icon = { TachiSourceIcon(name = extension.name, url = extension.iconUrl, size = TachiSourceIconSize) },
        modifier = modifier.then(press).testTag(EXTENSION_ROW_TAG + extension.id),
        isProblem = warning != null,
    ) {
        if (onWebsiteClick != null && step?.isWorking != true) {
            TachiIconButton(
                icon = ImageVector.vectorResource(R.drawable.ic_open_in_webview_24dp),
                contentDescription = stringResource(UiR.string.ui_open_in_webview),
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

        // Only says that the row leads to the settings; the row itself is what is pressed.
        if (step == null && extension.isAtRest) {
            Icon(
                imageVector = Icons.Default.Settings,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = scaled(14.dp)).size(GearSize),
            )
        }
    }
}

// On the device with nothing to ask for.
private val ExtensionInfo.isAtRest: Boolean
    get() = loadError == null && (state == ExtensionState.INSTALLED || state == ExtensionState.OBSOLETE)

@Composable
private fun details(
    extension: ExtensionInfo,
    isShowingLanguage: Boolean,
): String {
    val locale = LocalConfiguration.current.locales[0]

    return buildList {
        if (isShowingLanguage) add(languageLabel(extension.lang, locale))
        add(extension.versionName)

        if (extension.isNsfw) add(stringResource(R.string.extensions_nsfw))
        if (extension.kind == ExtensionKind.NOVEL) add(stringResource(R.string.extensions_novels))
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
