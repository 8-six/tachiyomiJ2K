package eu.kanade.tachiyomi.ui.main.screens

import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import eu.kanade.tachiyomi.R
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTokens
import eu.kanade.tachiyomi.ui.main.components.PlaceholderScaffold

const val BROWSE_SETTINGS_TAG = "browse_settings_action"

@Composable
fun BrowseScreen(
    onSettingsClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    PlaceholderScaffold(
        titleRes = R.string.browse,
        messageRes = R.string.browse_placeholder,
        modifier = modifier,
        actions = {
            IconButton(
                onClick = onSettingsClick,
                modifier = Modifier.size(TachiTokens.TouchTarget).testTag(BROWSE_SETTINGS_TAG),
            ) {
                Icon(
                    imageVector = Icons.Filled.Settings,
                    contentDescription = stringResource(R.string.settings),
                )
            }
        },
    )
}

@Preview
@Composable
private fun BrowseScreenPreview() {
    TachiTheme(dynamicColor = false) {
        BrowseScreen(onSettingsClick = {})
    }
}
