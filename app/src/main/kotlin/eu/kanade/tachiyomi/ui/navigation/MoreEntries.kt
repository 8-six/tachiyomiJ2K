package eu.kanade.tachiyomi.ui.navigation

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import eu.kanade.tachiyomi.BuildConfig
import eu.kanade.tachiyomi.di.AppGraph
import eu.kanade.tachiyomi.feature.more.MoreGraph
import eu.kanade.tachiyomi.feature.more.MoreLinks
import eu.kanade.tachiyomi.feature.more.components.MoreMenuItems
import eu.kanade.tachiyomi.feature.more.screens.AboutContent
import eu.kanade.tachiyomi.feature.more.screens.MoreActions
import eu.kanade.tachiyomi.feature.more.screens.StatsContent
import eu.kanade.tachiyomi.feature.more.state.AboutInfo
import eu.kanade.tachiyomi.feature.more.state.MoreViewModel
import eu.kanade.tachiyomi.feature.more.state.formatBuildTime

private val ABOUT_INFO =
    AboutInfo(
        versionName = BuildConfig.VERSION_NAME,
        buildType = BuildConfig.BUILD_TYPE,
        buildTime = formatBuildTime(BuildConfig.BUILD_TIME),
    )

internal fun EntryProviderScope<NavKey>.moreEntries(
    graph: AppGraph,
    onBack: () -> Unit,
) {
    entry<StatsRoute> {
        val viewModel = viewModel { (graph as MoreGraph).statsViewModel }
        val state by viewModel.state.collectAsStateWithLifecycle()

        StatsContent(
            state = state,
            onRetry = viewModel::retry,
            onBack = onBack,
            modifier = Modifier.fillMaxSize(),
        )
    }

    entry<AboutRoute> {
        AppAboutPage(onBack = onBack, modifier = Modifier.fillMaxSize())
    }
}

/** The About page with this build's version; links open in the browser. */
@Composable
internal fun AppAboutPage(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val uriHandler = LocalUriHandler.current

    AboutContent(info = ABOUT_INFO, onLinkClick = uriHandler::openUri, onBack = onBack, modifier = modifier)
}

/** J2K's overflow menu of the main tabs, for a tab's DropdownMenu; [onDismiss] closes that menu. */
@Composable
internal fun MainOverflowItems(
    graph: AppGraph,
    backStack: NavBackStack<NavKey>,
    onDismiss: () -> Unit,
    // Created when the menu first opens, so the library tab does not build it up front.
    viewModel: MoreViewModel = viewModel { (graph as MoreGraph).moreViewModel },
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val uriHandler = LocalUriHandler.current
    val actions =
        MoreActions(
            onIncognitoChange = viewModel::setIncognito,
            onDownloadsClick = { backStack.add(DownloadsRoute) },
            onCategoriesClick = { backStack.add(CategoriesRoute()) },
            onStatisticsClick = { backStack.add(StatsRoute) },
            onSettingsClick = { backStack.add(SettingsRoute()) },
            onAboutClick = { backStack.add(AboutRoute) },
            onHelpClick = { uriHandler.openUri(MoreLinks.HELP) },
        )

    MoreMenuItems(state = state, actions = actions, onDismiss = onDismiss)
}
