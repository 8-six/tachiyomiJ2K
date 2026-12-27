package eu.kanade.tachiyomi.feature.migration.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTokens
import eu.kanade.tachiyomi.core.designsystem.theme.scaled
import eu.kanade.tachiyomi.core.ui.components.TachiButtonPair
import eu.kanade.tachiyomi.core.ui.components.TachiCardGroups
import eu.kanade.tachiyomi.core.ui.components.TachiGroupBreak
import eu.kanade.tachiyomi.core.ui.components.TachiGroupTitle
import eu.kanade.tachiyomi.core.ui.components.TachiModalBottomSheet
import eu.kanade.tachiyomi.core.ui.components.TachiPairButton
import eu.kanade.tachiyomi.core.ui.components.TachiSheetHeader
import eu.kanade.tachiyomi.core.ui.components.tachiCardColor
import eu.kanade.tachiyomi.core.ui.cover.CoverImage
import eu.kanade.tachiyomi.core.ui.cover.sourceCover
import eu.kanade.tachiyomi.domain.migration.MigrationMode
import eu.kanade.tachiyomi.feature.migration.R
import eu.kanade.tachiyomi.feature.migration.components.ReceiptCarried
import eu.kanade.tachiyomi.feature.migration.components.ReceiptWarnings
import eu.kanade.tachiyomi.feature.migration.components.counted
import eu.kanade.tachiyomi.feature.migration.components.sourceLabel
import eu.kanade.tachiyomi.feature.migration.state.MigrationReceipt
import kotlinx.coroutines.launch
import eu.kanade.tachiyomi.core.ui.R as UiR

const val MIGRATION_RECEIPT_TAG = "migration_receipt"

/** Everything the migration took along, and what it could not, for the page of the new work. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MigrationReceiptSheet(
    receipt: MigrationReceipt,
    onLibraryOpen: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scope = rememberCoroutineScope()
    val sheet =
        rememberBottomSheetState(
            initialValue = SheetValue.Hidden,
            enabledValues = remember { setOf(SheetValue.Hidden, SheetValue.Expanded) },
        )

    fun leaveBy(action: () -> Unit) {
        scope.launch { sheet.hide() }.invokeOnCompletion { action() }
    }

    TachiModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheet, modifier = modifier) {
        MigrationReceiptContent(
            receipt = receipt,
            onLibraryOpen = { leaveBy(onLibraryOpen) },
            onDismiss = { leaveBy(onDismiss) },
        )
    }
}

@Composable
fun MigrationReceiptContent(
    receipt: MigrationReceipt,
    onLibraryOpen: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val title =
        when (receipt.mode) {
            MigrationMode.MOVE -> R.string.migration_result_title
            MigrationMode.COPY -> R.string.migration_receipt_copied
        }

    Column(modifier = modifier.fillMaxWidth()) {
        TachiSheetHeader(title = stringResource(title), edge = TachiTokens.CardTextMargin)
        Column(
            modifier =
                Modifier
                    .weight(weight = 1f, fill = false)
                    .verticalScroll(rememberScrollState())
                    .testTag(MIGRATION_RECEIPT_TAG),
        ) {
            TachiCardGroups {
                ReceiptWork(receipt = receipt)
                TachiGroupBreak()
                ReceiptCarried(receipt = receipt)

                if (receipt.hasWarnings) {
                    TachiGroupTitle(stringResource(R.string.migration_attention))
                    ReceiptWarnings(receipt = receipt)
                }
            }
        }

        TachiButtonPair(
            other =
                TachiPairButton(
                    label = stringResource(R.string.migration_back_to_library),
                    icon = rememberVectorPainter(Icons.AutoMirrored.Filled.ArrowBack),
                    onClick = onLibraryOpen,
                ),
            main =
                TachiPairButton(
                    label = stringResource(R.string.migration_open_work),
                    icon = painterResource(UiR.drawable.ic_book_24dp),
                    onClick = onDismiss,
                ),
            modifier = Modifier.padding(horizontal = TachiTokens.CardMargin, vertical = scaled(8.dp)),
        )
    }
}

@Composable
private fun ReceiptWork(receipt: MigrationReceipt) {
    val destination = receipt.destination
    val origin =
        when (receipt.mode) {
            MigrationMode.MOVE -> R.string.migration_receipt_left
            MigrationMode.COPY -> R.string.migration_receipt_kept
        }

    val place =
        listOfNotNull(
            sourceLabel(destination),
            counted(id = R.plurals.migration_candidate_chapters, count = destination.chapterCount ?: 0),
        ).joinToString(separator = " · ")

    Row(
        modifier = Modifier.fillMaxWidth().background(tachiCardColor()).padding(scaled(12.dp)),
        horizontalArrangement = Arrangement.spacedBy(scaled(16.dp)),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CoverImage(
            model = sourceCover(sourceId = destination.key.sourceId, url = destination.coverUrl),
            contentDescription = null,
            shape = MaterialTheme.shapes.small,
            modifier = Modifier.size(TachiTokens.LargeCover),
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(text = destination.title, style = MaterialTheme.typography.titleMedium)
            Text(
                text = place,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.primary,
            )
            Text(
                text = stringResource(origin, sourceLabel(receipt.source)),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
