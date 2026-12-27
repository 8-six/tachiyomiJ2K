// The badge is drawn to its fixed height, over a cover.
@file:Suppress("ktlint:tachi:fixed-gap")

package eu.kanade.tachiyomi.core.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme

// "Na biblioteca" does not fit across a small cover with a large font.
private const val LABEL_LINES = 2

private val BadgeCorner = 4.dp
private val BadgeStroke = 0.75.dp
private val BadgeOverhang = 3.dp
private val BadgeTextSize = 12.sp
private val BadgeLineHeight = 14.sp

/** The measures of a part of [TachiCoverBadge]. */
object TachiCoverBadgeDefaults {
    val MinHeight = 17.dp
    val Padding = 5.dp
}

/** J2K's badge of a cover: an outlined pill whose [content] is one or more parts, each with its own color. */
@Composable
fun TachiCoverBadge(
    modifier: Modifier = Modifier,
    content: @Composable RowScope.() -> Unit,
) {
    val shape = RoundedCornerShape(BadgeCorner)

    Row(
        modifier =
            modifier
                .height(IntrinsicSize.Min)
                .clip(shape)
                .border(BadgeStroke, MaterialTheme.colorScheme.outline, shape),
        verticalAlignment = Alignment.CenterVertically,
        content = content,
    )
}

/**
 * A [TachiCoverBadge] with one word, as "In library". J2K marks a duplicate with a dot; here [isDuplicate] gives it the
 * tertiary color, so it reads apart from the others.
 */
@Composable
fun TachiCoverLabel(
    text: String,
    modifier: Modifier = Modifier,
    isDuplicate: Boolean = false,
) {
    val colors = MaterialTheme.colorScheme

    TachiCoverBadge(modifier = modifier) {
        Box(
            modifier =
                Modifier
                    .heightIn(min = TachiCoverBadgeDefaults.MinHeight)
                    .background(if (isDuplicate) colors.tertiary else colors.primary)
                    .padding(horizontal = TachiCoverBadgeDefaults.Padding),
            contentAlignment = Alignment.Center,
        ) {
            TachiCoverBadgeText(
                text = text,
                color = if (isDuplicate) colors.onTertiary else colors.onPrimary,
                maxLines = LABEL_LINES,
            )
        }
    }
}

/** The text of a part of [TachiCoverBadge]. */
@Composable
fun TachiCoverBadgeText(
    text: String,
    color: Color,
    modifier: Modifier = Modifier,
    maxLines: Int = 1,
) {
    Text(
        text = text,
        color = color,
        style =
            MaterialTheme.typography.bodySmall.copy(
                fontSize = BadgeTextSize,
                lineHeight = BadgeLineHeight,
            ),
        maxLines = maxLines,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier,
    )
}

/** Moves a badge from the top start of its cover to a little past the corner, as in J2K. Nothing may clip it there. */
fun Modifier.coverBadgeOverhang(): Modifier = offset(x = -BadgeOverhang, y = -BadgeOverhang)

@Preview
@Composable
private fun TachiCoverLabelPreview() {
    TachiTheme(dynamicColor = false) {
        TachiCoverLabel(text = "In library")
    }
}
