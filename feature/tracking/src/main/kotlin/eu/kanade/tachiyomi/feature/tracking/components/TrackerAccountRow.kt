package eu.kanade.tachiyomi.feature.tracking.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.LocalTachiSpacing
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTokens
import eu.kanade.tachiyomi.core.designsystem.theme.scaled
import eu.kanade.tachiyomi.core.ui.components.TachiListItem
import eu.kanade.tachiyomi.core.ui.components.TachiLoadingIndicator
import eu.kanade.tachiyomi.core.ui.components.tachiItemColors
import eu.kanade.tachiyomi.feature.tracking.R
import eu.kanade.tachiyomi.feature.tracking.state.TrackerAccount
import eu.kanade.tachiyomi.feature.tracking.state.TrackerLoginKind

// What the row leaves around its logo, the same on every side.
private val LogoRoom = 8.dp

const val TRACKER_ACCOUNT_TAG = "tracker_account_"
const val TRACKER_LOGO_TAG = "tracker_logo_"

/** J2K's tracker row of the tracking settings: its logo and name, and a check while it is logged in. */
@Composable
internal fun TrackerAccountRow(
    account: TrackerAccount,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val summary =
        when {
            !account.isLogged -> stringResource(R.string.tracking_not_logged_in)
            account.loginKind == TrackerLoginKind.ENHANCED -> stringResource(R.string.tracking_turned_on)
            account.username.isNotBlank() -> stringResource(R.string.tracking_logged_in_as, account.username)
            else -> stringResource(R.string.tracking_logged_in_mark)
        }

    val spacing = LocalTachiSpacing.current

    TachiListItem(
        colors = tachiItemColors(),
        startEdge = 0.dp,
        leadingPadding = spacing.scaled(LogoRoom),
        leadingGap = spacing.scaled(LogoRoom),
        leadingContent = {
            TrackerLogo(
                syncId = account.syncId,
                modifier = Modifier.testTag(TRACKER_LOGO_TAG + account.syncId),
                size = TrackerLogoSize,
            )
        },
        supportingContent = { Text(text = summary) },
        trailingContent = {
            when {
                account.isBusy -> {
                    TachiLoadingIndicator(modifier = Modifier.size(TachiTokens.Icon))
                }

                account.isLogged -> {
                    Icon(
                        imageVector = Icons.Filled.Check,
                        contentDescription = stringResource(R.string.tracking_logged_in_mark),
                        tint = MaterialTheme.colorScheme.primary,
                    )
                }
            }
        },
        modifier =
            modifier
                .fillMaxWidth()
                .heightIn(min = TachiTokens.TouchTarget)
                .clickable(role = Role.Button, enabled = !account.isBusy, onClick = onClick)
                .testTag(TRACKER_ACCOUNT_TAG + account.syncId),
    ) {
        Text(text = account.name)
    }
}
