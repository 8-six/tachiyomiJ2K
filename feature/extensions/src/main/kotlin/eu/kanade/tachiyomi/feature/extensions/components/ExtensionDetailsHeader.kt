package eu.kanade.tachiyomi.feature.extensions.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTokens
import eu.kanade.tachiyomi.core.designsystem.theme.scaled
import eu.kanade.tachiyomi.core.ui.components.TachiCard
import eu.kanade.tachiyomi.core.ui.components.TachiOutlinedButton
import eu.kanade.tachiyomi.core.ui.components.TachiSourceIcon
import eu.kanade.tachiyomi.feature.extensions.R
import eu.kanade.tachiyomi.feature.extensions.state.ExtensionDetails
import eu.kanade.tachiyomi.feature.extensions.state.ExtensionKind
import eu.kanade.tachiyomi.feature.extensions.state.ExtensionState
import eu.kanade.tachiyomi.feature.extensions.state.InstallStep

const val EXTENSION_UNINSTALL_TAG = "extension_uninstall"
const val EXTENSION_APP_INFO_TAG = "extension_app_info"
const val EXTENSION_WARNING_TAG = "extension_warning"

private val HeaderIconSize = 64.dp

/**
 * J2K's details header: the icon and name with the version, the language, the 18+ mark and the package, the update
 * or trust control, then Uninstall (Remove for a private copy or a plugin) beside App info, and the warning of an
 * obsolete or untrusted extension.
 */
@Suppress("LongParameterList") // One callback per button of J2K's header.
@Composable
internal fun ExtensionDetailsHeader(
    details: ExtensionDetails,
    step: InstallStep?,
    onUpdate: () -> Unit,
    onUpdateCancel: () -> Unit,
    onTrust: () -> Unit,
    onUninstall: () -> Unit,
    onAppInfo: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val info = details.info

    Column(
        verticalArrangement = Arrangement.spacedBy(scaled(16.dp)),
        modifier = modifier.fillMaxWidth().padding(TachiTokens.ListHorizontalMargin),
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(TachiTokens.ListHorizontalMargin),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TachiSourceIcon(name = info.name, url = info.iconUrl, size = HeaderIconSize)

            Column(modifier = Modifier.weight(1f)) {
                Text(text = info.name, style = MaterialTheme.typography.titleLarge)
                Facts(details = details)
            }

            ExtensionAction(
                extension = info,
                step = step,
                onInstall = onUpdate,
                onTrust = onTrust,
                onCancel = onUpdateCancel,
            )
        }

        Row(horizontalArrangement = Arrangement.spacedBy(scaled(8.dp))) {
            TachiOutlinedButton(
                onClick = onUninstall,
                modifier = Modifier.weight(1f).heightIn(min = TachiTokens.TouchTarget).testTag(EXTENSION_UNINSTALL_TAG),
            ) {
                Text(
                    text =
                        stringResource(
                            if (details.isShared) R.string.extensions_uninstall else R.string.extensions_remove,
                        ),
                )
            }

            if (details.isShared) {
                TachiOutlinedButton(
                    onClick = onAppInfo,
                    modifier =
                        Modifier.weight(1f).heightIn(min = TachiTokens.TouchTarget).testTag(EXTENSION_APP_INFO_TAG),
                ) {
                    Text(text = stringResource(R.string.extensions_app_info))
                }
            }
        }

        val warning = info.loadError?.let(::loadErrorText) ?: warningText(info.state)

        warning?.let { text -> Warning(text = stringResource(text)) }
    }
}

@Composable
private fun Facts(details: ExtensionDetails) {
    val info = details.info
    val locale = LocalConfiguration.current.locales[0]
    val facts =
        buildList {
            add(stringResource(R.string.extensions_version, info.versionName))
            add(stringResource(R.string.extensions_language, languageLabel(info.lang, locale)))

            if (info.kind == ExtensionKind.NOVEL) add(stringResource(R.string.extensions_plugin))
            if (info.isNsfw) add(stringResource(R.string.extensions_nsfw))
        }

    facts.forEach { fact ->
        Text(
            text = fact,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }

    Text(
        text = details.packageName,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@Composable
private fun Warning(text: String) {
    TachiCard(
        colors =
            CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.errorContainer,
                contentColor = MaterialTheme.colorScheme.onErrorContainer,
            ),
        modifier = Modifier.fillMaxWidth().testTag(EXTENSION_WARNING_TAG),
    ) {
        Text(text = text, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(scaled(16.dp)))
    }
}

private fun warningText(state: ExtensionState): Int? =
    when (state) {
        ExtensionState.OBSOLETE -> R.string.extensions_obsolete_warning
        ExtensionState.UNTRUSTED -> R.string.extensions_untrusted_warning
        ExtensionState.AVAILABLE, ExtensionState.INSTALLED, ExtensionState.HAS_UPDATE -> null
    }
