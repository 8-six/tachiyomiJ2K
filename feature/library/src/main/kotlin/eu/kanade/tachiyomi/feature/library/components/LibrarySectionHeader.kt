package eu.kanade.tachiyomi.feature.library.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTokens
import eu.kanade.tachiyomi.domain.library.LibraryCategory
import eu.kanade.tachiyomi.domain.library.LibraryGroupKey
import eu.kanade.tachiyomi.feature.library.R
import eu.kanade.tachiyomi.feature.library.state.LibrarySection

private const val COLLAPSED_ROTATION = -90f

private val TopPadding = 20.dp
private val BottomPadding = 4.dp
private val StartPadding = 4.dp
private val ArrowSpacing = 6.dp

/**
 * The J2K category header: a collapse arrow, the category title and its item count. A tap on the
 * row folds the section when [onToggleCollapse] is set; dynamic "All" sections have none.
 */
@Composable
internal fun LibrarySectionHeader(
    section: LibrarySection,
    modifier: Modifier = Modifier,
    isItemCountShown: Boolean = false,
    onToggleCollapse: (() -> Unit)? = null,
) {
    val title = librarySectionTitle(section.key, section.title)
    val stateText =
        stringResource(
            if (section.isCollapsed) R.string.library_section_collapsed else R.string.library_section_expanded,
        )
    val rotation by animateFloatAsState(
        targetValue = if (section.isCollapsed) COLLAPSED_ROTATION else 0f,
        animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
        label = "collapse arrow",
    )
    val toggle =
        if (onToggleCollapse != null) {
            Modifier
                .clickable(onClick = onToggleCollapse)
                .semantics { stateDescription = stateText }
        } else {
            Modifier
        }

    Row(
        modifier =
            modifier
                .then(toggle)
                .heightIn(min = TachiTokens.TouchTarget)
                .padding(start = StartPadding, top = TopPadding, bottom = BottomPadding, end = StartPadding)
                .semantics(mergeDescendants = true) { heading() },
        horizontalArrangement = Arrangement.spacedBy(ArrowSpacing),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (onToggleCollapse != null) {
            Icon(
                imageVector = Icons.Default.KeyboardArrowDown,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(TachiTokens.Icon).rotate(rotation),
            )
        } else {
            Spacer(modifier = Modifier.size(width = 0.dp, height = TachiTokens.Icon))
        }

        Text(
            text = title,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(weight = 1f, fill = false),
        )

        if (isItemCountShown) {
            Text(
                text = section.itemCount.toString(),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
            )
        }
    }
}

@Preview(widthDp = 360)
@Composable
private fun LibrarySectionHeaderPreview() {
    TachiTheme(dynamicColor = false) {
        LibrarySectionHeader(
            section =
                LibrarySection(
                    key = LibraryGroupKey.Category(LibraryCategory(id = 1L, name = "Reading", order = 0)),
                    title = "Reading",
                    itemCount = 12,
                ),
            isItemCountShown = true,
            onToggleCollapse = {},
        )
    }
}
