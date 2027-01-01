package eu.kanade.tachiyomi.feature.more.screens

import android.content.ClipData
import android.os.Build
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.res.stringResource
import eu.kanade.tachiyomi.core.designsystem.theme.LocalTachiSpacing
import eu.kanade.tachiyomi.core.ui.components.TachiCardGroups
import eu.kanade.tachiyomi.core.ui.components.TachiLargeScaffold
import eu.kanade.tachiyomi.core.ui.components.TachiLoadingIndicator
import eu.kanade.tachiyomi.core.ui.components.TachiSnackbarHost
import eu.kanade.tachiyomi.core.ui.components.onlyBottom
import eu.kanade.tachiyomi.core.ui.components.withoutBottom
import eu.kanade.tachiyomi.feature.more.MoreLinks
import eu.kanade.tachiyomi.feature.more.R
import eu.kanade.tachiyomi.feature.more.components.AboutLinksRow
import eu.kanade.tachiyomi.feature.more.components.MoreBackButton
import eu.kanade.tachiyomi.feature.more.components.MoreRow
import eu.kanade.tachiyomi.feature.more.state.AboutInfo
import eu.kanade.tachiyomi.feature.more.state.UpdateCheckStatus
import eu.kanade.tachiyomi.feature.more.state.clipboardText
import kotlinx.coroutines.launch

/**
 * J2K's About screen. Links open in the browser through [onLinkClick]; [onLicensesClick] opens the licenses. The
 * version row copies this build's debug info. [updateSettings] holds the app's update settings, which belong to another
 * feature.
 */
@Suppress("LongParameterList") // The update check's action and its running state are two of J2K's rows.
@Composable
fun AboutContent(
    info: AboutInfo,
    onLinkClick: (String) -> Unit,
    onCheckForUpdates: () -> Unit,
    onLicensesClick: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    updateCheck: UpdateCheckStatus = UpdateCheckStatus.IDLE,
    updateSettings: @Composable () -> Unit = {},
) {
    val snackbars = remember { SnackbarHostState() }
    val onCopyInfo = rememberCopyAboutInfo(info = info, snackbars = snackbars)

    TachiLargeScaffold(
        title = stringResource(R.string.more_about),
        navigationIcon = { MoreBackButton(onBack = onBack) },
        modifier = modifier.fillMaxSize(),
        snackbarHost = { TachiSnackbarHost(snackbars) },
    ) { padding ->
        LazyColumn(
            modifier = Modifier.padding(padding.withoutBottom()).fillMaxSize(),
            contentPadding = padding.onlyBottom(),
        ) {
            item {
                TachiCardGroups {
                    BuildItems(
                        info = info,
                        onLinkClick = onLinkClick,
                        onCheckForUpdates = onCheckForUpdates,
                        onVersionClick = onCopyInfo,
                        updateCheck = updateCheck,
                    )
                }

                // One item, so a settings search can scroll to an update row that is still off screen.
                updateSettings()

                TachiCardGroups {
                    LinkItems(onLinkClick = onLinkClick, onLicensesClick = onLicensesClick)
                }
            }

            item { AboutLinksRow(onLinkClick = onLinkClick) }
        }
    }
}

@Suppress("LongParameterList") // The build facts, the update check and the version copy row mirror J2K's About rows.
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun BuildItems(
    info: AboutInfo,
    onLinkClick: (String) -> Unit,
    onCheckForUpdates: () -> Unit,
    onVersionClick: () -> Unit,
    updateCheck: UpdateCheckStatus,
) {
    MoreRow(
        icon = R.drawable.ic_more_new_releases_outline_24dp,
        title = stringResource(R.string.about_whats_new),
        onClick = { onLinkClick(MoreLinks.RELEASES) },
    )

    MoreRow(
        icon = R.drawable.ic_more_download_24dp,
        title = stringResource(R.string.about_check_updates),
        summary = updateCheck.summary(),
        onClick = onCheckForUpdates.takeUnless { updateCheck == UpdateCheckStatus.CHECKING },
        trailing =
            if (updateCheck == UpdateCheckStatus.CHECKING) {
                { TachiLoadingIndicator(modifier = Modifier.size(LocalTachiSpacing.current.control)) }
            } else {
                null
            },
    )

    MoreRow(
        icon = R.drawable.ic_more_info_outline_24dp,
        title = stringResource(R.string.about_version),
        summary = info.versionLabel,
        onClick = onVersionClick,
    )

    info.buildTime?.let { buildTime ->
        MoreRow(
            icon = R.drawable.ic_more_settings_24dp,
            title = stringResource(R.string.about_build_time),
            summary = buildTime,
            onClick = null,
        )
    }
}

@Composable
@ReadOnlyComposable
private fun UpdateCheckStatus.summary(): String? =
    when (this) {
        UpdateCheckStatus.IDLE -> null
        UpdateCheckStatus.CHECKING -> stringResource(R.string.about_checking_updates)
        UpdateCheckStatus.UP_TO_DATE -> stringResource(R.string.about_up_to_date)
        UpdateCheckStatus.FAILED -> stringResource(R.string.about_check_failed)
        UpdateCheckStatus.RATE_LIMITED -> stringResource(R.string.about_check_rate_limited)
    }

@Composable
private fun LinkItems(
    onLinkClick: (String) -> Unit,
    onLicensesClick: () -> Unit,
) {
    MoreRow(
        icon = R.drawable.ic_more_translate_24dp,
        title = stringResource(R.string.about_help_translate),
        onClick = { onLinkClick(MoreLinks.TRANSLATE) },
    )

    MoreRow(
        icon = R.drawable.ic_more_link_24dp,
        title = stringResource(R.string.about_helpful_translation_links),
        onClick = { onLinkClick(MoreLinks.HELPFUL_TRANSLATION) },
    )

    MoreRow(
        icon = R.drawable.ic_more_github_24dp,
        title = stringResource(R.string.about_github),
        summary = MoreLinks.REPOSITORY.removePrefix("https://"),
        onClick = { onLinkClick(MoreLinks.REPOSITORY) },
    )

    MoreRow(
        icon = R.drawable.ic_more_bug_report_24dp,
        title = stringResource(R.string.about_issues),
        onClick = { onLinkClick(MoreLinks.ISSUES) },
    )

    MoreRow(
        icon = R.drawable.ic_more_license_24dp,
        title = stringResource(R.string.about_open_source_licenses),
        onClick = onLicensesClick,
    )
}

@Composable
private fun rememberCopyAboutInfo(
    info: AboutInfo,
    snackbars: SnackbarHostState,
): () -> Unit {
    val clipboard = LocalClipboard.current
    val scope = rememberCoroutineScope()
    val appInfo = stringResource(R.string.about_app_info)
    val copied = stringResource(R.string.about_copied_to_clipboard, appInfo)
    val text = remember(info) { info.clipboardText() }

    return remember(clipboard, scope, appInfo, copied, text) {
        {
            scope.launch {
                clipboard.setClipEntry(ClipEntry(ClipData.newPlainText(appInfo, text)))

                // Android 13 and later show their own confirmation for a copy.
                if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
                    snackbars.showSnackbar(copied)
                }
            }
        }
    }
}
