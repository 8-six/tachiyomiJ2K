package eu.kanade.tachiyomi.feature.library.components

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTokens
import eu.kanade.tachiyomi.core.designsystem.theme.scaled
import eu.kanade.tachiyomi.core.ui.components.TachiTextButton
import eu.kanade.tachiyomi.core.ui.cover.fadesWithPage
import eu.kanade.tachiyomi.feature.library.R

const val LIBRARY_FILTER_TIP_TAG = "library_filter_tip"

/** J2K's first-run tip pointing at the Library tab, with a hide action that retires it. */
@Composable
internal fun LibraryFilterTip(
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.fadesWithPage().testTag(LIBRARY_FILTER_TIP_TAG),
        shape = RoundedCornerShape(percent = 50),
        color = MaterialTheme.colorScheme.primary,
        contentColor = MaterialTheme.colorScheme.onPrimary,
        shadowElevation = 6.dp,
    ) {
        Row(
            modifier =
                Modifier
                    .padding(start = scaled(20.dp), end = scaled(8.dp), top = scaled(8.dp), bottom = scaled(8.dp)),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(R.string.library_filter_tip),
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.weight(1f),
            )
            TachiTextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = TachiTokens.TouchTarget),
            ) {
                Text(
                    text = stringResource(R.string.library_filter_tip_hide),
                    color = MaterialTheme.colorScheme.onPrimary,
                )
            }
        }
    }
}

@Preview(widthDp = 360)
@Composable
private fun LibraryFilterTipPreview() {
    TachiTheme(dynamicColor = false) {
        LibraryFilterTip(onDismiss = {}, modifier = Modifier.padding(16.dp))
    }
}
