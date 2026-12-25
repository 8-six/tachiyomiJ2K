package eu.kanade.tachiyomi.feature.settings.screens

import android.content.ClipData
import android.os.Build
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import eu.kanade.tachiyomi.core.designsystem.theme.LocalTachiSpacing
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTokens
import eu.kanade.tachiyomi.core.ui.components.TachiIconButton
import eu.kanade.tachiyomi.core.ui.components.TachiLoadingIndicator
import eu.kanade.tachiyomi.core.ui.components.TachiScaffold
import eu.kanade.tachiyomi.core.ui.components.TachiSectionTitle
import eu.kanade.tachiyomi.core.ui.components.TachiSnackbarHost
import eu.kanade.tachiyomi.core.ui.components.TachiTooltip
import eu.kanade.tachiyomi.core.ui.components.TachiTopBar
import eu.kanade.tachiyomi.feature.settings.R
import eu.kanade.tachiyomi.feature.settings.components.SettingsBackButton
import eu.kanade.tachiyomi.feature.settings.components.WorkerActionDialog
import eu.kanade.tachiyomi.feature.settings.components.WorkerInfoCard
import eu.kanade.tachiyomi.feature.settings.components.titleRes
import eu.kanade.tachiyomi.feature.settings.state.WorkerGroup
import eu.kanade.tachiyomi.feature.settings.state.WorkerInfo
import eu.kanade.tachiyomi.feature.settings.state.WorkerInfoEvent
import eu.kanade.tachiyomi.feature.settings.state.WorkerInfoNotice
import eu.kanade.tachiyomi.feature.settings.state.WorkerInfoUiState
import eu.kanade.tachiyomi.feature.settings.state.WorkerKind
import eu.kanade.tachiyomi.feature.settings.state.WorkerState
import eu.kanade.tachiyomi.feature.settings.state.workerInfoText
import eu.kanade.tachiyomi.feature.settings.state.workersIn
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.DateFormat
import java.util.Date

/**
 * J2K's WorkerInfoController: the app's WorkManager works by group (queued, finished, running), each with its state
 * and next run, and a copy of the lot for a bug report. Running or cancelling one asks first.
 */
@Composable
fun WorkerInfoScreen(
    state: WorkerInfoUiState,
    onEvent: (WorkerInfoEvent) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val snackbars = remember { SnackbarHostState() }
    val formatTime = rememberTimeFormat()

    WorkerNoticeEffect(notice = state.notice, snackbars = snackbars, onEvent = onEvent)

    TachiScaffold(
        modifier = modifier,
        topBar = {
            WorkerInfoTopBar(
                copyText = { workerInfoText(state = state, formatTime = formatTime) },
                snackbars = snackbars,
                onBack = onBack,
            )
        },
        snackbarHost = { TachiSnackbarHost(snackbars) },
    ) { padding ->
        if (state.isLoading) {
            WorkerInfoLoading(modifier = Modifier.fillMaxSize().padding(padding))
        } else {
            WorkerInfoList(state = state, formatTime = formatTime, onEvent = onEvent, padding = padding)
        }
    }

    state.pendingAction?.let { action -> WorkerActionDialog(action = action, onEvent = onEvent) }
}

@Composable
private fun rememberTimeFormat(): (Long) -> String {
    val locale = LocalConfiguration.current.locales[0]

    return remember(locale) {
        val format = DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT, locale)
        val formatTime: (Long) -> String = { millis -> format.format(Date(millis)) }

        formatTime
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun WorkerInfoTopBar(
    copyText: () -> String,
    snackbars: SnackbarHostState,
    onBack: () -> Unit,
) {
    val clipboard = LocalClipboard.current
    val resources = LocalResources.current
    val scope = rememberCoroutineScope()

    TachiTopBar(
        title = {
            Text(text = stringResource(R.string.worker_info), maxLines = 2, overflow = TextOverflow.Ellipsis)
        },
        navigationIcon = { SettingsBackButton(onBack = onBack) },
        actions = {
            TachiTooltip(label = stringResource(R.string.worker_copy)) {
                TachiIconButton(
                    onClick = {
                        val text = copyText()

                        scope.launch {
                            clipboard.setClipEntry(ClipEntry(ClipData.newPlainText("Worker info", text)))

                            // Android 13 shows its own confirmation for a copy.
                            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
                                snackbars.showSnackbar(resources.getString(R.string.copied_to_clipboard))
                            }
                        }
                    },
                    modifier = Modifier.size(TachiTokens.TouchTarget),
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_content_copy_24dp),
                        contentDescription = stringResource(R.string.worker_copy),
                    )
                }
            }
        },
    )
}

