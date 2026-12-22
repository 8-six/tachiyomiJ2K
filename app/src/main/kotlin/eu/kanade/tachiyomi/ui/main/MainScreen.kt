package eu.kanade.tachiyomi.ui.main

import android.annotation.SuppressLint
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.di.AppGraph
import eu.kanade.tachiyomi.locale.AppLocale
import eu.kanade.tachiyomi.ui.importlegacy.LegacyImportDialog
import eu.kanade.tachiyomi.ui.importlegacy.LegacyImportEvent
import eu.kanade.tachiyomi.ui.importlegacy.LegacyImportUiState
import eu.kanade.tachiyomi.ui.importlegacy.LegacyImportViewModel
import eu.kanade.tachiyomi.ui.navigation.TachiNavDisplay
import eu.kanade.tachiyomi.ui.security.LockGate
import eu.kanade.tachiyomi.ui.updater.AppUpdateDialog
import eu.kanade.tachiyomi.ui.updater.AppUpdateViewModel
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.MutableSharedFlow

// The shell hosts the import and update overlays above every destination, so it forwards their retained ViewModels.
@Suppress("ViewModelForwarding", "LongParameterList") // The lock state and its unlock come from the activity.
@SuppressLint("ComposeViewModelForwarding")
@Composable
fun MainScreen(
    graph: AppGraph,
    modifier: Modifier = Modifier,
    destinationRequests: MainDestinationRequests = remember { MainDestinationRequests() },
    isLocked: Boolean = false,
    onUnlock: () -> Unit = {},
    viewModel: MainViewModel = viewModel { graph.mainViewModel },
    legacyImportViewModel: LegacyImportViewModel = viewModel { graph.legacyImportViewModel },
    appUpdateViewModel: AppUpdateViewModel = viewModel { graph.appUpdateViewModel },
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val legacyImportState by legacyImportViewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val isSystemDark = isSystemInDarkTheme()
    val libraryReloadEvents =
        remember {
            MutableSharedFlow<Unit>(
                replay = 0,
                extraBufferCapacity = 1,
                onBufferOverflow = BufferOverflow.DROP_OLDEST,
            )
        }

    LaunchedEffect(legacyImportState) {
        if (legacyImportState is LegacyImportUiState.Done) {
            libraryReloadEvents.emit(Unit)
        }
    }

    SideEffect(state.appLanguage) {
        AppLocale.apply(
            context = context,
            language = state.appLanguage,
        )
    }

    DisplayScaleEffect(state.theme.displayScale)

    LifecycleResumeEffect(Unit) {
        if (!AppLocale.requiresRecreate()) {
            AppLocale.syncPlatformLocale(context = context)
        }

        onPauseOrDispose {}
    }

    TachiTheme(
        darkTheme = isSystemDark,
        theme = state.theme.activeTheme(systemDark = isSystemDark),
        nightMode = state.theme.nightMode,
        amoled = state.theme.isAmoled,
        contrast = state.theme.contrast,
        corners = state.theme.corners,
        font = state.theme.font,
        density = state.theme.density,
        reduceMotion = state.theme.isReduceMotion,
        animationSpeed = state.theme.animationSpeed / 100f,
    ) {
        // The lock covers the navigation without replacing it, so an unlock returns to the same screen.
        LockGate(isLocked = isLocked, onUnlock = onUnlock, modifier = modifier.fillMaxSize()) {
            Box(modifier = Modifier.fillMaxSize()) {
                TachiNavDisplay(
                    graph = graph,
                    state = state,
                    onEvent = viewModel::onEvent,
                    modifier = Modifier.fillMaxSize(),
                    onImportLegacy = { legacyImportViewModel.onEvent(LegacyImportEvent.OpenManually) },
                    libraryReloadEvents = libraryReloadEvents,
                    destinationRequests = destinationRequests.requests,
                )
                LegacyImportDialog(viewModel = legacyImportViewModel)
                AppUpdateDialog(viewModel = appUpdateViewModel)
            }
        }
    }
}
