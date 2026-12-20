package eu.kanade.tachiyomi.feature.more.screens

import android.content.ClipData
import android.os.Build
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.res.stringResource
import eu.kanade.tachiyomi.feature.more.MoreLinks
import eu.kanade.tachiyomi.feature.more.R
import eu.kanade.tachiyomi.feature.more.components.AboutLinksRow
import eu.kanade.tachiyomi.feature.more.components.MoreRow
import eu.kanade.tachiyomi.feature.more.components.MoreTopBar
import eu.kanade.tachiyomi.feature.more.state.AboutInfo
import eu.kanade.tachiyomi.feature.more.state.clipboardText
import kotlinx.coroutines.launch

/**
 * J2K's About screen. Links open in the browser through [onLinkClick]; [onLicensesClick] opens the licenses. The
 * version row copies this build's debug info.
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
    isCheckingForUpdates: Boolean = false,
) {
    val snackbars = remember { SnackbarHostState() }
    val onCopyInfo = rememberCopyAboutInfo(info = info, snackbars = snackbars)

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = { MoreTopBar(title = stringResource(R.string.more_about), onBack = onBack) },
        snackbarHost = { SnackbarHost(snackbars) },
    ) { padding ->
        LazyColumn(modifier = Modifier.fillMaxSize().padding(padding)) {
            buildItems(
                info = info,
                onLinkClick = onLinkClick,
                onCheckForUpdates = onCheckForUpdates,
                onVersionClick = onCopyInfo,
                isCheckingForUpdates = isCheckingForUpdates,
            )
            linkItems(onLinkClick = onLinkClick, onLicensesClick = onLicensesClick)
        }
    }
}

@Suppress("LongParameterList") // The build facts, the update check and the version copy row mirror J2K's About rows.
private fun LazyListScope.buildItems(
    info: AboutInfo,
    onLinkClick: (String) -> Unit,
    onCheckForUpdates: () -> Unit,
    onVersionClick: () -> Unit,
    isCheckingForUpdates: Boolean,
) {
    item {
        MoreRow(
            icon = R.drawable.ic_more_new_releases_outline_24dp,
            title = stringResource(R.string.about_whats_new),
            onClick = { onLinkClick(MoreLinks.RELEASES) },
        )
    }

    item {
        MoreRow(
            icon = R.drawable.ic_more_download_24dp,
            title = stringResource(R.string.about_check_updates),
            summary = if (isCheckingForUpdates) stringResource(R.string.about_checking_updates) else null,
            onClick = onCheckForUpdates.takeUnless { isCheckingForUpdates },
        )
    }

    item {
        MoreRow(
            icon = R.drawable.ic_more_info_outline_24dp,
            title = stringResource(R.string.about_version),
            summary =
                info.shortCommit?.let { commit ->
                    stringResource(R.string.about_version_commit_value, info.versionName, info.buildType, commit)
                } ?: stringResource(R.string.about_version_value, info.versionName, info.buildType),
            onClick = onVersionClick,
        )
    }

    info.buildTime?.let { buildTime ->
        item {
            MoreRow(
                icon = R.drawable.ic_more_settings_24dp,
                title = stringResource(R.string.about_build_time),
                summary = buildTime,
                onClick = null,
            )
        }
    }
}

private fun LazyListScope.linkItems(
    onLinkClick: (String) -> Unit,
    onLicensesClick: () -> Unit,
) {
    item { HorizontalDivider() }
    item {
        MoreRow(
            icon = R.drawable.ic_more_translate_24dp,
            title = stringResource(R.string.about_help_translate),
            onClick = { onLinkClick(MoreLinks.TRANSLATE) },
        )
    }

    item {
        MoreRow(
            icon = R.drawable.ic_more_translate_24dp,
            title = stringResource(R.string.about_helpful_translation_links),
            onClick = { onLinkClick(MoreLinks.HELPFUL_TRANSLATION) },
        )
    }

    item {
        MoreRow(
            icon = R.drawable.ic_more_github_24dp,
            title = stringResource(R.string.about_github),
            summary = MoreLinks.REPOSITORY.removePrefix("https://"),
            onClick = { onLinkClick(MoreLinks.REPOSITORY) },
        )
    }

    item {
        MoreRow(
            icon = R.drawable.ic_more_bug_report_24dp,
            title = stringResource(R.string.about_issues),
            onClick = { onLinkClick(MoreLinks.ISSUES) },
        )
    }

    item {
        MoreRow(
            icon = R.drawable.ic_more_license_24dp,
            title = stringResource(R.string.about_open_source_licenses),
            onClick = onLicensesClick,
        )
    }

    item { AboutLinksRow(onLinkClick = onLinkClick) }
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
