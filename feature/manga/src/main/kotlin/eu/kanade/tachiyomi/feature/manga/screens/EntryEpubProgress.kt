package eu.kanade.tachiyomi.feature.manga.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import eu.kanade.tachiyomi.feature.manga.R

// The export reads every chapter from disk; an indeterminate bar under the toolbar says it runs until the snackbar.
@Composable
internal fun EpubExportProgress(
    isExporting: Boolean,
    modifier: Modifier = Modifier,
) {
    val label = stringResource(R.string.entry_epub_exporting)

    AnimatedVisibility(visible = isExporting, modifier = modifier) {
        LinearProgressIndicator(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .semantics { contentDescription = label },
        )
    }
}
