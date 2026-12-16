package eu.kanade.tachiyomi.ui.main.screens

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import eu.kanade.tachiyomi.R
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.ui.main.components.PlaceholderScaffold
import eu.kanade.tachiyomi.ui.navigation.RecentsMode

@Composable
fun RecentsScreen(
    mode: RecentsMode,
    modifier: Modifier = Modifier,
) {
    val titleRes =
        when (mode) {
            RecentsMode.GROUPED -> R.string.recents
            RecentsMode.ALL -> R.string.all
        }

    PlaceholderScaffold(
        titleRes = titleRes,
        messageRes = R.string.recents_placeholder,
        modifier = modifier,
    )
}

@Preview
@Composable
private fun RecentsScreenPreview() {
    TachiTheme(dynamicColor = false) {
        RecentsScreen(mode = RecentsMode.GROUPED)
    }
}
