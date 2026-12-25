package eu.kanade.tachiyomi.feature.reader.shared.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.SheetValue
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import eu.kanade.tachiyomi.core.ui.components.TachiModalBottomSheet

// With the sheet's handle above it, about a third of the page stays in sight.
private const val SHORT_WINDOW_SHARE = 0.6f

/**
 * A sheet over the page. On a short window half of it would show little more than its title, so it opens in full and
 * leaves the top of the page in sight instead.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ReaderSheet(
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    val window = readerWindowSize()
    val half = setOf(SheetValue.PartiallyExpanded).takeUnless { window.isShort }.orEmpty()
    val room = if (window.isShort) Modifier.heightIn(max = window.height * SHORT_WINDOW_SHARE) else Modifier

    TachiModalBottomSheet(
        onDismissRequest = onDismiss,
        modifier = modifier,
        sheetState =
            rememberBottomSheetState(
                initialValue = SheetValue.Hidden,
                enabledValues = half + SheetValue.Hidden + SheetValue.Expanded,
            ),
    ) {
        Column(modifier = room, content = content)
    }
}
