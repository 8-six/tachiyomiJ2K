package eu.kanade.tachiyomi.ui.security

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import eu.kanade.tachiyomi.R
import eu.kanade.tachiyomi.core.designsystem.theme.LocalTachiSpacing
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTokens
import eu.kanade.tachiyomi.core.ui.components.TachiFilledButton

/**
 * The opaque cover of a locked app. J2K showed only the system prompt over a blank activity; the button brings
 * the prompt back after an error instead of leaving the user on an empty screen.
 */
@Composable
fun LockScreenContent(
    onUnlock: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = LocalTachiSpacing.current

    Surface(modifier = modifier.testTag(LOCK_GATE_TAG), color = MaterialTheme.colorScheme.surface) {
        Column(
            modifier =
                Modifier
                    .fillMaxSize()
                    .safeDrawingPadding()
                    .padding(spacing.large),
            verticalArrangement = Arrangement.spacedBy(spacing.medium, Alignment.CenterVertically),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Icon(
                imageVector = Icons.Filled.Lock,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(TachiTokens.Icon * 2),
            )
            Text(
                text = stringResource(R.string.unlock_library),
                style = MaterialTheme.typography.titleLarge,
                textAlign = TextAlign.Center,
            )
            TachiFilledButton(onClick = onUnlock) {
                Text(text = stringResource(R.string.unlock))
            }
        }
    }
}

@Preview
@Composable
private fun LockScreenPreview() {
    TachiTheme(dynamicColor = false) {
        LockScreenContent(onUnlock = {})
    }
}
