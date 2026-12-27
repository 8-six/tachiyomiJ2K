package eu.kanade.tachiyomi.feature.settings.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import eu.kanade.tachiyomi.core.designsystem.theme.LocalTachiSpacing
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTokens
import eu.kanade.tachiyomi.core.ui.components.TachiOutlinedButton
import eu.kanade.tachiyomi.core.ui.components.tachiCardColor
import eu.kanade.tachiyomi.core.ui.components.tachiCardShape
import eu.kanade.tachiyomi.feature.settings.R
import eu.kanade.tachiyomi.feature.settings.state.WorkerInfo
import eu.kanade.tachiyomi.feature.settings.state.WorkerState

const val WORKER_RUN_TAG = "worker_run"
const val WORKER_CANCEL_TAG = "worker_cancel"

/**
 * One work of Worker info as a contained card: its job, its state in the color that state reads as, the lines J2K
 * printed for it, and the actions it allows.
 */
@Composable
internal fun WorkerInfoCard(
    worker: WorkerInfo,
    formatTime: (Long) -> String,
    onRun: () -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = LocalTachiSpacing.current

    Surface(
        shape = tachiCardShape(isFirst = true, isLast = true),
        color = tachiCardColor(),
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(spacing.medium)) {
            Text(text = stringResource(worker.kind.labelRes), style = MaterialTheme.typography.titleMedium)
            Text(
                text = stringResource(worker.state.labelRes),
                style = MaterialTheme.typography.labelLarge,
                color = worker.state.color(),
            )
            WorkerDetails(worker = worker, formatTime = formatTime)
            WorkerActions(worker = worker, onRun = onRun, onCancel = onCancel)
        }
    }
}

@Composable
private fun WorkerDetails(
    worker: WorkerInfo,
    formatTime: (Long) -> String,
) {
    val style = MaterialTheme.typography.bodySmall
    val color = MaterialTheme.colorScheme.onSurfaceVariant

    Column {
        worker.nextRunMillis?.let { millis ->
            Text(text = stringResource(R.string.worker_next_run, formatTime(millis)), style = style, color = color)
            Text(text = stringResource(R.string.worker_attempt, worker.attempt), style = style, color = color)
        }

        if (worker.tags.isNotEmpty()) {
            Text(text = stringResource(R.string.worker_tags, worker.tags.joinToString()), style = style, color = color)
        }

        Text(text = stringResource(R.string.worker_id, worker.id), style = style, color = color)
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun WorkerActions(
    worker: WorkerInfo,
    onRun: () -> Unit,
    onCancel: () -> Unit,
) {
    if (!worker.isRunnable && !worker.isCancellable) return

    val spacing = LocalTachiSpacing.current

    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(spacing.small),
        modifier = Modifier.padding(top = spacing.small),
    ) {
        if (worker.isRunnable) {
            TachiOutlinedButton(
                onClick = onRun,
                // Narrower than the dialogs' padding, so both fit a row at large text.
                contentPadding = ButtonDefaults.contentPaddingFor(ButtonDefaults.MinHeight),
                modifier = Modifier.heightIn(min = TachiTokens.TouchTarget).testTag(WORKER_RUN_TAG),
            ) {
                Text(text = stringResource(R.string.worker_run))
            }
        }

        if (worker.isCancellable) {
            TachiOutlinedButton(
                onClick = onCancel,
                contentPadding = ButtonDefaults.contentPaddingFor(ButtonDefaults.MinHeight),
                modifier = Modifier.heightIn(min = TachiTokens.TouchTarget).testTag(WORKER_CANCEL_TAG),
            ) {
                Text(text = stringResource(R.string.worker_cancel))
            }
        }
    }
}

@Composable
@ReadOnlyComposable
private fun WorkerState.color(): Color =
    when (this) {
        WorkerState.RUNNING, WorkerState.SUCCEEDED -> MaterialTheme.colorScheme.primary
        WorkerState.FAILED -> MaterialTheme.colorScheme.error
        WorkerState.ENQUEUED, WorkerState.BLOCKED, WorkerState.CANCELLED -> MaterialTheme.colorScheme.onSurfaceVariant
    }
