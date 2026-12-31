package eu.kanade.tachiyomi.feature.more.components

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import eu.kanade.tachiyomi.core.ui.components.TachiMenuDivider
import eu.kanade.tachiyomi.core.ui.components.TachiMenuItem
import eu.kanade.tachiyomi.core.ui.components.TachiSwitch
import eu.kanade.tachiyomi.feature.more.R
import eu.kanade.tachiyomi.feature.more.screens.MoreActions
import eu.kanade.tachiyomi.feature.more.state.MoreUiState

const val MORE_MENU_INCOGNITO_TAG = "more_menu_incognito"
const val MORE_MENU_SETTINGS_TAG = "more_menu_settings"
const val MORE_MENU_STATISTICS_TAG = "more_menu_statistics"
const val MORE_MENU_ABOUT_TAG = "more_menu_about"
const val MORE_MENU_HELP_TAG = "more_menu_help"

/**
 * J2K's overflow menu of the main tabs: incognito mode, Settings, Statistics, About and Help. The host's
 * DropdownMenu holds these rows; [onDismiss] closes it before a row navigates away. A tab with actions of its own asks
 * for the [isShort] one, which keeps the first two.
 */
@Composable
fun MoreMenuItems(
    state: MoreUiState,
    actions: MoreActions,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    isShort: Boolean = false,
) {
    Column(modifier = modifier) {
        TachiMenuItem(
            text = {
                Column {
                    Text(stringResource(R.string.more_incognito))

                    if (!isShort) {
                        Text(
                            text = stringResource(R.string.more_incognito_summary),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            },
            leadingIcon = { MenuIcon(R.drawable.ic_more_incognito_24dp) },
            trailingIcon = { TachiSwitch(checked = state.isIncognito) },
            onClick = { actions.onIncognitoChange(!state.isIncognito) },
            modifier = Modifier.testTag(MORE_MENU_INCOGNITO_TAG),
        )

        if (!isShort) TachiMenuDivider()

        MenuEntry(
            icon = R.drawable.ic_more_settings_24dp,
            title = R.string.more_settings,
            tag = MORE_MENU_SETTINGS_TAG,
            onClick = {
                onDismiss()
                actions.onSettingsClick()
            },
        )

        if (!isShort) OtherPages(actions = actions, onDismiss = onDismiss)
    }
}

@Suppress("MultipleEmitters", "ComposeMultipleContentEmitters") // The column of the menu holds them.
@Composable
private fun OtherPages(
    actions: MoreActions,
    onDismiss: () -> Unit,
) {
    MenuEntry(
        icon = R.drawable.ic_more_query_stats_24dp,
        title = R.string.more_statistics,
        tag = MORE_MENU_STATISTICS_TAG,
        onClick = {
            onDismiss()
            actions.onStatisticsClick()
        },
    )
    TachiMenuDivider()
    MenuEntry(
        icon = R.drawable.ic_more_info_outline_24dp,
        title = R.string.more_about,
        tag = MORE_MENU_ABOUT_TAG,
        onClick = {
            onDismiss()
            actions.onAboutClick()
        },
    )
    MenuEntry(
        icon = R.drawable.ic_more_help_outline_24dp,
        title = R.string.more_help,
        tag = MORE_MENU_HELP_TAG,
        onClick = {
            onDismiss()
            actions.onHelpClick()
        },
    )
}

@Composable
private fun MenuEntry(
    @DrawableRes icon: Int,
    @StringRes title: Int,
    tag: String,
    onClick: () -> Unit,
) {
    TachiMenuItem(
        text = { Text(stringResource(title)) },
        leadingIcon = { MenuIcon(icon) },
        onClick = onClick,
        modifier = Modifier.testTag(tag),
    )
}

@Composable
private fun MenuIcon(
    @DrawableRes icon: Int,
) {
    Icon(painter = painterResource(icon), contentDescription = null)
}
