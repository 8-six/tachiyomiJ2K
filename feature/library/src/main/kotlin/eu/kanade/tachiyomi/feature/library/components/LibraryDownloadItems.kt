package eu.kanade.tachiyomi.feature.library.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import eu.kanade.tachiyomi.core.ui.components.TachiMenuAction
import eu.kanade.tachiyomi.feature.library.R
import eu.kanade.tachiyomi.feature.library.state.LibraryDownloadAmount

/** How much of the picked works to download, as entries of a menu. */
@Composable
internal fun LibraryDownloadItems(onPick: (LibraryDownloadAmount) -> Unit) {
    LibraryDownloadAmount.entries.forEach { amount ->
        TachiMenuAction(
            label = stringResource(amount.labelRes()),
            icon = painterResource(amount.iconRes()),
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

private fun LibraryDownloadAmount.iconRes(): Int =
    when (this) {
        LibraryDownloadAmount.NEXT -> R.drawable.ic_arrow_downward_24dp
        LibraryDownloadAmount.NEXT_FIVE -> R.drawable.ic_chevron_double_down_24dp
        LibraryDownloadAmount.UNREAD -> R.drawable.ic_eye_down_24dp
        LibraryDownloadAmount.ALL -> R.drawable.ic_file_download_24dp
    }
