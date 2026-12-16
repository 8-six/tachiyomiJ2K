package eu.kanade.tachiyomi.ui.main

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.di.AppGraph
import eu.kanade.tachiyomi.locale.AppLocale
import eu.kanade.tachiyomi.ui.navigation.TachiNavDisplay

@Composable
fun MainScreen(
    graph: AppGraph,
    modifier: Modifier = Modifier,
    viewModel: MainViewModel = viewModel { graph.mainViewModel },
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val isSystemDark = isSystemInDarkTheme()

    SideEffect(state.appLanguage) {
        AppLocale.apply(
            context = context,
            language = state.appLanguage,
        )
    }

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
    ) {
        TachiNavDisplay(
            graph = graph,
            state = state,
            onEvent = viewModel::onEvent,
            modifier = modifier,
        )
    }
}
