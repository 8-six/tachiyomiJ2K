package eu.kanade.tachiyomi.feature.browse.components

import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTokens

private val HeaderTopPadding = 16.dp
private val HeaderBottomPadding = 4.dp

/** The J2K section header: Pinned, Last used, a language or a repository. */
@Composable
internal fun BrowseSectionHeader(
    title: String,
    modifier: Modifier = Modifier,
) {
    Text(
        text = title,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.primary,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier =
            modifier
                .heightIn(min = TachiTokens.Icon)
                .padding(horizontal = TachiTokens.ListHorizontalMargin)
                .padding(top = HeaderTopPadding, bottom = HeaderBottomPadding)
                .semantics { heading() },
    )
}
