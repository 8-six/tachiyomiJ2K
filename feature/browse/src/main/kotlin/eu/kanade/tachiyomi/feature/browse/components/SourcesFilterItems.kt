package eu.kanade.tachiyomi.feature.browse.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTokens
import eu.kanade.tachiyomi.core.designsystem.theme.scaled
import eu.kanade.tachiyomi.core.ui.components.TachiCheckbox
import eu.kanade.tachiyomi.core.ui.components.TachiCompactRow
import eu.kanade.tachiyomi.core.ui.components.TachiFoldArrow
import eu.kanade.tachiyomi.core.ui.components.TachiSwitch
import eu.kanade.tachiyomi.core.ui.components.tachiFold
import eu.kanade.tachiyomi.core.ui.components.tachiIndent
import eu.kanade.tachiyomi.domain.browse.SourcesFilterGroup
import eu.kanade.tachiyomi.feature.browse.R

private val RowSpacing = 16.dp
private val SwitchGap = 12.dp

/** The tag of a language's switch, whose row opens its sources instead. */
fun sourcesFilterSwitchTag(language: String): String = "sources_filter_switch_$language"

/**
 * A language and how many of its sources are shown. The row opens the sources and the switch turns the language on or
 * off. [onOpenChange] is null when the sources are always in view, as in a search.
 */
@Composable
internal fun SourcesFilterLanguageItem(
    group: SourcesFilterGroup,
    isOpen: Boolean,
    onOpenChange: ((Boolean) -> Unit)?,
    onToggle: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val title = languageTitle(group.language)

    TachiCompactRow(
        title = title,
        summary =
            if (group.checkedCount == 0) {
                stringResource(R.string.browse_sources_none_shown, group.count)
            } else {
                pluralStringResource(
                    id = R.plurals.browse_sources_shown,
                    count = group.count,
                    group.checkedCount,
                    group.count,
                )
            },
        icon = null,
        modifier =
            if (onOpenChange == null) {
                modifier
            } else {
                modifier.tachiFold(isExpanded = isOpen, onExpandedChange = onOpenChange)
            },
    ) {
        if (onOpenChange != null) TachiFoldArrow(isExpanded = isOpen)

        Box(
            contentAlignment = Alignment.Center,
            modifier =
                Modifier
                    .testTag(sourcesFilterSwitchTag(group.language))
                    .toggleable(value = group.isEnabled, role = Role.Switch, onValueChange = onToggle)
                    .semantics { contentDescription = title }
                    .heightIn(min = TachiTokens.TouchTarget)
                    .padding(horizontal = scaled(SwitchGap)),
        ) {
            TachiSwitch(checked = group.isEnabled)
        }
    }
}

/** A source, or a language's "All sources", with the checkbox that hides it from Browse when cleared. */
@Composable
internal fun SourcesFilterCheckItem(
    title: String,
    isChecked: Boolean,
    onToggle: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .heightIn(min = TachiTokens.TouchTarget)
                .toggleable(value = isChecked, role = Role.Checkbox, onValueChange = onToggle)
                .tachiIndent()
                .padding(horizontal = TachiTokens.ListHorizontalMargin),
        horizontalArrangement = Arrangement.spacedBy(scaled(RowSpacing)),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        TachiCheckbox(checked = isChecked)
    }
}
