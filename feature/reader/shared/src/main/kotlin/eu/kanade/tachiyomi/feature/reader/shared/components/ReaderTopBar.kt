package eu.kanade.tachiyomi.feature.reader.shared.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTokens
import eu.kanade.tachiyomi.core.ui.components.TachiIconButton
import eu.kanade.tachiyomi.core.ui.components.TachiTopBar
import eu.kanade.tachiyomi.feature.reader.shared.R
import eu.kanade.tachiyomi.core.ui.R as UiR

/** J2K's reader toolbar: back, the work's title over the open chapter, and the reader's own [actions]. */
@Suppress("LongParameterList") // The two lines, their actions and the slot both readers fill.
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReaderTopBar(
    title: String,
    chapterTitle: String,
    onTitleClick: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    actions: @Composable RowScope.() -> Unit = {},
) {
    Surface(modifier = modifier, color = MaterialTheme.colorScheme.surfaceContainer) {
        TachiTopBar(
            title = {
                // Until the names are known there is nothing to press or to read out.
                if (title.isNotEmpty() || chapterTitle.isNotEmpty()) {
                    ReaderTitle(title = title, chapterTitle = chapterTitle, onClick = onTitleClick)
                }
            },
            navigationIcon = {
                TachiIconButton(
                    icon = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = stringResource(UiR.string.ui_back),
                    onClick = onBack,
                )
            },
            actions = actions,
            isTransparent = true,
        )
    }
}

// As in J2K, the title opens the work's details.
@Composable
private fun ReaderTitle(
    title: String,
    chapterTitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val label = stringResource(R.string.reader_open_entry)

    Column(
        modifier =
            modifier
                .clickable(onClickLabel = label, role = Role.Button, onClick = onClick)
                .heightIn(min = TachiTokens.TouchTarget),
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = chapterTitle,
            style = MaterialTheme.typography.bodySmall,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
