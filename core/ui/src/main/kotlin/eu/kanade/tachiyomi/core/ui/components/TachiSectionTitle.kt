package eu.kanade.tachiyomi.core.ui.components

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.LocalTachiSpacing
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTokens
import eu.kanade.tachiyomi.core.designsystem.theme.scaled

// Over cards the title starts where their text does.
private val TitleStart = 32.dp
private val FirstTitleTop = 4.dp
private val TitleTop = 20.dp
private val TitleBottom = 8.dp

/**
 * The title over one group of a list, with the [action] of the group at its end. Over rows that are not cards
 * ([isOverCards] is false) it starts at the margin of the screen, and [isFirst] is for one right under a toolbar.
 * Inside [TachiCardGroups] a group has [TachiGroupTitle] instead.
 */
@Composable
fun TachiSectionTitle(
    title: String,
    modifier: Modifier = Modifier,
    isOverCards: Boolean = true,
    isFirst: Boolean = false,
    action: (@Composable () -> Unit)? = null,
) {
    val spacing = LocalTachiSpacing.current
    // The icon of the action stands over the last icon of the cards' rows.
    val actionEdge = TachiTokens.ListHorizontalMargin + spacing.trailingIconEdge
    val edge = if (isOverCards) TitleStart else TachiTokens.ListHorizontalMargin
    val top = if (isFirst) FirstTitleTop else TitleTop
    val room =
        if (action == null) {
            Modifier.padding(top = spacing.scaled(top), bottom = spacing.scaled(TitleBottom))
        } else {
            Modifier.heightIn(min = TachiTokens.TouchTarget)
        }

    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .padding(start = edge, end = if (action == null) edge else actionEdge)
                .then(room),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.primary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f).semantics { heading() },
        )
        action?.invoke()
    }
}
