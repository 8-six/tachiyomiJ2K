package eu.kanade.tachiyomi.ui.main.screens

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import eu.kanade.tachiyomi.R
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.ui.main.components.PlaceholderScaffold

@Composable
fun HistoryScreen(modifier: Modifier = Modifier) {
    PlaceholderScaffold(
        titleRes = R.string.history,
        messageRes = R.string.history_placeholder,
        modifier = modifier,
    )
}

@Preview
@Composable
private fun HistoryScreenPreview() {
    TachiTheme(dynamicColor = false) {
        HistoryScreen()
    }
}
