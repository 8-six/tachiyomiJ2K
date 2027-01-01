package eu.kanade.tachiyomi.feature.more.components

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import eu.kanade.tachiyomi.core.ui.components.TachiMenuAction
import eu.kanade.tachiyomi.core.ui.components.TachiMenuItem
import eu.kanade.tachiyomi.core.ui.components.TachiSwitch
import eu.kanade.tachiyomi.feature.more.R
import eu.kanade.tachiyomi.feature.more.screens.MoreActions
import eu.kanade.tachiyomi.feature.more.state.MoreUiState

const val MORE_MENU_INCOGNITO_TAG = "more_menu_incognito"
const val MORE_MENU_SETTINGS_TAG = "more_menu_settings"
const val MORE_MENU_STATISTICS_TAG = "more_menu_statistics"

/**
 * The app's own entries, the same at the end of every tab's menu: incognito mode, the statistics and the settings,
 * which lead to the rest. The host's DropdownMenu holds these rows; [onDismiss] closes it before a row navigates away.
 */
@Composable
fun MoreMenuItems(
    state: MoreUiState,
    actions: MoreActions,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier) {
        TachiMenuItem(
            text = { Text(stringResource(R.string.more_incognito)) },
            leadingIcon = { Icon(painterResource(R.drawable.ic_more_incognito_24dp), contentDescription = null) },
            trailingIcon = { TachiSwitch(checked = state.isIncognito) },
            onClick = { actions.onIncognitoChange(!state.isIncognito) },
            modifier = Modifier.testTag(MORE_MENU_INCOGNITO_TAG),
        )
        TachiMenuAction(
            label = stringResource(R.string.more_statistics),
            icon = painterResource(R.drawable.ic_more_query_stats_24dp),
            onClick = {
                onDismiss()
                actions.onStatisticsClick()
            },
            modifier = Modifier.testTag(MORE_MENU_STATISTICS_TAG),
        )
        TachiMenuAction(
            label = stringResource(R.string.more_settings),
            icon = painterResource(R.drawable.ic_more_settings_24dp),
            onClick = {
                onDismiss()
                actions.onSettingsClick()
            },
            modifier = Modifier.testTag(MORE_MENU_SETTINGS_TAG),
        )
    }
}
