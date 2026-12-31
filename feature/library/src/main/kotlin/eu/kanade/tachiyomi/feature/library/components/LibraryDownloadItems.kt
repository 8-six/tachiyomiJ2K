package eu.kanade.tachiyomi.feature.library.components

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import eu.kanade.tachiyomi.core.ui.components.TachiMenuItem
import eu.kanade.tachiyomi.feature.library.R
import eu.kanade.tachiyomi.feature.library.state.LibraryDownloadAmount

/** How much of the picked works to download, as entries of a menu. */
@Composable
internal fun LibraryDownloadItems(onPick: (LibraryDownloadAmount) -> Unit) {
    LibraryDownloadAmount.entries.forEach { amount ->
        TachiMenuItem(
            text = { Text(text = stringResource(amount.labelRes())) },
            onClick = { onPick(amount) },
        )
    }
}

private fun LibraryDownloadAmount.labelRes(): Int =
    when (this) {
        LibraryDownloadAmount.NEXT -> R.string.library_download_next
        LibraryDownloadAmount.NEXT_FIVE -> R.string.library_download_next_five
        LibraryDownloadAmount.UNREAD -> R.string.library_download_unread
        LibraryDownloadAmount.ALL -> R.string.library_download_all
    }
