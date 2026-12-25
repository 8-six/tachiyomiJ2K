package eu.kanade.tachiyomi.feature.reader.shared.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.navigationBarsIgnoringVisibility
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import eu.kanade.tachiyomi.core.designsystem.theme.LocalTachiSpacing

/** J2K's bottom chrome: the progress row over the row of shortcuts. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ReaderBottomBar(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    val spacing = LocalTachiSpacing.current

    Surface(modifier = modifier, color = MaterialTheme.colorScheme.surfaceContainer) {
        Column(
            // The bar's room is kept while the system bars are hidden, so it does not move as they come and go.
            modifier =
                Modifier
                    .windowInsetsPadding(WindowInsets.navigationBarsIgnoringVisibility)
                    .padding(spacing.small),
            verticalArrangement = Arrangement.spacedBy(spacing.small),
            content = content,
        )
    }
}
