package eu.kanade.tachiyomi.feature.manga.components

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.constrainHeight
import androidx.compose.ui.unit.constrainWidth
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.LocalTachiAppearance
import eu.kanade.tachiyomi.core.designsystem.theme.LocalTachiSpacing
import eu.kanade.tachiyomi.core.designsystem.theme.ThemeContrast
import eu.kanade.tachiyomi.core.designsystem.theme.scaled
import eu.kanade.tachiyomi.core.ui.components.TachiHeadingText

/** The title of a block of the details page, the suggestions and the chapters alike, with its [action] at the end. */
@Composable
internal fun EntrySectionHeading(
    text: String,
    modifier: Modifier = Modifier,
    /** J2K names the chapter list larger and in the text's own color. */
    isMajor: Boolean = false,
    /** J2K's summary of the active chapter filters, end-aligned beside the heading's action. */
    summary: String? = null,
    action: @Composable RowScope.() -> Unit = {},
) {
    if (isMajor && summary != null) {
        SummaryHeading(text = text, summary = summary, modifier = modifier, action = action)

        return
    }

    Row(
        modifier = modifier.entryHeadingModifier(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (isMajor) {
            Text(
                text = text,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f).semantics { heading() },
            )
        } else {
            TachiHeadingText(text = text, modifier = Modifier.weight(1f))
        }

        action()
    }
}

// J2K's chapter header: the title keeps its wrap width, the summary fills the rest up to the action, and the action
// is measured first so a long count never pushes the filter button out.
@Suppress("LongMethod") // Measuring and placing the title, the summary and the action in one layout.
@Composable
private fun SummaryHeading(
    text: String,
    summary: String,
    modifier: Modifier = Modifier,
    action: @Composable RowScope.() -> Unit,
) {
    Layout(
        modifier = modifier.entryHeadingModifier(),
        content = {
            Text(
                text = text,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.semantics { heading() },
            )
            Text(
                text = summary,
                style = MaterialTheme.typography.bodyMedium,
                color = filterSummaryColor(),
                textAlign = TextAlign.End,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(start = scaled(8.dp), end = scaled(6.dp)),
            )
            Row(verticalAlignment = Alignment.CenterVertically) { action() }
        },
    ) { measurables, constraints ->
        val actionRules = constraints.copy(minWidth = 0, minHeight = 0)
        val actionPlaceable = measurables[2].measure(actionRules)
        val available =
            if (constraints.hasBoundedWidth) {
                (constraints.maxWidth - actionPlaceable.width).coerceAtLeast(0)
            } else {
                Constraints.Infinity
            }

        val title = measurables[0].measure(Constraints(maxWidth = available))
        val summaryWidth =
            if (available == Constraints.Infinity) {
                Constraints.Infinity
            } else {
                (available - title.width).coerceAtLeast(0)
            }

        val summaryPlaceable =
            measurables[1].measure(
                if (summaryWidth == Constraints.Infinity) {
                    Constraints()
                } else {
                    Constraints(minWidth = summaryWidth, maxWidth = summaryWidth)
                },
            )
        val width =
            constraints.constrainWidth(actionPlaceable.width + title.width + summaryPlaceable.width)
        val height =
            constraints
                .constrainHeight(
                    maxOf(a = title.height, b = summaryPlaceable.height, c = actionPlaceable.height),
                )

        layout(width = width, height = height) {
            title.placeRelative(x = 0, y = (height - title.height) / 2)
            summaryPlaceable.placeRelative(x = title.width, y = (height - summaryPlaceable.height) / 2)
            actionPlaceable.placeRelative(
                x = width - actionPlaceable.width,
                y = (height - actionPlaceable.height) / 2,
            )
        }
    }
}

@ReadOnlyComposable
@Composable
private fun Modifier.entryHeadingModifier(): Modifier =
    fillMaxWidth()
        .heightIn(min = LocalTachiSpacing.current.control)
        .padding(start = scaled(SuggestionRowEdge), end = scaled(4.dp))

// J2K's material_on_background_disabled at standard contrast; a higher contrast keeps the summary fully readable.
@ReadOnlyComposable
@Composable
internal fun filterSummaryColor(): Color =
    if (LocalTachiAppearance.current.contrast == ThemeContrast.STANDARD) {
        MaterialTheme.colorScheme.onSurface.copy(alpha = DISABLED_ALPHA)
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }

private const val DISABLED_ALPHA = 0.38f
