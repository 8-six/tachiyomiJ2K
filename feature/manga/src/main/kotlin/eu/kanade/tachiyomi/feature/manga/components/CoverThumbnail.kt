package eu.kanade.tachiyomi.feature.manga.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.ui.components.TachiLoadingIndicator
import eu.kanade.tachiyomi.core.ui.cover.CoverImage

@Suppress("ktlint:tachi:fixed-shape") // A strip to choose from, not the cover of a row.
internal val CoverThumbnailWidth = 64.dp
private const val COVER_RATIO = 2f / 3f

/** One of the covers to choose from, in a strip of small pictures. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Suppress("LongParameterList") // A thumbnail is its picture, its caption and how it stands.
@Composable
internal fun CoverThumbnail(
    model: Any?,
    label: String,
    isSelected: Boolean,
    isLoading: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = MaterialTheme.shapes.small

    Column(
        modifier =
            modifier
                .width(CoverThumbnailWidth)
                .clip(shape)
                .selectable(selected = isSelected, role = Role.RadioButton, onClick = onClick),
        verticalArrangement = Arrangement.spacedBy(2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(contentAlignment = Alignment.Center) {
            CoverImage(
                model = model,
                contentDescription = null,
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .aspectRatio(COVER_RATIO)
                        .clip(shape)
                        .border(coverOutline(isSelected), shape),
            )

            if (isLoading) TachiLoadingIndicator(modifier = Modifier.size(32.dp))
        }

        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
@ReadOnlyComposable
internal fun coverOutline(isSelected: Boolean): BorderStroke =
    if (isSelected) {
        BorderStroke(width = 2.dp, color = MaterialTheme.colorScheme.primary)
    } else {
        BorderStroke(width = 1.dp, color = MaterialTheme.colorScheme.outlineVariant)
    }
