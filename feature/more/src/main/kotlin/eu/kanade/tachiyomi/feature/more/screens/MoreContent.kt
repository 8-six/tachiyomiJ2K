package eu.kanade.tachiyomi.feature.more.screens

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import eu.kanade.tachiyomi.feature.more.R
import eu.kanade.tachiyomi.feature.more.components.MoreRow
import eu.kanade.tachiyomi.feature.more.components.MoreTopBar
import eu.kanade.tachiyomi.feature.more.state.MoreUiState

const val MORE_INCOGNITO_TAG = "more_incognito"

/** J2K's overflow menu as a screen: incognito, then the library tools, settings, about and help. */
@Composable
fun MoreContent(
    state: MoreUiState,
    versionName: String,
    actions: MoreActions,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = { MoreTopBar(title = stringResource(R.string.more_title), onBack = onBack) },
    ) { padding ->
        LazyColumn(modifier = Modifier.fillMaxSize().padding(padding)) {
            item { IncognitoRow(isIncognito = state.isIncognito, onChange = actions.onIncognitoChange) }
            item { HorizontalDivider() }
            libraryItems(actions)
            item { HorizontalDivider() }
            appItems(versionName = versionName, actions = actions)
        }
    }
}

private fun LazyListScope.libraryItems(actions: MoreActions) {
    item {
        Entry(
            icon = R.drawable.ic_more_download_24dp,
            title = R.string.more_downloads,
            onClick = actions.onDownloadsClick,
        )
    }

    item {
        Entry(
            icon = R.drawable.ic_more_label_outline_24dp,
            title = R.string.more_categories,
            onClick = actions.onCategoriesClick,
        )
    }

    item {
        Entry(
            icon = R.drawable.ic_more_query_stats_24dp,
            title = R.string.more_statistics,
            onClick = actions.onStatisticsClick,
        )
    }
}

private fun LazyListScope.appItems(
    versionName: String,
    actions: MoreActions,
) {
    item {
        Entry(
            icon = R.drawable.ic_more_settings_24dp,
            title = R.string.more_settings,
            onClick = actions.onSettingsClick,
        )
    }

    item {
        MoreRow(
            icon = R.drawable.ic_more_info_outline_24dp,
            title = stringResource(R.string.more_about),
            summary = versionName,
            onClick = actions.onAboutClick,
        )
    }

    item {
        Entry(icon = R.drawable.ic_more_help_outline_24dp, title = R.string.more_help, onClick = actions.onHelpClick)
    }
}

@Composable
private fun IncognitoRow(
    isIncognito: Boolean,
    onChange: (Boolean) -> Unit,
) {
    MoreRow(
        icon = R.drawable.ic_more_incognito_24dp,
        title = stringResource(R.string.more_incognito),
        summary = stringResource(R.string.more_incognito_summary),
        onClick = null,
        trailing = { Switch(checked = isIncognito, onCheckedChange = null) },
        modifier =
            Modifier
                .testTag(MORE_INCOGNITO_TAG)
                .toggleable(value = isIncognito, role = Role.Switch, onValueChange = onChange),
    )
}

@Composable
private fun Entry(
    icon: Int,
    title: Int,
    onClick: () -> Unit,
) {
    MoreRow(icon = icon, title = stringResource(title), onClick = onClick)
}
