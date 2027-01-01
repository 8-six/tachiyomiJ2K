package eu.kanade.tachiyomi.feature.browse.screens

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.core.ui.components.DelayedLoadingState
import eu.kanade.tachiyomi.core.ui.components.EmptyState
import eu.kanade.tachiyomi.core.ui.components.TachiScaffold
import eu.kanade.tachiyomi.core.ui.components.TachiSnackbarHost
import eu.kanade.tachiyomi.core.ui.components.onlyBottom
import eu.kanade.tachiyomi.core.ui.components.tachiCardRow
import eu.kanade.tachiyomi.core.ui.components.tachiRowMotion
import eu.kanade.tachiyomi.core.ui.components.withoutBottom
import eu.kanade.tachiyomi.domain.browse.SourceSettingItem
import eu.kanade.tachiyomi.domain.browse.SourceSettingOption
import eu.kanade.tachiyomi.feature.browse.R
import eu.kanade.tachiyomi.feature.browse.components.BrowseBackTopBar
import eu.kanade.tachiyomi.feature.browse.components.SourceSettingDialog
import eu.kanade.tachiyomi.feature.browse.components.SourceSettingRow
import eu.kanade.tachiyomi.feature.browse.state.SourceSettingsEvent
import eu.kanade.tachiyomi.feature.browse.state.SourceSettingsNotice
import eu.kanade.tachiyomi.feature.browse.state.SourceSettingsUiState
import eu.kanade.tachiyomi.feature.browse.state.SourceSettingsViewModel
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext

const val SOURCE_SETTINGS_SCREEN_TAG = "source_settings_screen"

/** The tag of a setting's row. */
fun sourceSettingTag(key: String): String = "source_setting_$key"

/** The settings of the source named [title]. */
@Composable
fun SourceSettingsScreen(
    viewModel: SourceSettingsViewModel,
    title: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    SourceSettingsContent(
        state = state,
        title = title,
        onEvent = viewModel::onEvent,
        onBack = onBack,
        modifier = modifier,
    )
}

@Composable
fun SourceSettingsContent(
    state: SourceSettingsUiState,
    title: String,
    onEvent: (SourceSettingsEvent) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val snackbar = remember { SnackbarHostState() }
    val resources = LocalResources.current
    val latestOnEvent by rememberUpdatedState(onEvent)

    LaunchedEffect(state.notice) {
        if (state.notice == SourceSettingsNotice.SAVE_FAILED) {
            latestOnEvent(SourceSettingsEvent.NoticeShown)
            withContext(NonCancellable) {
                snackbar.showSnackbar(resources.getString(R.string.source_settings_save_failed))
            }
        }
    }

    TachiScaffold(
        modifier = modifier.testTag(SOURCE_SETTINGS_SCREEN_TAG),
        topBar = { BrowseBackTopBar(title = title, onBack = onBack) },
        snackbarHost = { TachiSnackbarHost(snackbar) },
    ) { padding ->
        when {
            state.isLoading -> {
                DelayedLoadingState(modifier = Modifier.padding(padding).fillMaxSize())
            }

            state.isUnavailable -> {
                EmptyState(
                    title = stringResource(R.string.source_settings_unavailable),
                    modifier = Modifier.padding(padding).fillMaxSize(),
                )
            }

            state.items.isEmpty() -> {
                EmptyState(
                    title = stringResource(R.string.source_settings_empty),
                    modifier = Modifier.padding(padding).fillMaxSize(),
                )
            }

            else -> {
                LazyColumn(
                    modifier = Modifier.padding(padding.withoutBottom()).fillMaxSize(),
                    contentPadding = padding.onlyBottom(),
                ) {
                    itemsIndexed(items = state.items, key = { _, item -> item.key }) { index, item ->
                        SourceSettingRow(
                            item = item,
                            onEvent = onEvent,
                            modifier =
                                tachiRowMotion()
                                    .tachiCardRow(isFirst = index == 0, isLast = index == state.items.lastIndex)
                                    .testTag(sourceSettingTag(item.key)),
                        )
                    }
                }
            }
        }
    }

    state.dialogItem?.let { item -> SourceSettingDialog(item = item, onEvent = onEvent) }
}

@Preview
@Composable
private fun SourceSettingsContentPreview() {
    TachiTheme(dynamicColor = false) {
        SourceSettingsContent(
            state =
                SourceSettingsUiState(
                    isLoading = false,
                    items =
                        listOf(
                            SourceSettingItem.Switch(key = "nsfw", title = "Show adult titles", isChecked = true),
                            SourceSettingItem.Select(
                                key = "quality",
                                title = "Image quality",
                                options = listOf(SourceSettingOption(label = "Original", value = "high")),
                                value = "high",
                            ),
                        ),
                ),
            title = "MangaDex",
            onEvent = {},
            onBack = {},
        )
    }
}
