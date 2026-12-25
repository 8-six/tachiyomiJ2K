package eu.kanade.tachiyomi.feature.library.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.LocalTachiSpacing
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTokens
import eu.kanade.tachiyomi.core.ui.components.TachiDropdownMenu
import eu.kanade.tachiyomi.core.ui.components.TachiMenuItem
import eu.kanade.tachiyomi.core.ui.cover.fadesWithPage

internal const val LIBRARY_CATEGORY_CARD_TAG = "library_category_card"

private val CardElevation = 2.dp

/**
 * J2K's "Always show current category": a small card over the top of the list with the category on screen. A tap
 * offers the others.
 */
@Composable
internal fun LibraryCurrentCategoryCard(
    sections: LibraryHopperSections,
    onPick: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val title = sections.titles.getOrNull(sections.current) ?: return
    val spacing = LocalTachiSpacing.current
    var isPicking by remember { mutableStateOf(false) }

    Box(modifier = modifier.padding(top = spacing.extraSmall)) {
        Surface(
            onClick = { isPicking = true },
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surfaceContainer,
            shadowElevation = CardElevation,
            modifier =
                Modifier
                    .fadesWithPage()
                    .heightIn(min = TachiTokens.TouchTarget)
                    .testTag(LIBRARY_CATEGORY_CARD_TAG),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = spacing.large),
                )
            }
        }

        TachiDropdownMenu(expanded = isPicking, onDismissRequest = { isPicking = false }) {
            sections.titles.forEachIndexed { index, name ->
                TachiMenuItem(
                    text = { Text(name) },
                    onClick = {
                        isPicking = false
                        onPick(index)
                    },
                )
            }
        }
    }
}
