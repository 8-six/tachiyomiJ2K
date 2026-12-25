package eu.kanade.tachiyomi.feature.more.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTokens
import eu.kanade.tachiyomi.core.ui.components.TachiSectionTitle

@Composable
internal fun StatsSection(
    title: String,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
    ) {
        TachiSectionTitle(title = title, isOverCards = false)
        Box(modifier = Modifier.padding(horizontal = TachiTokens.ListHorizontalMargin)) { content() }
    }
}
