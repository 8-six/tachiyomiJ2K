package eu.kanade.tachiyomi.feature.library.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.LocalTachiSpacing
import eu.kanade.tachiyomi.core.ui.components.TachiFilledButton
import eu.kanade.tachiyomi.feature.library.R

private val EmptyShapeSize = 96.dp
private val EmptyIconSize = 40.dp
private const val NO_RESULT_FACE = "(･o･;)"

/** The library before its first work. */
@Composable
internal fun LibraryEmpty(
    onBrowse: () -> Unit,
    onImport: () -> Unit,
    isImportEnabled: Boolean,
    modifier: Modifier = Modifier,
) {
    val spacing = LocalTachiSpacing.current

    EmptyColumn(modifier = modifier) {
        EmptyShape()
        Text(
            text = stringResource(R.string.library_empty),
            style = MaterialTheme.typography.titleMedium,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = spacing.medium),
        )
        Text(
            text = stringResource(R.string.library_empty_hint),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        Row(
            horizontalArrangement = Arrangement.spacedBy(spacing.small),
            modifier = Modifier.padding(top = spacing.small),
        ) {
            TachiFilledButton(onClick = onBrowse) { Text(text = stringResource(R.string.library_browse)) }
            TachiFilledButton(
                onClick = onImport,
                enabled = isImportEnabled,
                colors = ButtonDefaults.filledTonalButtonColors(),
            ) { Text(text = stringResource(R.string.library_import)) }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun EmptyShape() {
    val colors = MaterialTheme.colorScheme

    Box(
        modifier =
            Modifier
                .size(EmptyShapeSize)
                .background(colors.secondaryContainer, MaterialShapes.Cookie9Sided.toShape()),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_library_books_24dp),
            contentDescription = null,
            tint = colors.onSecondaryContainer,
            modifier = Modifier.size(EmptyIconSize),
        )
    }
}

/** A search or a filter that no work matches, or another list with nothing in it, as [title] says. */
@Composable
internal fun LibraryNoResult(
    modifier: Modifier = Modifier,
    title: String = stringResource(R.string.library_no_results),
) {
    EmptyColumn(modifier = modifier) {
        Text(
            text = NO_RESULT_FACE,
            style = MaterialTheme.typography.displaySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.clearAndSetSemantics {},
        )
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.padding(top = LocalTachiSpacing.current.small),
        )
    }
}

@Composable
private fun EmptyColumn(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    val spacing = LocalTachiSpacing.current

    Column(
        modifier = modifier.fillMaxSize().padding(horizontal = spacing.large * 2, vertical = spacing.large),
        verticalArrangement = Arrangement.spacedBy(spacing.small, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
        content = content,
    )
}
