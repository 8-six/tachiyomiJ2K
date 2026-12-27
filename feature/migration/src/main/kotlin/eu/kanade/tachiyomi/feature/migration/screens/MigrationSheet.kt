package eu.kanade.tachiyomi.feature.migration.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.snap
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SheetValue
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.IntSize
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import eu.kanade.tachiyomi.core.designsystem.theme.LocalReduceMotion
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTokens
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.core.ui.components.EmptyState
import eu.kanade.tachiyomi.core.ui.components.LoadingState
import eu.kanade.tachiyomi.core.ui.components.TachiIconButton
import eu.kanade.tachiyomi.core.ui.components.TachiModalBottomSheet
import eu.kanade.tachiyomi.core.ui.components.TachiSheetHeader
import eu.kanade.tachiyomi.feature.migration.R
import eu.kanade.tachiyomi.feature.migration.overlays.MigrationSourceMatchMenu
import eu.kanade.tachiyomi.feature.migration.state.MigrationEvent
import eu.kanade.tachiyomi.feature.migration.state.MigrationOptions
import eu.kanade.tachiyomi.feature.migration.state.MigrationOptionsEvent
import eu.kanade.tachiyomi.feature.migration.state.MigrationPage
import eu.kanade.tachiyomi.feature.migration.state.MigrationPlanSummary
import eu.kanade.tachiyomi.feature.migration.state.MigrationReceipt
import eu.kanade.tachiyomi.feature.migration.state.MigrationSide
import eu.kanade.tachiyomi.feature.migration.state.MigrationUiState
import eu.kanade.tachiyomi.feature.migration.state.MigrationViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive

const val MIGRATION_SHEET_TAG = "migration_sheet"

private const val TALL_PAGE = 0.9f

/**
 * J2K's migration of one work, in a sheet over the page it was asked from. [onMigrate] is told the work's new place
 * once the sheet has closed.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MigrationSheet(
    viewModel: MigrationViewModel,
    onMigrate: (MigrationReceipt) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val isApplying by rememberUpdatedState(state.isApplying)
    val latestOnMigrate by rememberUpdatedState(onMigrate)
    val sheet =
        rememberBottomSheetState(
            initialValue = SheetValue.Hidden,
            enabledValues = remember { setOf(SheetValue.Hidden, SheetValue.Expanded) },
            // The sheet stays while the work moves, so its end is seen.
            confirmValueChange = { target -> target != SheetValue.Hidden || !isApplying },
        )

    // A swipe as the sheet leaves by itself still ends on the new page.
    val leave = { state.receipt?.let(onMigrate) ?: onDismiss() }

    TachiModalBottomSheet(onDismissRequest = leave, sheetState = sheet, modifier = modifier) {
        MigrationSheetContent(state = state, onEvent = viewModel::onEvent)
    }

    LaunchedEffect(state.receipt) {
        state.receipt?.let { receipt ->
            try {
                sheet.hide()
            } catch (_: CancellationException) {
                // A swipe took the sheet over; only a page that is gone stops here.
                currentCoroutineContext().ensureActive()
            }

            latestOnMigrate(receipt)
        }
    }
}

@Composable
fun MigrationSheetContent(
    state: MigrationUiState,
    onEvent: (MigrationEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val isReduced = LocalReduceMotion.current
    val sizeSpec = if (isReduced) snap() else MaterialTheme.motionScheme.defaultSpatialSpec<IntSize>()

    BackHandler(enabled = state.page != MigrationPage.WORKS) {
        val previous =
            if (state.page == MigrationPage.SOURCES) MigrationPage.DESTINATIONS else MigrationPage.WORKS

        onEvent(MigrationEvent.PageOpened(previous))
    }

    // The sheet slides to the height of what it shows: the pages swap in place and only this box grows.
    Box(modifier = modifier.fillMaxWidth().animateContentSize(sizeSpec).testTag(MIGRATION_SHEET_TAG)) {
        AnimatedContent(
            targetState = state,
            contentKey = { shown -> shown.page },
            transitionSpec = {
                val swap =
                    if (isReduced) {
                        fadeIn(snap()) togetherWith fadeOut(snap())
                    } else {
                        fadeIn() togetherWith fadeOut()
                    }

                swap using SizeTransform(clip = false) { _, _ -> snap() }
            },
            label = "migration page",
        ) { shown ->
            SheetPage(state = shown, onEvent = onEvent)
        }
    }

    MigrationConfirmDialog(state = state, onEvent = onEvent)
}

@Composable
private fun SheetPage(
    state: MigrationUiState,
    onEvent: (MigrationEvent) -> Unit,
) {
    val work = state.work

    when {
        state.isMissing -> {
            EmptyState(title = stringResource(R.string.migration_missing))
        }

        work == null -> {
            LoadingState(label = stringResource(R.string.migration_loading))
        }

        state.page == MigrationPage.WORKS -> {
            MigrationWorksPage(state = state, work = work, onEvent = onEvent)
        }

        state.page == MigrationPage.DESTINATIONS -> {
            MigrationDestinationsPage(
                state = state,
                onEvent = onEvent,
                modifier = Modifier.fillMaxHeight(TALL_PAGE),
            )
        }

        else -> {
            MigrationSourcesPage(
                options = state.options,
                onEvent = onEvent,
                modifier = Modifier.fillMaxHeight(TALL_PAGE),
            )
        }
    }
}

@Composable
private fun MigrationSourcesPage(
    options: MigrationOptions,
    onEvent: (MigrationEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier) {
        TachiSheetHeader(
            title = stringResource(R.string.migration_choose_sources),
            edge = TachiTokens.ListHorizontalMargin,
            navigation = {
                TachiIconButton(
                    icon = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = stringResource(R.string.migration_back),
                    onClick = { onEvent(MigrationEvent.PageOpened(MigrationPage.DESTINATIONS)) },
                )
            },
            actions = {
                if (options.sources.isNotEmpty()) {
                    MigrationSourceMatchMenu(
                        onSelect = { match ->
                            onEvent(MigrationEvent.Options(MigrationOptionsEvent.SourcesMatched(match)))
                        },
                    )
                }
            },
        )
        MigrationOptionsPane(
            options = options,
            onEvent = { event -> onEvent(MigrationEvent.Options(event)) },
            onStart = { onEvent(MigrationEvent.StartClicked) },
            contentPadding = PaddingValues(),
            isForBatch = false,
        )
    }
}

@Preview
@Composable
private fun MigrationSheetPreview() {
    TachiTheme(dynamicColor = false) {
        MigrationSheetContent(
            state =
                MigrationUiState(
                    isLoading = false,
                    work =
                        MigrationSide(
                            key = WorkKey(sourceId = 1L, path = "/old"),
                            title = "Blue Period",
                            sourceName = "MangaDex",
                            chapterCount = 48,
                            readCount = 40,
                        ),
                    destination =
                        MigrationSide(
                            key = WorkKey(sourceId = 2L, path = "/new"),
                            title = "Blue Period",
                            sourceName = "MangaPlus",
                            chapterCount = 52,
                            readCount = 40,
                        ),
                    plan = MigrationPlanSummary(readCount = 40),
                ),
            onEvent = {},
        )
    }
}
