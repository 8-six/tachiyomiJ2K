package eu.kanade.tachiyomi.feature.settings.screens

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import eu.kanade.tachiyomi.core.ui.components.TachiCardGroups
import eu.kanade.tachiyomi.feature.settings.R
import eu.kanade.tachiyomi.feature.settings.components.SettingsCategory
import eu.kanade.tachiyomi.feature.settings.components.SettingsChoice
import eu.kanade.tachiyomi.feature.settings.components.SettingsChoiceRow
import eu.kanade.tachiyomi.feature.settings.components.SettingsSwitchRow
import eu.kanade.tachiyomi.feature.settings.components.rememberSettingsMarks
import eu.kanade.tachiyomi.feature.settings.components.titleRes
import eu.kanade.tachiyomi.feature.settings.state.SettingsAppUpdateItems
import eu.kanade.tachiyomi.feature.settings.state.SettingsAppUpdateState
import eu.kanade.tachiyomi.feature.settings.state.SettingsEvent
import eu.kanade.tachiyomi.feature.settings.state.SettingsUiState
import eu.kanade.tachiyomi.feature.settings.state.SettingsViewModel

const val SETTINGS_BETA_WARNING_DIALOG_TAG = "settings_beta_warning_dialog"

private val DEFAULTS = SettingsAppUpdateState()

/**
 * J2K's Auto-updates block, which the app puts on the About page beside its update check. The rows store the
 * preferences the app updater reads; [highlightKey] is the row a settings search opened.
 */
@Composable
fun SettingsAppUpdateSection(
    viewModel: SettingsViewModel,
    modifier: Modifier = Modifier,
    highlightKey: String? = null,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    SettingsAppUpdateContent(
        state = state,
        onEvent = viewModel::onEvent,
        modifier = modifier,
        highlightKey = highlightKey,
    )
}

@Composable
fun SettingsAppUpdateContent(
    state: SettingsUiState,
    onEvent: (SettingsEvent) -> Unit,
    modifier: Modifier = Modifier,
    highlightKey: String? = null,
) {
    val marks = rememberSettingsMarks(state = state, onEvent = onEvent, highlightKey = highlightKey)
    val updates = state.appUpdate

    TachiCardGroups(modifier = modifier) {
        SettingsCategory(titleRes = R.string.auto_updates)

        // Installing without a prompt needs Android 12, so J2K hides the choice below it.
        if (!state.isBelowAndroid12) {
            SettingsChoiceRow(
                item = SettingsAppUpdateItems.autoUpdateApp,
                choice =
                    SettingsChoice(
                        options =
                            listOf(
                                stringResource(R.string.over_any_network),
                                stringResource(R.string.over_wifi_only),
                                stringResource(R.string.dont_auto_update),
                            ),
                        selectedIndex = updates.autoUpdate.coerceIn(minimumValue = 0, maximumValue = 2),
                        defaultIndex = DEFAULTS.autoUpdate,
                    ),
                onSelect = { index -> onEvent(SettingsEvent.AppAutoUpdateChanged(index)) },
                marks = marks,
            )
        }

        SettingsSwitchRow(
            item = SettingsAppUpdateItems.nightly,
            checked = updates.isNightlyChecked,
            onCheckedChange = { isEnabled -> onEvent(SettingsEvent.NightlyChanged(isEnabled)) },
            marks = marks,
        )
        // Nightlies are checked instead of releases while on, so the beta choice has no effect then, as in J2K.
        SettingsSwitchRow(
            item = SettingsAppUpdateItems.beta,
            checked = updates.isBetaChecked,
            onCheckedChange = { isEnabled ->
                onEvent(
                    if (isEnabled) SettingsEvent.BetaWarningRequested else SettingsEvent.BetaChanged(isEnabled = false),
                )
            },
            marks = marks,
            enabled = !updates.isNightlyChecked,
        )
    }

    if (updates.isBetaWarningVisible) {
        BetaWarningDialog(onEvent = onEvent)
    }
}

@Composable
private fun BetaWarningDialog(onEvent: (SettingsEvent) -> Unit) {
    AlertDialog(
        onDismissRequest = { onEvent(SettingsEvent.BetaWarningDismissed) },
        title = { Text(text = stringResource(R.string.warning)) },
        text = { Text(text = stringResource(R.string.warning_enroll_into_beta)) },
        confirmButton = {
            TextButton(onClick = { onEvent(SettingsEvent.BetaChanged(isEnabled = true)) }) {
                Text(text = stringResource(android.R.string.ok))
            }
        },
        dismissButton = {
            TextButton(onClick = { onEvent(SettingsEvent.BetaWarningDismissed) }) {
                Text(text = stringResource(android.R.string.cancel))
            }
        },
        modifier = Modifier.testTag(SETTINGS_BETA_WARNING_DIALOG_TAG),
    )
}