@Composable
private fun WorkerNoticeEffect(
    notice: WorkerInfoNotice?,
    snackbars: SnackbarHostState,
    onEvent: (WorkerInfoEvent) -> Unit,
) {
    val resources = LocalResources.current
    val currentOnEvent by rememberUpdatedState(onEvent)

    LaunchedEffect(notice) {
        notice?.let { shown ->
            val message =
                when (shown) {
                    WorkerInfoNotice.STARTED -> R.string.worker_started
                    WorkerInfoNotice.NOT_STARTED -> R.string.worker_not_started
                    WorkerInfoNotice.CANCELLED -> R.string.worker_cancelled
                }

            currentOnEvent(WorkerInfoEvent.NoticeShown)
            withContext(NonCancellable) {
                snackbars.showSnackbar(resources.getString(message))
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun WorkerInfoLoading(modifier: Modifier = Modifier) {
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        TachiLoadingIndicator()
    }
}

@Composable
private fun WorkerInfoList(
    state: WorkerInfoUiState,
    formatTime: (Long) -> String,
    onEvent: (WorkerInfoEvent) -> Unit,
    padding: PaddingValues,
) {
    val spacing = LocalTachiSpacing.current

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding =
            PaddingValues(
                top = padding.calculateTopPadding(),
                bottom = padding.calculateBottomPadding() + spacing.medium,
            ),
        verticalArrangement = Arrangement.spacedBy(spacing.small),
    ) {
        WorkerGroup.entries.forEach { group ->
            workerGroup(
                group = group,
                workers = state.workersIn(group),
                formatTime = formatTime,
                onEvent = onEvent,
            )
        }
    }
}

private fun LazyListScope.workerGroup(
    group: WorkerGroup,
    workers: List<WorkerInfo>,
    formatTime: (Long) -> String,
    onEvent: (WorkerInfoEvent) -> Unit,
) {
    item(key = group.name, contentType = "header") {
        TachiSectionTitle(title = stringResource(group.titleRes), modifier = Modifier.animateItem())
    }

    if (workers.isEmpty()) {
        item(key = "${group.name}_none", contentType = "none") {
            Text(
                text = stringResource(R.string.worker_none),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = TachiTokens.ListHorizontalMargin * 2)
                        .animateItem(),
            )
        }
    }

    items(items = workers, key = WorkerInfo::id, contentType = { "worker" }) { worker ->
        WorkerInfoCard(
            worker = worker,
            formatTime = formatTime,
            onRun = { onEvent(WorkerInfoEvent.RunRequested(worker)) },
            onCancel = { onEvent(WorkerInfoEvent.CancelRequested(worker)) },
            modifier = Modifier.padding(horizontal = TachiTokens.ListHorizontalMargin).animateItem(),
        )
    }
}

@Preview
@Composable
private fun WorkerInfoScreenPreview() {
    TachiTheme(dynamicColor = false) {
        WorkerInfoScreen(
            state =
                WorkerInfoUiState(
                    isLoading = false,
                    workers =
                        listOf(
                            WorkerInfo(
                                id = "4f6c",
                                kind = WorkerKind.LIBRARY_UPDATE,
                                state = WorkerState.ENQUEUED,
                                tags = listOf("library_update"),
                                nextRunMillis = 0L,
                                isRunnable = true,
                            ),
                            WorkerInfo(id = "9a1e", kind = WorkerKind.DOWNLOADS, state = WorkerState.RUNNING),
                        ),
                ),
            onEvent = {},
            onBack = {},
        )
    }
}
