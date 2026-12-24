package eu.kanade.tachiyomi.feature.settings.components

import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTokens
import eu.kanade.tachiyomi.core.ui.components.TachiAlertDialog
import eu.kanade.tachiyomi.core.ui.components.TachiTextButton
import eu.kanade.tachiyomi.feature.settings.R
import eu.kanade.tachiyomi.feature.settings.state.WorkerAction
import eu.kanade.tachiyomi.feature.settings.state.WorkerActionType
import eu.kanade.tachiyomi.feature.settings.state.WorkerInfoEvent
import android.R as AndroidR

const val WORKER_ACTION_CONFIRM_TAG = "worker_action_confirm"

/** Asks before a job runs outside its schedule or a work is cancelled. */
@Composable
internal fun WorkerActionDialog(
    action: WorkerAction,
    onEvent: (WorkerInfoEvent) -> Unit,
) {
    val name = stringResource(action.worker.kind.labelRes)
    val (titleRes, messageRes, confirmRes) =
        when (action.type) {
            WorkerActionType.RUN -> {
                Triple(
                    first = R.string.worker_run_title,
                    second = R.string.worker_run_confirm,
                    third = R.string.worker_run,
                )
            }

            WorkerActionType.CANCEL -> {
                Triple(
                    first = R.string.worker_cancel_title,
                    second = R.string.worker_cancel_confirm,
                    third = R.string.worker_cancel,
                )
            }
        }

    TachiAlertDialog(
        onDismissRequest = { onEvent(WorkerInfoEvent.ActionDismissed) },
        title = { Text(text = stringResource(titleRes)) },
        text = { Text(text = stringResource(messageRes, name)) },
        confirmButton = {
            TachiTextButton(
                onClick = { onEvent(WorkerInfoEvent.ActionConfirmed) },
                modifier = Modifier.heightIn(min = TachiTokens.TouchTarget).testTag(WORKER_ACTION_CONFIRM_TAG),
            ) {
                Text(text = stringResource(confirmRes))
            }
        },
        dismissButton = {
            TachiTextButton(
                onClick = { onEvent(WorkerInfoEvent.ActionDismissed) },
                modifier = Modifier.heightIn(min = TachiTokens.TouchTarget),
            ) {
                Text(text = stringResource(AndroidR.string.cancel))
            }
        },
    )
}
