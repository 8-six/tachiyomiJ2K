package eu.kanade.tachiyomi.feature.settings.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ListItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTokens
import eu.kanade.tachiyomi.core.ui.components.tachiItemColors
import eu.kanade.tachiyomi.feature.settings.R
import eu.kanade.tachiyomi.feature.settings.components.RestoreButton
import eu.kanade.tachiyomi.feature.settings.components.SettingsActionRow
import eu.kanade.tachiyomi.feature.settings.components.SettingsCategory
import eu.kanade.tachiyomi.feature.settings.components.SettingsChoice
import eu.kanade.tachiyomi.feature.settings.components.SettingsChoiceRow
import eu.kanade.tachiyomi.feature.settings.components.SettingsHighlight
import eu.kanade.tachiyomi.feature.settings.components.SettingsMarks
import eu.kanade.tachiyomi.feature.settings.components.SettingsTitle
import eu.kanade.tachiyomi.feature.settings.state.SETTINGS_DOH_DISABLED
import eu.kanade.tachiyomi.feature.settings.state.SettingsAdvancedEvent
import eu.kanade.tachiyomi.feature.settings.state.SettingsAdvancedItems
import eu.kanade.tachiyomi.feature.settings.state.SettingsAdvancedUiState
import android.R as AndroidR

const val SETTINGS_DOH_KEY = "doh_provider"
const val SETTINGS_USER_AGENT_KEY = "default_user_agent"
const val SETTINGS_USER_AGENT_FIELD_TAG = "settings_user_agent_field"
const val SETTINGS_USER_AGENT_SAVE_TAG = "settings_user_agent_save"

// J2K's persisted integers, in its order: off, then core:network's PREF_DOH_* 1..8.
private val DOH_PROVIDERS =
    listOf(
        SETTINGS_DOH_DISABLED to R.string.disabled,
        1 to R.string.cloudflare,
        2 to R.string.google,
        3 to R.string.ad_guard,
        4 to R.string.quad9,
        5 to R.string.aliDNS,
        6 to R.string.dnsPod,
        7 to R.string.dns_360,
        8 to R.string.quad_101,
    )

/**
 * J2K's Network category: the DoH provider and the user agent, each with its restore button when changed.
 * [highlightKey] is the row a search opened.
 */
@Composable
internal fun SettingsAdvancedNetworkRows(
    state: SettingsAdvancedUiState,
    onEvent: (SettingsAdvancedEvent) -> Unit,
    highlightKey: String? = null,
) {
    val marks =
        remember(state.dohProvider, state.isUserAgentModified, highlightKey, onEvent) {
            SettingsMarks(
                modifiedKeys =
                    buildSet {
                        if (state.dohProvider != SETTINGS_DOH_DISABLED) add(SETTINGS_DOH_KEY)
                        if (state.isUserAgentModified) add(SETTINGS_USER_AGENT_KEY)
                    },
                highlightKey = highlightKey,
                onRestore = { key ->
                    val event =
                        if (key == SETTINGS_DOH_KEY) {
                            SettingsAdvancedEvent.DohProviderRestored
                        } else {
                            SettingsAdvancedEvent.UserAgentRestored
                        }

                    onEvent(event)
                },
            )
        }

    val options = DOH_PROVIDERS.map { (_, label) -> stringResource(label) }
    // A value J2K never wrote shows as off, which is what the client does with it.
    val selected = DOH_PROVIDERS.indexOfFirst { (value, _) -> value == state.dohProvider }.coerceAtLeast(0)

    SettingsCategory(titleRes = R.string.network)
    SettingsActionRow(
        item = SettingsAdvancedItems.clearCookies,
        onClick = { onEvent(SettingsAdvancedEvent.ClearCookiesRequested) },
        marks = marks,
    )
    SettingsChoiceRow(
        item = SettingsAdvancedItems.doh,
        choice = SettingsChoice(options = options, selectedIndex = selected, defaultIndex = 0),
        onSelect = { index -> onEvent(SettingsAdvancedEvent.DohProviderChanged(DOH_PROVIDERS[index].first)) },
        marks = marks,
    )
    UserAgentRow(state = state, marks = marks, onEvent = onEvent)
}

@Composable
private fun UserAgentRow(
    state: SettingsAdvancedUiState,
    marks: SettingsMarks,
    onEvent: (SettingsAdvancedEvent) -> Unit,
) {
    val userAgentItem = SettingsAdvancedItems.userAgent
    var isDialogOpen by rememberSaveable { mutableStateOf(false) }

    SettingsHighlight(isHighlighted = userAgentItem.key == marks.highlightKey) {
        ListItem(
            colors = tachiItemColors(),
            supportingContent = { Text(text = state.userAgent) },
            trailingContent =
                if (state.isUserAgentModified) {
                    { RestoreButton(item = userAgentItem, defaultLabel = null, marks = marks) }
                } else {
                    null
                },
            modifier =
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = TachiTokens.TouchTarget)
                    .clickable(role = Role.Button, onClick = { isDialogOpen = true }),
        ) {
            SettingsTitle(item = userAgentItem, isModified = state.isUserAgentModified)
        }
    }

    if (isDialogOpen) {
        UserAgentDialog(
            current = state.userAgent,
            onSave = { value ->
                isDialogOpen = false
                onEvent(SettingsAdvancedEvent.UserAgentChanged(value))
            },
            onDismiss = { isDialogOpen = false },
        )
    }
}

@Composable
private fun UserAgentDialog(
    current: String,
    onSave: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var value by rememberSaveable { mutableStateOf(current) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = stringResource(R.string.user_agent_string)) },
        text = {
            OutlinedTextField(
                value = value,
                onValueChange = { text -> value = text },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri, imeAction = ImeAction.Done),
                modifier = Modifier.fillMaxWidth().testTag(SETTINGS_USER_AGENT_FIELD_TAG),
            )
        },
        confirmButton = {
            TextButton(
                onClick = { onSave(value) },
                modifier = Modifier.heightIn(min = 48.dp).testTag(SETTINGS_USER_AGENT_SAVE_TAG),
            ) {
                Text(text = stringResource(AndroidR.string.ok))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) {
                Text(text = stringResource(AndroidR.string.cancel))
            }
        },
    )
}
