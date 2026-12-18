package eu.kanade.tachiyomi.feature.more.components

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.ui.components.TachiMenuDivider
import eu.kanade.tachiyomi.feature.more.R
import eu.kanade.tachiyomi.feature.more.screens.MoreActions
import eu.kanade.tachiyomi.feature.more.state.MoreUiState

private val MenuRowHeight = 56.dp
private val QuickActionSize = 48.dp
private val QuickRowEdge = 12.dp
private val QuickRowGap = 8.dp

const val MORE_MENU_INCOGNITO_TAG = "more_menu_incognito"
const val MORE_MENU_SETTINGS_TAG = "more_menu_settings"
const val MORE_MENU_STATISTICS_TAG = "more_menu_statistics"
const val MORE_MENU_ABOUT_TAG = "more_menu_about"
const val MORE_MENU_HELP_TAG = "more_menu_help"

/**
 * J2K's overflow menu of the main tabs: incognito mode, Settings, Statistics, About and Help. The host's
 * DropdownMenu holds these rows; [onDismiss] closes it before a row navigates away.
 */
@Composable
fun MoreMenuItems(
    state: MoreUiState,
    actions: MoreActions,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier) {
        // The most used destinations sit on top as round buttons, as the Chrome menu keeps its quick actions.
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = QuickRowEdge, vertical = QuickRowGap),
            horizontalArrangement = Arrangement.SpaceEvenly,
        ) {
            QuickAction(
                icon = R.drawable.ic_more_settings_24dp,
                title = R.string.more_settings,
                tag = MORE_MENU_SETTINGS_TAG,
            ) {
                onDismiss()
                actions.onSettingsClick()
            }

            QuickAction(
                icon = R.drawable.ic_more_query_stats_24dp,
                title = R.string.more_statistics,
                tag = MORE_MENU_STATISTICS_TAG,
            ) {
                onDismiss()
                actions.onStatisticsClick()
            }

            QuickAction(
                icon = R.drawable.ic_more_help_outline_24dp,
                title = R.string.more_help,
                tag = MORE_MENU_HELP_TAG,
            ) {
                onDismiss()
                actions.onHelpClick()
            }
        }

        DropdownMenuItem(
            text = {
                Column {
                    Text(stringResource(R.string.more_incognito))
                    Text(
                        text = stringResource(R.string.more_incognito_summary),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            },
            leadingIcon = { MenuIcon(R.drawable.ic_more_incognito_24dp) },
            trailingIcon = { Switch(checked = state.isIncognito, onCheckedChange = null) },
            onClick = { actions.onIncognitoChange(!state.isIncognito) },
            modifier = Modifier.heightIn(min = MenuRowHeight).testTag(MORE_MENU_INCOGNITO_TAG),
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
    }
}

@Composable
private fun QuickAction(
    @DrawableRes icon: Int,
    @StringRes title: Int,
    tag: String,
    onClick: () -> Unit,
) {
    val label = stringResource(title)

    IconButton(
        onClick = onClick,
        modifier = Modifier.size(QuickActionSize).testTag(tag),
        colors =
            IconButtonDefaults
                .iconButtonColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHighest),
    ) {
        Icon(painter = painterResource(icon), contentDescription = label)
    }
}

@Composable
private fun MenuEntry(
    @DrawableRes icon: Int,
    @StringRes title: Int,
    tag: String,
    onClick: () -> Unit,
) {
    DropdownMenuItem(
        text = { Text(stringResource(title)) },
        leadingIcon = { MenuIcon(icon) },
        onClick = onClick,
        modifier = Modifier.heightIn(min = MenuRowHeight).testTag(tag),
    )
}

@Composable
private fun MenuIcon(
    @DrawableRes icon: Int,
) {
    Icon(painter = painterResource(icon), contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
}
