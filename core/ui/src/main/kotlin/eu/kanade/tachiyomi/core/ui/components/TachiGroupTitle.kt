package eu.kanade.tachiyomi.core.ui.components

import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.layoutId
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTokens
import eu.kanade.tachiyomi.core.designsystem.theme.scaled

private val TitleBottom = 8.dp

/** The title of a group of [TachiCardGroups], which leaves the room over it. */
@Composable
fun TachiGroupTitle(
    title: String,
    modifier: Modifier = Modifier,
) {
    TachiHeadingText(
        text = title,
        modifier =
            modifier
                .layoutId(TACHI_GROUP_TITLE)
                .padding(horizontal = TachiTokens.ListHorizontalMargin)
                .padding(bottom = scaled(TitleBottom)),
    )
}
