package eu.kanade.tachiyomi.core.ui.cover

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

private const val AUTHOR_ALPHA = 0.7f

// The app's author line under the labelMedium title sits 15% below the title's size on the compact cover.
private const val AUTHOR_SIZE = 0.85f
private const val TITLE_LINES = 2
private const val TITLE_WITH_AUTHOR_LINES = 3
private val TitlePadding = 8.dp
private val ScrimTopPadding = 24.dp

/**
 * The title over the foot of a cover, on a scrim as wide as it, and the [author] under it when one is given. The text
 * keeps the [endClearance] free for what stands in the cover's corner.
 */
@Suppress("ktlint:tachi:fixed-gap") // The scrim is drawn on a cover.
@Composable
fun CoverTitle(
    title: String,
    modifier: Modifier = Modifier,
    author: String? = null,
    endClearance: Dp = 0.dp,
) {
    val labelStyle = MaterialTheme.typography.labelMedium
    val style = remember(labelStyle) { labelStyle.copy(shadow = TachiCoverOverlay.TextShadow) }
    val placed =
        modifier
            .fillMaxWidth()
            .background(TachiCoverOverlay.Scrim)
            .padding(
                start = scaled(TitlePadding),
                end = scaled(TitlePadding) + endClearance,
                bottom = scaled(TitlePadding),
                top = ScrimTopPadding,
            )

    // A plain string lays out more cheaply than one with spans, and most titles go without an author.
    if (author == null) {
        Text(
            text = title,
            style = style,
            color = TachiCoverOverlay.Text,
            maxLines = TITLE_LINES,
            overflow = TextOverflow.Ellipsis,
            modifier = placed,
        )
    } else {
        val text = remember(key1 = title, key2 = author) { titleAndAuthor(title = title, author = author) }

        Text(
            text = text,
            style = style,
            color = TachiCoverOverlay.Text,
            maxLines = TITLE_WITH_AUTHOR_LINES,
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
                color = TachiCoverOverlay.Text.copy(alpha = AUTHOR_ALPHA),
                fontSize = AUTHOR_SIZE.em,
            ),
        ) {
            append(author)
        }
    }
