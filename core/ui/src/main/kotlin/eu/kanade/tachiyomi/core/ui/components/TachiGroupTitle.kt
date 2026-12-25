package eu.kanade.tachiyomi.core.ui.components

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.layoutId
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.LocalTachiSpacing
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTokens
import eu.kanade.tachiyomi.core.designsystem.theme.scaled

private val TitleBottom = 8.dp

/** The title of a group of [TachiCardGroups], which leaves the room over it. */
@Composable
fun TachiGroupTitle(
    title: String,
    modifier: Modifier = Modifier,
) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
        modifier =
            modifier
                .layoutId(TACHI_GROUP_TITLE)
                .semantics { heading() }
                .padding(
                    start = TachiTokens.ListHorizontalMargin,
                    end = TachiTokens.ListHorizontalMargin,
                    bottom = LocalTachiSpacing.current.scaled(TitleBottom),
                ),
    )
}
