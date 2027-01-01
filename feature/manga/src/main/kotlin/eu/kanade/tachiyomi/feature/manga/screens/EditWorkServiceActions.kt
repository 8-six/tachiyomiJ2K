package eu.kanade.tachiyomi.feature.manga.screens

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.scaled
import eu.kanade.tachiyomi.core.ui.components.ConnectedAction
import eu.kanade.tachiyomi.core.ui.components.ConnectedActions
import eu.kanade.tachiyomi.core.ui.components.tachiCardColor
import eu.kanade.tachiyomi.feature.manga.R
import eu.kanade.tachiyomi.feature.manga.state.EntryLookup
import eu.kanade.tachiyomi.feature.manga.state.EntryLookupFields
import eu.kanade.tachiyomi.feature.manga.state.comparedTo
import eu.kanade.tachiyomi.feature.manga.state.filledFrom

// J2K's sync of every detail, the cover too, here into the form, and compare. Both wait for the services, which answer
// after the editor is up. When none has anything to offer, as for a work with no tracker, a line in the same room says
// so and the form under it stays where it was.
@Composable
internal fun EditWorkServiceActions(
    lookup: EntryLookup?,
    form: WorkEditForm,
    coverUrl: String?,
    onCover: (String) -> Unit,
    onCompare: () -> Unit,
) {
    Box(contentAlignment = Alignment.CenterStart) {
        ServiceButtons(
            lookup = lookup,
            form = form,
            onCover = lookup?.bestCoverUrl?.takeIf { url -> url != coverUrl }?.let { url -> { onCover(url) } },
            onCompare = onCompare,
            // Hidden buttons still hold the room for the line, at any font size.
            modifier = if (lookup == EntryLookup()) Modifier.alpha(0f).clearAndSetSemantics {} else Modifier,
        )

        if (lookup == EntryLookup()) {
            Text(
                text = stringResource(R.string.entry_sync_no_sources),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = scaled(8.dp)),
            )
        }
    }
}

// [onCover] takes the cover a sync would; null when the work has it already.
@Composable
private fun ServiceButtons(
    lookup: EntryLookup?,
    form: WorkEditForm,
    onCover: (() -> Unit)?,
    onCompare: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val synced by remember(lookup, form) {
        derivedStateOf { form.fields.filledFrom(lookup?.fields ?: EntryLookupFields()) }
    }

    val hasNewFields by remember(lookup, form) { derivedStateOf { synced != form.fields } }
    val differences by remember(lookup, form) { derivedStateOf { lookup?.comparedTo(form.fields).orEmpty().size } }
    val compare = stringResource(R.string.entry_edit_compare)

    ConnectedActions(
        actions =
            listOf(
                ConnectedAction(
                    icon = painterResource(R.drawable.ic_sync_24dp),
                    label = stringResource(R.string.entry_edit_sync),
                    description =
                        stringResource(
                            if (lookup == null) R.string.entry_edit_looking_up else R.string.entry_tracking_sync,
                        ),
                    isEnabled = hasNewFields || onCover != null,
                    isLoading = lookup == null,
                    onClick = {
                        form.fill(synced)
                        onCover?.invoke()
                    },
                ),
                ConnectedAction(
                    icon = painterResource(R.drawable.ic_compare_arrows_24dp),
                    label =
                        if (differences > 0) {
                            stringResource(R.string.entry_edit_compare_count, differences)
                        } else {
                            compare
                        },
                    isEnabled = differences > 0,
                    onClick = onCompare,
                ),
            ),
        color = tachiCardColor(),
        modifier = modifier,
    )
}
