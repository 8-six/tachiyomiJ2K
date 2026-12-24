package eu.kanade.tachiyomi.feature.reader.shared

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.ui.components.TachiTextButton

@Composable
fun ReaderChapterBar(
    state: ReaderChapterBarState,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        TachiTextButton(
            onClick = onPrevious,
            enabled = state.isEnabled && state.hasPreviousChapter,
            modifier = Modifier.heightIn(min = 48.dp),
        ) {
            Text(stringResource(R.string.reader_previous_chapter))
        }

        TachiTextButton(
            onClick = onNext,
            enabled = state.isEnabled && state.hasNextChapter,
            modifier = Modifier.heightIn(min = 48.dp),
        ) {
            Text(stringResource(R.string.reader_next_chapter))
        }
    }
}
