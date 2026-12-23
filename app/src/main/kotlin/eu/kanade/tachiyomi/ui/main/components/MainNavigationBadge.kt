package eu.kanade.tachiyomi.ui.main.components

import androidx.compose.material3.Badge
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.testTag
import eu.kanade.tachiyomi.R
import eu.kanade.tachiyomi.ui.main.MainBadges
import eu.kanade.tachiyomi.ui.main.MainDestination

const val BROWSE_BADGE_TAG = "nav_badge_browse"
const val RECENTS_BADGE_TAG = "nav_badge_recents"

/** The mark of [destination]'s navigation item, or nothing. */
@Composable
internal fun MainNavigationBadge(
    destination: MainDestination,
    badges: MainBadges,
    modifier: Modifier = Modifier,
) {
    if (destination == MainDestination.BROWSE && badges.extensionUpdates > 0) {
        val count = badges.extensionUpdates
        val description = pluralStringResource(R.plurals.extension_update_notification_summary, count, count)

        Badge(
            modifier =
                modifier.clearAndSetSemantics {
                    contentDescription = description
                    testTag = BROWSE_BADGE_TAG
                },
        ) {
            Text(text = count.toString())
        }
    } else if (destination == MainDestination.RECENTS_GROUPED && badges.hasDownloadQueue) {
        val description = stringResource(R.string.downloads_in_queue)

        Badge(
            modifier =
                modifier.clearAndSetSemantics {
                    contentDescription = description
                    testTag = RECENTS_BADGE_TAG
                },
        )
    }
}
