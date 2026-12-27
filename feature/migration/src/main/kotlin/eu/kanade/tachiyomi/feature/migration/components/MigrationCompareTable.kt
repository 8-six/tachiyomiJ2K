package eu.kanade.tachiyomi.feature.migration.components

import android.text.format.DateUtils
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTokens
import eu.kanade.tachiyomi.core.designsystem.theme.scaled
import eu.kanade.tachiyomi.core.ui.components.TachiCardGroups
import eu.kanade.tachiyomi.core.ui.components.tachiCardColor
import eu.kanade.tachiyomi.core.ui.text.languageName
import eu.kanade.tachiyomi.feature.migration.R
import eu.kanade.tachiyomi.feature.migration.state.MigrationSide

private const val UNKNOWN_MARK = "–"
private const val VALUE_WEIGHT = 1.3f

/** What changes between the two works, one line of a card group for each fact. Call it inside [TachiCardGroups]. */
@Suppress("MultipleEmitters", "ComposeMultipleContentEmitters") // Each row is a card of the caller's group.
@Composable
internal fun MigrationCompareTable(
    work: MigrationSide,
    destination: MigrationSide?,
) {
    val chapters = destination?.chapterCount
    val old = work.chapterCount ?: 0
    val latest = destination?.lastChapterDate ?: 0
    val isNewer = latest > work.lastChapterDate
    val colors = MaterialTheme.colorScheme

    CompareRow(
        label = stringResource(R.string.migration_compare_chapters),
        sides = SidePair(work = work, destination = destination),
        old = work.chapterCount?.toString(),
        new = chapters?.toString(),
        newColor =
            when {
                chapters == null || chapters == old -> colors.onSurface
                chapters > old -> colors.primary
                else -> colors.error
            },
    )
    CompareRow(
        label = stringResource(R.string.migration_compare_latest),
        sides = SidePair(work = work, destination = destination),
        old = dateText(work.lastChapterDate),
        new = destination?.run { dateText(lastChapterDate) },
        newColor =
            if (isNewer) colors.primary else colors.onSurface,
    )
    CompareRow(
        label = stringResource(R.string.migration_compare_language),
        sides = SidePair(work = work, destination = destination),
        old = languageText(work),
        new = destination?.let { side -> languageText(side) },
    )
    CompareRow(
        label = stringResource(R.string.migration_compare_read),
        sides = SidePair(work = work, destination = destination),
        old = work.readCount?.toString(),
        new = destination?.readCount?.toString(),
    )
}

@Immutable
private data class SidePair(
    val work: MigrationSide,
    val destination: MigrationSide?,
)

@Suppress("LongParameterList") // One fact of the two works: its name, both values and who they belong to.
@Composable
private fun CompareRow(
    label: String,
    sides: SidePair,
    old: String?,
    new: String?,
    newColor: Color = MaterialTheme.colorScheme.onSurface,
) {
    val unknown = stringResource(R.string.migration_unknown)
    val description =
        stringResource(
            R.string.migration_compare_description,
            label,
            sourceLabel(sides.work),
            old ?: unknown,
            sides.destination?.let { side -> sourceLabel(side) } ?: stringResource(R.string.migration_compare_new),
            new ?: unknown,
        )

    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .background(tachiCardColor())
                .heightIn(min = TachiTokens.TouchTarget)
                .padding(horizontal = scaled(8.dp), vertical = scaled(4.dp))
                .clearAndSetSemantics { contentDescription = description },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = old ?: UNKNOWN_MARK,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.weight(VALUE_WEIGHT),
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.weight(1f),
        )
        Text(
            text = new ?: UNKNOWN_MARK,
            style = MaterialTheme.typography.bodyLarge,
            color = newColor,
            textAlign = TextAlign.Center,
            modifier = Modifier.weight(VALUE_WEIGHT),
        )
    }
}

private fun dateText(millis: Long): String? =
    if (millis > 0) DateUtils.getRelativeTimeSpanString(millis).toString() else null

@ReadOnlyComposable
@Composable
private fun languageText(side: MigrationSide): String? =
    side.sourceLanguage.ifBlank { null }?.let { tag ->
        languageName(languageTag = tag, displayLocale = textLocale)
    }
