package eu.kanade.tachiyomi.core.ui.markup

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.em

private val HeadingSize = 1.15.em
private val markStyles =
    mapOf(
        MarkupMark.BOLD to SpanStyle(fontWeight = FontWeight.Bold),
        MarkupMark.ITALIC to SpanStyle(fontStyle = FontStyle.Italic),
        MarkupMark.STRIKE to SpanStyle(textDecoration = TextDecoration.LineThrough),
        MarkupMark.CODE to SpanStyle(fontFamily = FontFamily.Monospace),
        MarkupMark.HEADING to SpanStyle(fontWeight = FontWeight.Bold, fontSize = HeadingSize),
    )

/** The text with its bold, italic, headings and the like, without its links. */
fun styledMarkup(markup: MarkupText): AnnotatedString =
    buildAnnotatedString {
        append(markup.text)
        markup.styles.forEach { style ->
            addStyle(style = markStyles.getValue(style.mark), start = style.start, end = style.end)
        }
    }

/** [styledMarkup] with links that open on a tap, in the theme's color. */
@Composable
fun linkedMarkup(markup: MarkupText): AnnotatedString {
    val linkStyle =
        TextLinkStyles(
            style = SpanStyle(color = MaterialTheme.colorScheme.primary, textDecoration = TextDecoration.Underline),
        )

    return remember(markup, linkStyle) {
        buildAnnotatedString {
            append(styledMarkup(markup))
            markup.links.forEach { link ->
                addLink(LinkAnnotation.Url(url = link.url, styles = linkStyle), start = link.start, end = link.end)
            }
        }
    }
}
