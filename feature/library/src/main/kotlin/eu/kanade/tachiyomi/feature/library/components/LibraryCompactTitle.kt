package eu.kanade.tachiyomi.feature.library.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import eu.kanade.tachiyomi.core.designsystem.theme.TachiCoverOverlay
import eu.kanade.tachiyomi.core.designsystem.theme.scaled

private const val COMPACT_AUTHOR_ALPHA = 0.7f

// The app's author line under the labelMedium title sits 15% below the title's size on the compact cover.
private const val COMPACT_AUTHOR_SIZE = 0.85f
private const val COMPACT_TITLE_LINES = 2
private const val COMPACT_TITLE_WITH_AUTHOR_LINES = 3
private val CompactTitlePadding = 8.dp
private val ScrimTopPadding = 24.dp

// The scrim spans the cover; only the text keeps the [endClearance] free for the play button.
@Suppress("ktlint:tachi:fixed-gap") // The scrim is drawn on a cover.
@Composable
internal fun CompactTitle(
    title: String,
    author: String?,
    endClearance: Dp,
    modifier: Modifier = Modifier,
) {
    val labelStyle = MaterialTheme.typography.labelMedium
    val style = remember(labelStyle) { labelStyle.copy(shadow = TachiCoverOverlay.TextShadow) }
    val placed =
        modifier
            .fillMaxWidth()
            .background(TachiCoverOverlay.Scrim)
            .padding(
                start = scaled(CompactTitlePadding),
                end = scaled(CompactTitlePadding) + endClearance,
                bottom = scaled(CompactTitlePadding),
                top = ScrimTopPadding,
            )

    // A plain string lays out more cheaply than one with spans, and most titles go without an author.
    if (author == null) {
        Text(
            text = title,
            style = style,
            color = TachiCoverOverlay.Text,
            maxLines = COMPACT_TITLE_LINES,
            overflow = TextOverflow.Ellipsis,
            modifier = placed,
        )
    } else {
        val text = remember(key1 = title, key2 = author) { titleAndAuthor(title = title, author = author) }

        Text(
            text = text,
            style = style,
            color = TachiCoverOverlay.Text,
            maxLines = COMPACT_TITLE_WITH_AUTHOR_LINES,
            overflow = TextOverflow.Ellipsis,
            modifier = placed,
        )
    }
}

private fun titleAndAuthor(
    title: String,
    author: String,
): AnnotatedString =
    buildAnnotatedString {
        append(title)
        append('\n')
        withStyle(
            SpanStyle(
                color = TachiCoverOverlay.Text.copy(alpha = COMPACT_AUTHOR_ALPHA),
                fontSize = COMPACT_AUTHOR_SIZE.em,
            ),
        ) {
            append(author)
        }
    }
