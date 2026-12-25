package eu.kanade.tachiyomi.feature.reader.shared.components

import androidx.compose.foundation.layout.sizeIn
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTokens
import eu.kanade.tachiyomi.core.ui.components.TachiTonalIconButton
import eu.kanade.tachiyomi.core.ui.components.TachiTooltip
import eu.kanade.tachiyomi.feature.reader.shared.R
import eu.kanade.tachiyomi.feature.reader.shared.TransitionSide

/** Opens the chapter before or after the open one. */
@Composable
fun ReaderChapterButton(
    side: TransitionSide,
    isEnabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isNext = side == TransitionSide.NEXT
    val label = stringResource(if (isNext) R.string.reader_next_chapter else R.string.reader_previous_chapter)
    val icon = if (isNext) R.drawable.ic_reader_skip_next_24dp else R.drawable.ic_reader_skip_previous_24dp

    TachiTooltip(label = label, modifier = modifier) {
        TachiTonalIconButton(
            onClick = onClick,
            modifier = Modifier.sizeIn(minWidth = TachiTokens.TouchTarget, minHeight = TachiTokens.TouchTarget),
            enabled = isEnabled,
        ) {
            Icon(painter = painterResource(icon), contentDescription = label)
        }
    }
}
