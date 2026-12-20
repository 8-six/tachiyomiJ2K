package eu.kanade.tachiyomi.feature.library.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.feature.library.R

private val SourceBadgeSize = 20.dp
private val SourceBadgePadding = 2.dp
private val SourceBadgeStroke = 1.dp

// The library has no source icon here, so the badge shows the source's initial on a round plate.
@Composable
internal fun LibrarySourceBadge(
    sourceName: String,
    modifier: Modifier = Modifier,
) {
    val description = stringResource(R.string.library_badge_source)
    val initial =
        sourceName
            .trim()
            .take(1)
            .uppercase()

    Box(
        modifier =
            modifier
                .size(SourceBadgeSize)
                .background(MaterialTheme.colorScheme.surface, CircleShape)
                .border(SourceBadgeStroke, MaterialTheme.colorScheme.outlineVariant, CircleShape)
                .clearAndSetSemantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = initial,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            modifier = Modifier.padding(SourceBadgePadding),
        )
    }
}

@Preview
@Composable
private fun LibrarySourceBadgePreview() {
    TachiTheme(dynamicColor = false) {
        LibrarySourceBadge(sourceName = "MangaDex")
    }
}
