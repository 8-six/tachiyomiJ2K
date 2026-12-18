package eu.kanade.tachiyomi.feature.library.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.feature.library.R

private val CategoriesEdge = 16.dp
private val ChipGap = 8.dp

/**
 * J2K lists the categories when the search opens empty, so a tap jumps to one. It shows only while
 * [isVisible] and when there is more than one title to jump to.
 */
@Suppress("UnstableCollections") // The titles come from the screen state and change with it.
@Composable
internal fun LibrarySearchCategories(
    titles: List<String>,
    isVisible: Boolean,
    onPick: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    AnimatedVisibility(visible = isVisible && titles.size > 1, modifier = modifier) {
        Column(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(start = CategoriesEdge, end = CategoriesEdge, bottom = CategoriesEdge / 2),
            verticalArrangement = Arrangement.spacedBy(ChipGap),
        ) {
            Text(
                text = stringResource(R.string.library_search_categories),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            CategoryChips(titles = titles, onPick = onPick)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Suppress("UnstableCollections") // The titles come from the screen state and change with it.
@Composable
private fun CategoryChips(
    titles: List<String>,
    onPick: (Int) -> Unit,
) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(ChipGap)) {
        titles.forEachIndexed { index, title ->
            SuggestionChip(
                onClick = { onPick(index) },
                label = { Text(text = title, maxLines = 1, overflow = TextOverflow.Ellipsis) },
            )
        }
    }
}
