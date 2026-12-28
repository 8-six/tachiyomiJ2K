package eu.kanade.tachiyomi.feature.reader.shared.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.NonRestartableComposable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.layoutId
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import eu.kanade.tachiyomi.core.designsystem.theme.tachiFoldExit
import eu.kanade.tachiyomi.core.designsystem.theme.tachiUnfoldEnter
import eu.kanade.tachiyomi.core.ui.components.TACHI_GROUP_BREAK
import eu.kanade.tachiyomi.core.ui.components.TachiCardGroups
import eu.kanade.tachiyomi.core.ui.components.TachiFoldRow
import eu.kanade.tachiyomi.core.ui.components.TachiFoldRows
import eu.kanade.tachiyomi.core.ui.components.TachiGroupBreak
import eu.kanade.tachiyomi.core.ui.components.TachiGroupTitle
import eu.kanade.tachiyomi.core.ui.components.TachiValueRow
import eu.kanade.tachiyomi.feature.reader.shared.R

const val READER_SETTINGS_TAG = "reader_settings"

/** Settings a few readers change, closed under [label] and a [summary] of what is on. */
@Immutable
data class ReaderFold(
    val label: String,
    val summary: String,
    val rows: @Composable () -> Unit,
)

/** The settings sheet of both readers, over a [ReaderSettingsPanel]. */
@NonRestartableComposable
@Composable
fun ReaderSettingsSheet(
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    ReaderSheet(onDismiss = onDismiss, modifier = modifier, content = content)
}

/**
 * One list of cards, the most used settings first: the [rows] of [TachiCardGroups], then the [folds] and the way to
 * every reader setting.
 */
@Suppress("UnstableCollections") // Lists are allowlisted as stable in config/compose-stability.conf.
@Composable
fun ReaderSettingsPanel(
    folds: List<ReaderFold>,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
    rows: @Composable () -> Unit,
) {
    val title = stringResource(R.string.reader_settings)

    Column(
        modifier =
            modifier
                .testTag(READER_SETTINGS_TAG)
                // The sheet shows no title, so a screen reader hears it as the sheet opens.
                .semantics { paneTitle = title }
                .verticalScroll(rememberScrollState()),
    ) {
        TachiCardGroups {
            rows()
            TachiGroupTitle(title = stringResource(R.string.reader_more_settings))
            FoldGroups(folds = folds)
            TachiValueRow(
                label = stringResource(R.string.reader_all_settings),
                value = null,
                onClick = onOpenSettings,
                role = Role.Button,
                icon = Icons.AutoMirrored.Filled.KeyboardArrowRight,
            )
        }
    }
}

// Closed groups share a card, and an open one takes a card of its own.
@Suppress("UnstableCollections") // Lists are allowlisted as stable in config/compose-stability.conf.
@Composable
private fun FoldGroups(folds: List<ReaderFold>) {
    var expanded by rememberSaveable { mutableStateOf(emptySet<Int>()) }

    for ((index, fold) in folds.withIndex()) {
        val isExpanded = index in expanded

        if (index > 0) FoldBreak(isShown = isExpanded || index - 1 in expanded)

        TachiFoldRow(
            label = fold.label,
            summary = fold.summary,
            isExpanded = isExpanded,
            onExpandedChange = { isOpen -> expanded = if (isOpen) expanded + index else expanded - index },
        )
        TachiFoldRows(isExpanded = isExpanded, content = fold.rows)
    }

    FoldBreak(isShown = folds.lastIndex in expanded)
}

@Composable
private fun FoldBreak(isShown: Boolean) {
    AnimatedVisibility(
        visible = isShown,
        modifier = Modifier.layoutId(TACHI_GROUP_BREAK),
        enter = tachiUnfoldEnter(),
        exit = tachiFoldExit(),
    ) {
        TachiGroupBreak()
    }
}
