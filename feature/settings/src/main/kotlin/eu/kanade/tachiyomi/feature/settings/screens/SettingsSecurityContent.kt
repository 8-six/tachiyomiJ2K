package eu.kanade.tachiyomi.feature.settings.screens

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.core.preferences.PreferenceValues
import eu.kanade.tachiyomi.core.ui.components.TachiCardGroups
import eu.kanade.tachiyomi.feature.settings.R
import eu.kanade.tachiyomi.feature.settings.components.SettingsActionRow
import eu.kanade.tachiyomi.feature.settings.components.SettingsCategory
import eu.kanade.tachiyomi.feature.settings.components.SettingsChoice
import eu.kanade.tachiyomi.feature.settings.components.SettingsChoiceRow
import eu.kanade.tachiyomi.feature.settings.components.SettingsInfoText
import eu.kanade.tachiyomi.feature.settings.components.SettingsMarks
import eu.kanade.tachiyomi.feature.settings.components.SettingsScaffold
import eu.kanade.tachiyomi.feature.settings.components.SettingsSwitchRow
import eu.kanade.tachiyomi.feature.settings.components.rememberSettingsMarks
import eu.kanade.tachiyomi.feature.settings.components.titleRes
import eu.kanade.tachiyomi.feature.settings.state.LOCK_AFTER_MINUTES
import eu.kanade.tachiyomi.feature.settings.state.SettingsEvent
import eu.kanade.tachiyomi.feature.settings.state.SettingsItems
import eu.kanade.tachiyomi.feature.settings.state.SettingsSecurityItems
import eu.kanade.tachiyomi.feature.settings.state.SettingsUiState

/**
 * J2K's Security and privacy page. The lock rows show only where the device has a screen lock, as J2K hides them
 * when no biometric or device credential can unlock the app.
 */
@Suppress("LongParameterList") // State, events, back, a search hit and whether the device can lock the app.
@Composable
fun SettingsSecurityContent(
    state: SettingsUiState,
    onEvent: (SettingsEvent) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    highlightKey: String? = null,
    isAppLockSupported: Boolean = true,
) {
    val marks = rememberSettingsMarks(state = state, onEvent = onEvent, highlightKey = highlightKey)

    SettingsScaffold(
        titleRes = R.string.settings_security,
        onBack = onBack,
        modifier = modifier,
    ) { padding ->
        TachiCardGroups(
            modifier =
                Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .verticalScroll(rememberScrollState()),
        ) {
            if (isAppLockSupported) {
                AppLockRows(state = state, onEvent = onEvent, marks = marks)
            }

            SecureScreenRow(state = state, onEvent = onEvent, marks = marks)
            SettingsInfoText(textRes = R.string.secure_screen_summary)

            SettingsCategory(titleRes = R.string.notifications)
            SettingsActionRow(
                item = SettingsItems.manageNotifications,
                onClick = { onEvent(SettingsEvent.ManageNotifications) },
                marks = marks,
            )
            SettingsSwitchRow(
                item = SettingsItems.hideNotificationContent,
                checked = state.isNotificationContentHidden,
                onCheckedChange = { isEnabled -> onEvent(SettingsEvent.HideNotificationContentChanged(isEnabled)) },
                marks = marks,
            )
        }
    }
}

@Composable
private fun AppLockRows(
    state: SettingsUiState,
    onEvent: (SettingsEvent) -> Unit,
    marks: SettingsMarks,
) {
    SettingsSwitchRow(
        item = SettingsSecurityItems.useBiometrics,
        checked = state.security.isAppLockEnabled,
        onCheckedChange = { isEnabled -> onEvent(SettingsEvent.AppLockChanged(isEnabled)) },
        marks = marks,
    )

    if (state.security.isAppLockEnabled) {
        val options =
            LOCK_AFTER_MINUTES.map { minutes ->
                when (minutes) {
                    0 -> stringResource(R.string.always)
                    -1 -> stringResource(R.string.never)
                    else -> pluralStringResource(id = R.plurals.after_minutes, count = minutes, minutes)
                }
            }

        SettingsChoiceRow(
            item = SettingsSecurityItems.lockAfter,
            choice =
                SettingsChoice(
                    options = options,
                    selectedIndex = LOCK_AFTER_MINUTES.indexOf(state.security.lockAfterMinutes).coerceAtLeast(0),
                    defaultIndex = 0,
                ),
            onSelect = { index -> onEvent(SettingsEvent.LockAfterChanged(LOCK_AFTER_MINUTES[index])) },
            marks = marks,
        )
    }
}

@Composable
private fun SecureScreenRow(
    state: SettingsUiState,
    onEvent: (SettingsEvent) -> Unit,
    marks: SettingsMarks,
) {
    val modes = PreferenceValues.SecureScreenMode.entries

    SettingsChoiceRow(
        item = SettingsSecurityItems.secureScreen,
        choice =
            SettingsChoice(
                options =
                    modes.map { mode ->
                        when (mode) {
                            PreferenceValues.SecureScreenMode.ALWAYS -> {
                                stringResource(R.string.always)
                            }

                            PreferenceValues.SecureScreenMode.INCOGNITO -> {
                                stringResource(
                                    R.string.secure_screen_incognito,
                                )
                            }

                            PreferenceValues.SecureScreenMode.NEVER -> {
                                stringResource(R.string.never)
                            }
                        }
                    },
                selectedIndex = modes.indexOf(state.security.secureScreen),
                defaultIndex = modes.indexOf(PreferenceValues.SecureScreenMode.INCOGNITO),
            ),
        onSelect = { index -> onEvent(SettingsEvent.SecureScreenChanged(modes[index])) },
        marks = marks,
    )
}

@Preview
@Composable
private fun SettingsSecurityPreview() {
    TachiTheme(dynamicColor = false) {
        SettingsSecurityContent(state = SettingsUiState(), onEvent = {}, onBack = {})
    }
}
