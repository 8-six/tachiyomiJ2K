package eu.kanade.tachiyomi.crash

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.R
import eu.kanade.tachiyomi.core.designsystem.theme.scaled
import eu.kanade.tachiyomi.core.ui.components.TachiFilledButton
import eu.kanade.tachiyomi.core.ui.components.TachiOutlinedButton

/** J2K's crash screen: what happened, the stack trace, and the two ways on. */
@Composable
internal fun CrashContent(
    stackTrace: String,
    onShare: () -> Unit,
    onRestart: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(modifier = modifier.fillMaxSize()) {
        Column(modifier = Modifier.safeDrawingPadding().padding(scaled(16.dp))) {
            Column(
                modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(scaled(12.dp)),
            ) {
                Text(
                    text = stringResource(R.string.crash_screen_title),
                    style = MaterialTheme.typography.headlineMedium,
                    modifier = Modifier.semantics { heading() },
                )
                Text(
                    text = stringResource(R.string.crash_screen_description, stringResource(R.string.app_name)),
                    style = MaterialTheme.typography.bodyLarge,
                )
                Text(
                    text = stackTrace,
                    style = MaterialTheme.typography.bodySmall,
                    fontFamily = FontFamily.Monospace,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            TachiFilledButton(onClick = onShare, modifier = Modifier.fillMaxWidth().padding(top = scaled(12.dp))) {
                Text(stringResource(R.string.crash_screen_share))
            }

            TachiOutlinedButton(onClick = onRestart, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.crash_screen_restart))
            }
        }
    }
}
