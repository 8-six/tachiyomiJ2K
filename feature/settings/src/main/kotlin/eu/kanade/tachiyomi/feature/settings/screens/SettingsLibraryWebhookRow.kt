package eu.kanade.tachiyomi.feature.settings.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTokens
import eu.kanade.tachiyomi.core.ui.components.TachiAlertDialog
import eu.kanade.tachiyomi.core.ui.components.TachiSettingRow
import eu.kanade.tachiyomi.core.ui.components.TachiTextButton
import eu.kanade.tachiyomi.core.ui.components.TachiTextField
import eu.kanade.tachiyomi.core.ui.components.focusOnOpen
import eu.kanade.tachiyomi.feature.settings.R
import eu.kanade.tachiyomi.feature.settings.components.RestoreButton
import eu.kanade.tachiyomi.feature.settings.components.SettingsHighlight
import eu.kanade.tachiyomi.feature.settings.components.SettingsMarks
import eu.kanade.tachiyomi.feature.settings.components.SettingsTitle
import eu.kanade.tachiyomi.feature.settings.state.SettingsEvent
import eu.kanade.tachiyomi.feature.settings.state.SettingsItems
import eu.kanade.tachiyomi.feature.settings.state.SettingsLibraryState
import android.R as AndroidR

const val SETTINGS_WEBHOOK_URL_FIELD_TAG = "settings_webhook_url_field"
const val SETTINGS_WEBHOOK_URL_SAVE_TAG = "settings_webhook_url_save"

/** J2K's `webhook_url` edit text row, shown only while the webhook switch is on. */
@Composable
internal fun WebhookUrlRow(
    library: SettingsLibraryState,
    onEvent: (SettingsEvent) -> Unit,
    marks: SettingsMarks,
) {
    val item = SettingsItems.webhookUrl
    val isModified = item.key in marks.modifiedKeys
    var isDialogOpen by rememberSaveable { mutableStateOf(false) }

    SettingsHighlight(isHighlighted = item.key == marks.highlightKey) {
        TachiSettingRow(
            supportingContent =
                if (library.webhookUrl.isNotBlank()) {
                    { Text(text = library.webhookUrl) }
                } else {
                    null
                },
            trailingContent =
                if (isModified) {
                    { RestoreButton(item = item, defaultLabel = null, marks = marks) }
                } else {
                    null
                },
            modifier =
                Modifier
                    .fillMaxWidth()
                    .clickable(role = Role.Button, onClick = { isDialogOpen = true }),
        ) {
            SettingsTitle(item = item, isModified = isModified)
        }
    }

    if (isDialogOpen) {
        WebhookUrlDialog(
            current = library.webhookUrl,
            onSave = { url ->
                isDialogOpen = false
                onEvent(SettingsEvent.WebhookUrlChanged(url))
            },
            onDismiss = { isDialogOpen = false },
        )
    }
}

@Composable
private fun WebhookUrlDialog(
    current: String,
    onSave: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var value by rememberSaveable { mutableStateOf(current) }

    TachiAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = stringResource(R.string.webhook_url)) },
        text = {
            TachiTextField(
                value = value,
                onValueChange = { text -> value = text },
                keyboardOptions =
                    KeyboardOptions(
                        autoCorrectEnabled = false,
                        keyboardType = KeyboardType.Uri,
                        imeAction = ImeAction.Done,
                    ),
                modifier = Modifier.fillMaxWidth().focusOnOpen().testTag(SETTINGS_WEBHOOK_URL_FIELD_TAG),
            )
        },
        confirmButton = {
            TachiTextButton(
                onClick = { onSave(value) },
                modifier = Modifier.heightIn(min = TachiTokens.TouchTarget).testTag(SETTINGS_WEBHOOK_URL_SAVE_TAG),
            ) {
                Text(text = stringResource(AndroidR.string.ok))
            }
        },
        dismissButton = {
            TachiTextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = TachiTokens.TouchTarget)) {
                Text(text = stringResource(AndroidR.string.cancel))
            }
        },
    )
}
