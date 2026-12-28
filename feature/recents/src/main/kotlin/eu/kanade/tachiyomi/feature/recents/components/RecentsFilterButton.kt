package eu.kanade.tachiyomi.feature.recents.components

import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import eu.kanade.tachiyomi.core.ui.components.TachiIconButton
import eu.kanade.tachiyomi.core.ui.components.TachiTooltip
import eu.kanade.tachiyomi.feature.recents.R
import eu.kanade.tachiyomi.core.ui.R as UiR

const val RECENTS_FILTER_TAG = "recents_filter"

/** Opens the filter. It has a mark while [active] names what the list is cut to, since the list does not say so. */
@Composable
internal fun RecentsFilterButton(
    active: String?,
    onClick: () -> Unit,
) {
    val label = stringResource(UiR.string.ui_filter)

    TachiTooltip(label = label) {
        TachiIconButton(
            onClick = onClick,
            modifier =
                Modifier
                    .testTag(RECENTS_FILTER_TAG)
                    .semantics { if (active != null) stateDescription = active },
        ) {
            BadgedBox(badge = { if (active != null) Badge(containerColor = MaterialTheme.colorScheme.primary) }) {
                Icon(painter = painterResource(R.drawable.ic_filter_list_24dp), contentDescription = label)
            }
        }
    }
}
