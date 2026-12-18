package eu.kanade.tachiyomi.feature.reader.shared

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

const val READER_ERROR_RETRY_TAG = "reader_error_retry"

/** The full-screen error of a reader: what failed and a Retry button that loads the chapter again. */
@Composable
fun ReaderErrorContent(
    error: ReaderError,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxSize().padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(space = 16.dp, alignment = Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = readerErrorMessage(error = error),
            style = MaterialTheme.typography.bodyLarge,
            textAlign = TextAlign.Center,
        )

        FilledTonalButton(
            onClick = onRetry,
            modifier = Modifier.heightIn(min = 48.dp).testTag(READER_ERROR_RETRY_TAG),
        ) {
            Text(text = stringResource(R.string.reader_retry))
        }
    }
}
