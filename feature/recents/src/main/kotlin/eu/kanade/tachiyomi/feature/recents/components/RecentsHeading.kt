package eu.kanade.tachiyomi.feature.recents.components

import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTokens
import eu.kanade.tachiyomi.core.designsystem.theme.scaled
import eu.kanade.tachiyomi.core.ui.components.TachiHeadingText

private val HeadingTop = 20.dp
private val HeadingBottom = 8.dp

/** The title of a day or a month, over its rows. */
@Composable
internal fun RecentsHeading(
    title: String,
    modifier: Modifier = Modifier,
) {
    TachiHeadingText(
        text = title,
        modifier =
            modifier
                .padding(horizontal = TachiTokens.ListHorizontalMargin)
                .padding(top = scaled(HeadingTop), bottom = scaled(HeadingBottom)),
    )
}
