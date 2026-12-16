package eu.kanade.tachiyomi.ui.main.screens

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import eu.kanade.tachiyomi.R
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.ui.main.components.PlaceholderScaffold

@Composable
fun UpdatesScreen(modifier: Modifier = Modifier) {
    PlaceholderScaffold(
        titleRes = R.string.updates,
        messageRes = R.string.updates_placeholder,
        modifier = modifier,
    )
}

@Preview
@Composable
private fun UpdatesScreenPreview() {
    TachiTheme(dynamicColor = false) {
        UpdatesScreen()
    }
}
