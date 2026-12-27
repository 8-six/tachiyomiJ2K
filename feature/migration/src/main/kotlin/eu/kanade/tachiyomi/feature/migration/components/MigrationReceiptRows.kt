package eu.kanade.tachiyomi.feature.migration.components

import android.text.format.Formatter
import androidx.compose.foundation.clickable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.style.TextOverflow
import eu.kanade.tachiyomi.core.ui.components.TachiListItem
import eu.kanade.tachiyomi.core.ui.components.tachiItemColors
import eu.kanade.tachiyomi.feature.migration.R
import eu.kanade.tachiyomi.feature.migration.state.MigrationEditedField
import eu.kanade.tachiyomi.feature.migration.state.MigrationReceipt

/** One line for each kind of data that came along. Call it inside a card group. */
@Composable
internal fun ReceiptCarried(receipt: MigrationReceipt) {
    val bookmarks = counted(id = R.plurals.migration_count_bookmarks, count = receipt.bookmarkCount)
    val reads = counted(id = R.plurals.migration_count_read_chapters, count = receipt.readCount)

    (reads ?: bookmarks)?.let { text ->
        CarriedRow(text = text, details = bookmarks?.takeIf { reads != null })
    }

    counted(id = R.plurals.migration_count_history, count = receipt.history)?.let { text -> CarriedRow(text = text) }
    counted(id = R.plurals.migration_count_categories, count = receipt.categories.size)?.let { text ->
        CarriedRow(text = text, details = receipt.categories.joined(textLocale))
    }

    counted(id = R.plurals.migration_count_trackers, count = receipt.tracking)?.let { text ->
        CarriedRow(text = text, details = receipt.trackerNames.joined(textLocale))
    }

    counted(id = R.plurals.migration_count_downloads, count = receipt.downloads)?.let { text ->
        CarriedRow(text = text)
    }

    if (receipt.editedFields.isNotEmpty()) {
        CarriedRow(text = stringResource(R.string.migration_edited_details), details = editedNames(receipt))
    }
}

/** What stayed behind or could not move. Call it inside a card group. */
@Composable
internal fun ReceiptWarnings(receipt: MigrationReceipt) {
    if (receipt.unmatched.isNotEmpty()) UnmatchedRow(receipt = receipt)

    counted(id = R.plurals.migration_left_behind, count = receipt.downloadsLeft)?.let { text ->
        ReceiptRow(
            text = text,
            details = sizeText(receipt.downloadsLeftBytes),
            icon = painterResource(R.drawable.ic_delete_24dp),
        )
    }

    counted(id = R.plurals.migration_result_downloads_failed, count = receipt.downloadsFailed)?.let { text ->
        ReceiptRow(text = text, details = null, icon = rememberVectorPainter(Icons.Filled.Warning))
    }
}

@ReadOnlyComposable
@Composable
private fun sizeText(bytes: Long): String? =
    if (bytes > 0) {
        stringResource(R.string.migration_still_take, Formatter.formatShortFileSize(LocalContext.current, bytes))
    } else {
        null
    }

// The names can be many: two lines until the row is opened.
@Composable
private fun UnmatchedRow(receipt: MigrationReceipt) {
    var isExpanded by rememberSaveable { mutableStateOf(false) }
    var isCut by remember { mutableStateOf(false) }
    val isFold = isCut || isExpanded

    TachiListItem(
        modifier =
            if (isFold) Modifier.clickable(role = Role.Button) { isExpanded = !isExpanded } else Modifier,
        colors = tachiItemColors(),
        leadingContent = { Icon(imageVector = Icons.Filled.Warning, contentDescription = null) },
        trailingContent =
            if (isFold) {
                {
                    Icon(
                        imageVector =
                            if (isExpanded) Icons.Filled.KeyboardArrowUp else Icons.Filled.KeyboardArrowDown,
                        contentDescription = null,
                    )
                }
            } else {
                null
            },
        supportingContent = {
            Text(
                text = receipt.unmatched.joined(textLocale),
                maxLines = if (isExpanded) Int.MAX_VALUE else 1,
                overflow = TextOverflow.Ellipsis,
                onTextLayout = { layout -> if (!isExpanded) isCut = layout.hasVisualOverflow },
            )
        },
    ) {
        Text(pluralCount(id = R.plurals.migration_unmatched, count = receipt.unmatched.size))
    }
}

@Composable
private fun CarriedRow(
    text: String,
    details: String? = null,
) {
    ReceiptRow(text = text, details = details, icon = rememberVectorPainter(Icons.Filled.Check))
}

@Composable
private fun ReceiptRow(
    text: String,
    details: String?,
    icon: Painter,
) {
    TachiListItem(
        colors = tachiItemColors(),
        leadingContent = { Icon(painter = icon, contentDescription = null) },
        supportingContent = details?.ifEmpty { null }?.let { line -> { Text(line) } },
    ) {
        Text(text)
    }
}

@Composable
private fun editedNames(receipt: MigrationReceipt): String {
    val names = receipt.editedFields.map { field -> stringResource(field.labelRes()) }

    return names.joined(textLocale)
}

private fun MigrationEditedField.labelRes(): Int =
    when (this) {
        MigrationEditedField.TITLE -> R.string.migration_field_title
        MigrationEditedField.AUTHOR -> R.string.migration_field_author
        MigrationEditedField.ARTIST -> R.string.migration_field_artist
        MigrationEditedField.DESCRIPTION -> R.string.migration_field_description
        MigrationEditedField.GENRES -> R.string.migration_field_genres
        MigrationEditedField.STATUS -> R.string.migration_field_status
        MigrationEditedField.COVER -> R.string.migration_field_cover
    }
