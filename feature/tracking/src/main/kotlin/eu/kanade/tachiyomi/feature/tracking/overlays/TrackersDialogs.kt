package eu.kanade.tachiyomi.feature.tracking.overlays

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.scaled
import eu.kanade.tachiyomi.core.track.TrackerIds
import eu.kanade.tachiyomi.core.ui.components.TachiAlertDialog
import eu.kanade.tachiyomi.core.ui.components.TachiListItem
import eu.kanade.tachiyomi.core.ui.components.TachiPasswordField
import eu.kanade.tachiyomi.core.ui.components.TachiTextButton
import eu.kanade.tachiyomi.core.ui.components.TachiTextField
import eu.kanade.tachiyomi.core.ui.components.focusOnOpen
import eu.kanade.tachiyomi.feature.tracking.R
import eu.kanade.tachiyomi.feature.tracking.state.TrackerAccount
import eu.kanade.tachiyomi.feature.tracking.state.TrackersDialog
import eu.kanade.tachiyomi.feature.tracking.state.TrackersEvent
import eu.kanade.tachiyomi.feature.tracking.state.TrackersUiState
import eu.kanade.tachiyomi.feature.tracking.state.account
import eu.kanade.tachiyomi.core.ui.R as UiR

const val TRACKERS_USERNAME_TAG = "trackers_username"
const val TRACKERS_PASSWORD_TAG = "trackers_password"
const val TRACKERS_LOGIN_TAG = "trackers_login"
const val TRACKERS_LOGOUT_TAG = "trackers_logout"
const val TRACKERS_SCORING_TAG = "trackers_scoring"

/** The dialog the tracking settings show: J2K's login dialog, or its logout question. */
@Composable
internal fun TrackersDialogs(
    state: TrackersUiState,
    onEvent: (TrackersEvent) -> Unit,
) {
    val dialog = state.dialog ?: return
    val account = state.account(dialog.syncId) ?: return

    when (dialog) {
        is TrackersDialog.Credentials -> {
            CredentialsDialog(
                serviceName = account.name,
                isEmail = account.isEmailLogin,
                isBusy = account.isBusy,
                onSubmit = { username, password ->
                    onEvent(TrackersEvent.CredentialsSubmitted(username = username, password = password))
                },
                onDismiss = { onEvent(TrackersEvent.DialogDismissed) },
            )
        }

        is TrackersDialog.Logout -> {
            LogoutDialog(account = account, onEvent = onEvent)
        }
    }
}

// J2K's logout question. AniList's account also reads its scoring type again from here.
@Composable
private fun LogoutDialog(
    account: TrackerAccount,
    onEvent: (TrackersEvent) -> Unit,
) {
    val hasScoring = account.syncId == TrackerIds.ANILIST
    val scoring = @Composable { ScoringRow(onEvent = onEvent) }
    val dismiss = { onEvent(TrackersEvent.DialogDismissed) }

    TachiAlertDialog(
        onDismissRequest = dismiss,
        title = {
            Text(text = if (hasScoring) account.name else stringResource(R.string.tracking_log_out_from, account.name))
        },
        text = scoring.takeIf { hasScoring },
        confirmButton = {
            TachiTextButton(
                onClick = { onEvent(TrackersEvent.LogoutConfirmed) },
                modifier = Modifier.testTag(TRACKERS_LOGOUT_TAG),
            ) {
                Text(text = stringResource(R.string.tracking_log_out))
            }
        },
        dismissButton = {
            TachiTextButton(onClick = dismiss) {
                Text(text = stringResource(UiR.string.ui_cancel))
            }
        },
    )
}

@Composable
private fun ScoringRow(
    onEvent: (TrackersEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    TachiListItem(
        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
        startEdge = 0.dp,
        endEdge = 0.dp,
        supportingContent = { Text(text = stringResource(R.string.tracking_update_scoring_type_summary)) },
        modifier =
            modifier
                .clickable(role = Role.Button) { onEvent(TrackersEvent.ScoringUpdateClicked) }
                .testTag(TRACKERS_SCORING_TAG),
    ) {
        Text(text = stringResource(R.string.tracking_update_scoring_type))
    }
}

@Composable
internal fun CredentialsDialog(
    serviceName: String,
    isEmail: Boolean,
    isBusy: Boolean,
    onSubmit: (username: String, password: String) -> Unit,
    onDismiss: () -> Unit,
) {
    var username by rememberSaveable { mutableStateOf("") }
    // The password stays in memory only while the dialog is up; it is never saved with the screen's state.
    val password = remember { TextFieldState() }
    val isFilled = username.isNotBlank() && password.text.isNotEmpty()

    TachiAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = stringResource(R.string.tracking_log_in_to, serviceName)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(scaled(8.dp))) {
                TachiTextField(
                    value = username,
                    onValueChange = { username = it },
                    label = {
                        Text(
                            text = stringResource(if (isEmail) R.string.tracking_email else R.string.tracking_username),
                        )
                    },
                    singleLine = true,
                    enabled = !isBusy,
                    keyboardOptions =
                        KeyboardOptions(
                            autoCorrectEnabled = false,
                            keyboardType = if (isEmail) KeyboardType.Email else KeyboardType.Text,
                            imeAction = ImeAction.Next,
                        ),
                    modifier = Modifier.fillMaxWidth().focusOnOpen().testTag(TRACKERS_USERNAME_TAG),
                )
                TachiPasswordField(
                    state = password,
                    label = { Text(text = stringResource(R.string.tracking_password)) },
                    enabled = !isBusy,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    modifier = Modifier.fillMaxWidth().testTag(TRACKERS_PASSWORD_TAG),
                )
            }
        },
        confirmButton = {
            TachiTextButton(
                onClick = {
                    onSubmit(username, password.text.toString())
                },
                enabled = isFilled && !isBusy,
                modifier = Modifier.testTag(TRACKERS_LOGIN_TAG),
            ) {
                Text(text = stringResource(if (isBusy) R.string.tracking_logging_in else R.string.tracking_log_in))
            }
        },
        dismissButton = {
            TachiTextButton(onClick = onDismiss) {
                Text(text = stringResource(UiR.string.ui_cancel))
            }
        },
    )
}
