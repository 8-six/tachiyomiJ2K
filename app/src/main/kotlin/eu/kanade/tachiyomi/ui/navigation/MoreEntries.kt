package eu.kanade.tachiyomi.ui.navigation

import android.widget.Toast
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import com.mikepenz.aboutlibraries.ui.compose.android.produceLibraries
import eu.kanade.tachiyomi.BuildConfig
import eu.kanade.tachiyomi.R
import eu.kanade.tachiyomi.di.AppGraph
import eu.kanade.tachiyomi.feature.more.MoreGraph
import eu.kanade.tachiyomi.feature.more.MoreLinks
import eu.kanade.tachiyomi.feature.more.components.MoreMenuItems
import eu.kanade.tachiyomi.feature.more.screens.AboutContent
import eu.kanade.tachiyomi.feature.more.screens.LicensesContent
import eu.kanade.tachiyomi.feature.more.screens.MoreActions
import eu.kanade.tachiyomi.feature.more.screens.StatsContent
import eu.kanade.tachiyomi.feature.more.screens.StatsDetailsContent
import eu.kanade.tachiyomi.feature.more.state.AboutInfo
import eu.kanade.tachiyomi.feature.more.state.MoreViewModel
import eu.kanade.tachiyomi.feature.more.state.StatsDetailsEvent
import eu.kanade.tachiyomi.feature.more.state.formatBuildTime
import eu.kanade.tachiyomi.feature.settings.SettingsGraph
import eu.kanade.tachiyomi.feature.settings.screens.SettingsAppUpdateSection
import eu.kanade.tachiyomi.ui.updater.AppUpdateNotice
import eu.kanade.tachiyomi.ui.updater.AppUpdateViewModel

private val ABOUT_INFO =
    AboutInfo(
        versionName = BuildConfig.VERSION_NAME,
        buildType = BuildConfig.BUILD_TYPE,
        buildTime = formatBuildTime(BuildConfig.BUILD_TIME),
        commitSha = BuildConfig.COMMIT_SHA,
    )

internal fun EntryProviderScope<NavKey>.moreEntries(
    graph: AppGraph,
    backStack: NavBackStack<NavKey>,
    onBack: () -> Unit,
) {
    entry<StatsRoute> {
        val viewModel = viewModel { (graph as MoreGraph).statsViewModel }
        val state by viewModel.state.collectAsStateWithLifecycle()

        StatsContent(
            state = state,
            onRetry = viewModel::retry,
            onOpenDetails = { backStack.add(StatsDetailsRoute) },
            onBack = onBack,
            modifier = Modifier.fillMaxSize(),
        )
    }

    entry<StatsDetailsRoute> {
        val viewModel = viewModel { (graph as MoreGraph).statsDetailsViewModel }
        val state by viewModel.state.collectAsStateWithLifecycle()

        LifecycleResumeEffect(viewModel) {
            viewModel.onEvent(StatsDetailsEvent.Resumed)
            onPauseOrDispose {}
        }

        StatsDetailsContent(
            state = state,
            onEvent = viewModel::onEvent,
            onBack = onBack,
            onOpenWork = { key -> backStack.add(EntryRoute(sourceId = key.sourceId, path = key.path)) },
            onOpenLibrary = { title, scope -> backStack.add(FilteredLibraryRoute(title = title, scope = scope)) },
            modifier = Modifier.fillMaxSize(),
        )
    }

    entry<AboutRoute> {
        AppAboutPage(graph = graph, backStack = backStack, onBack = onBack, modifier = Modifier.fillMaxSize())
    }

    entry<LicensesRoute> {
        val libraries by produceLibraries(R.raw.aboutlibraries)

        LicensesContent(libraries = libraries, onBack = onBack, modifier = Modifier.fillMaxSize())
    }
}

/**
 * The About page with this build's version; links open in the browser and the licenses open on [backStack]. A found
 * update opens the main screen's dialog, which shares the update with this page's check. [highlightKey] is the update
 * setting a settings search opened; [info] is this build's, which a screenshot replaces.
 */
@Suppress("LongParameterList") // The page's navigation, the row a settings search can ask for and the build facts.
@Composable
internal fun AppAboutPage(
    graph: AppGraph,
    backStack: NavBackStack<NavKey>,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    highlightKey: String? = null,
    info: AboutInfo = ABOUT_INFO,
    updates: AppUpdateViewModel = viewModel { graph.appUpdateViewModel },
) {
    val uriHandler = LocalUriHandler.current
    val context = LocalContext.current
    val isChecking by updates.checkRunning.collectAsStateWithLifecycle()

    LaunchedEffect(updates) {
        updates.notices.collect { notice ->
            val text =
                when (notice) {
                    AppUpdateNotice.NoNewUpdate -> R.string.app_update_no_new
                    AppUpdateNotice.CheckFailed -> R.string.app_update_check_failed
                }

            // J2K answers with a toast, which stays readable when the user leaves the page.
            Toast.makeText(context, text, Toast.LENGTH_SHORT).show()
        }
    }

    AboutContent(
        info = info,
        onLinkClick = uriHandler::openUri,
        onCheckForUpdates = updates::checkNow,
        onLicensesClick = { backStack.add(LicensesRoute) },
        onBack = onBack,
        modifier = modifier,
        isCheckingForUpdates = isChecking,
        updateSettings = {
            SettingsAppUpdateSection(
                viewModel = viewModel { (graph as SettingsGraph).settingsViewModel },
                highlightKey = highlightKey,
            )
        },
    )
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
