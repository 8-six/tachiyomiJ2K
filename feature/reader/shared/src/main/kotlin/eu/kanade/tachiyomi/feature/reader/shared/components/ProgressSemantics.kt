package eu.kanade.tachiyomi.feature.reader.shared.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import eu.kanade.tachiyomi.feature.reader.shared.R

/** Names a chapter's slider [label] and says the place it stands at, instead of a percent of its track. */
@Composable
fun Modifier.progressSemantics(
    label: String,
    progress: ReaderProgressState,
): Modifier {
    val place = stringResource(R.string.reader_position_spoken, progress.position, progress.total)

    return semantics {
        contentDescription = label

        if (progress.position.isNotEmpty()) stateDescription = place
    }
}
