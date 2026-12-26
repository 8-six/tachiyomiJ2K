package eu.kanade.tachiyomi.feature.reader.novel.components

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.Hyphens
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextIndent
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import eu.kanade.tachiyomi.core.designsystem.theme.LocalTachiAppearance
import eu.kanade.tachiyomi.core.designsystem.theme.NovelPaper
import eu.kanade.tachiyomi.core.designsystem.theme.NovelPapers
import eu.kanade.tachiyomi.core.designsystem.theme.NunitoFontFamily
import eu.kanade.tachiyomi.core.designsystem.theme.family
import eu.kanade.tachiyomi.feature.reader.novel.state.NovelFont
import eu.kanade.tachiyomi.feature.reader.novel.state.NovelReaderSettings
import eu.kanade.tachiyomi.feature.reader.novel.state.NovelReaderTheme
import eu.kanade.tachiyomi.feature.reader.novel.state.NovelTextAlign
import eu.kanade.tachiyomi.feature.reader.novel.state.customTheme

private const val TENTHS = 10f
private const val HUNDREDTHS = 100f

// [app] is the app theme's paper, which the APP theme follows.
internal fun NovelReaderSettings.paper(app: NovelPaper): NovelPaper =
    when (theme) {
        NovelReaderTheme.APP -> {
            app
        }

        NovelReaderTheme.E_INK -> {
            NovelPaper(background = Color.White, text = Color.Black)
        }

        NovelReaderTheme.LIGHT -> {
            NovelPapers.Light
        }

        NovelReaderTheme.SEPIA -> {
            NovelPapers.Sepia
        }

        NovelReaderTheme.DARK -> {
            NovelPapers.Dark
        }

        NovelReaderTheme.BLACK -> {
            NovelPapers.Black
        }

        NovelReaderTheme.CUSTOM -> {
            customPaper()
        }
    }

/** The custom theme's page, opaque as J2K stores its background, whether or not it is the chosen theme. */
internal fun NovelReaderSettings.customPaper(): NovelPaper {
    val background = Color(customTheme.background)

    return NovelPaper(
        background = background,
        text = if (customText == 0) NovelPapers.textFor(background) else Color(customText),
    )
}

/** The family this choice draws with: the first one follows the font of the app, the system's unless it was changed. */
@Composable
@ReadOnlyComposable
internal fun NovelFont.family(): FontFamily =
    when (this) {
        NovelFont.SYSTEM -> LocalTachiAppearance.current.font.family()
        NovelFont.SERIF -> FontFamily.Serif
        NovelFont.MONOSPACE -> FontFamily.Monospace
        NovelFont.NUNITO -> NunitoFontFamily
    }

/** The text style of these settings in [fontFamily]: an imported font, or else the family of the chosen one. */
internal fun NovelReaderSettings.textStyle(
    color: Color,
    fontFamily: FontFamily,
): TextStyle =
    TextStyle(
        color = color,
        fontFamily = fontFamily,
        fontSize = textSize.sp,
        lineHeight = (lineHeightTenths / TENTHS).em,
        // Per line, so a line holding an illustration, a table or a big heading grows instead of drawing over its
        // neighbours; plain lines still get exactly the chosen height.
        lineHeightStyle =
            LineHeightStyle(
                alignment = LineHeightStyle.Alignment.Proportional,
                trim = LineHeightStyle.Trim.Both,
                mode = LineHeightStyle.Mode.PerLine,
            ),
        letterSpacing = (letterSpacing / HUNDREDTHS).em,
        textAlign = alignment.textAlign(),
        textIndent = TextIndent(firstLine = (indentTenths / TENTHS).em),
        // Hyphens only change where lines wrap; the hyphen is drawn, not inserted, so offsets stay the same.
        hyphens = if (isHyphenated) Hyphens.Auto else Hyphens.None,
    )

private fun NovelTextAlign.textAlign(): TextAlign =
    when (this) {
        NovelTextAlign.LEFT -> TextAlign.Left
        NovelTextAlign.CENTER -> TextAlign.Center
        NovelTextAlign.RIGHT -> TextAlign.Right
        NovelTextAlign.JUSTIFY -> TextAlign.Justify
    }

/** The paper of the app theme, for J2K's "App theme" reading theme. */
@Composable
@ReadOnlyComposable
internal fun appPaper(): NovelPaper =
    NovelPaper(background = MaterialTheme.colorScheme.background, text = MaterialTheme.colorScheme.onBackground)
