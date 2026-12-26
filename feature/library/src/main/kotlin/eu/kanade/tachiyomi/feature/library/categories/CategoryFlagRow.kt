package eu.kanade.tachiyomi.feature.library.categories

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.LocalTachiSpacing
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTokens
import eu.kanade.tachiyomi.core.designsystem.theme.scaled
import eu.kanade.tachiyomi.core.ui.components.TachiCheckbox
import eu.kanade.tachiyomi.feature.library.R

private val BoxSize = 18.dp
private val BoxBorder = 2.dp
private val BoxCorner = 2.dp
private val ExcludedIconSize = 14.dp
private val RowGap = 16.dp

/**
 * J2K's three-state box: a tap moves it from not set to included to excluded. Excluded shows a cross
 * in the error color, and screen readers hear the state by name.
 */
@Composable
internal fun CategoryFlagRow(
    label: String,
    flag: CategoryFlag,
    onChange: (CategoryFlag) -> Unit,
    modifier: Modifier = Modifier,
) {
    val state =
        stringResource(
            when (flag) {
                CategoryFlag.DEFAULT -> R.string.library_category_flag_default
                CategoryFlag.INCLUDED -> R.string.library_category_flag_included
                CategoryFlag.EXCLUDED -> R.string.library_category_flag_excluded
            },
        )

    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .heightIn(min = LocalTachiSpacing.current.rowHeight)
                .toggleable(value = flag != CategoryFlag.DEFAULT, role = Role.Checkbox) { onChange(flag.next()) }
                .semantics { stateDescription = state },
        horizontalArrangement = Arrangement.spacedBy(scaled(RowGap)),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(modifier = Modifier.size(TachiTokens.Icon), contentAlignment = Alignment.Center) {
            if (flag == CategoryFlag.EXCLUDED) {
                ExcludedBox()
            } else {
                TachiCheckbox(checked = flag == CategoryFlag.INCLUDED)
            }
        }

        Text(text = label, style = MaterialTheme.typography.bodyLarge)
    }
}

@Composable
private fun ExcludedBox() {
    val color = MaterialTheme.colorScheme.error

    Box(
        modifier = Modifier.size(BoxSize).border(BoxBorder, color, RoundedCornerShape(BoxCorner)),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = Icons.Filled.Close,
            contentDescription = null,
            modifier = Modifier.size(ExcludedIconSize),
            tint = color,
        )
    }
}
