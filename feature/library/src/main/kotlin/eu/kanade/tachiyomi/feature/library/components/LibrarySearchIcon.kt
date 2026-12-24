package eu.kanade.tachiyomi.feature.library.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import eu.kanade.tachiyomi.core.designsystem.theme.LocalReduceMotion
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTokens
import eu.kanade.tachiyomi.core.ui.components.TachiIconButton
import eu.kanade.tachiyomi.core.ui.components.TachiTooltip
import eu.kanade.tachiyomi.feature.library.R

// The search icon and the back arrow swap with a short fade and a small scale, not a cut.
@Composable
internal fun SearchLeadingIcon(
    isActive: Boolean,
    onClose: () -> Unit,
    onOpen: () -> Unit,
    onLongClick: (() -> Unit)?,
) {
    val isReduced = LocalReduceMotion.current

    AnimatedContent(
        targetState = isActive,
        transitionSpec = { searchIconSwap(isReduced) },
        label = "search icon",
    ) { isSearching ->
        if (isSearching) {
            TachiIconButton(
                icon = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = stringResource(R.string.library_search_close),
                onClick = onClose,
            )
        } else {
            SearchIconButton(onClick = onOpen, onLongClick = onLongClick)
        }
    }
}

@Composable
private fun SearchIconButton(
    onClick: () -> Unit,
    onLongClick: (() -> Unit)?,
) {
    val label = stringResource(R.string.library_search)

    TachiTooltip(label = label, isEnabled = onLongClick == null) {
        Box(
            modifier =
                Modifier
                    .size(TachiTokens.TouchTarget)
                    .clip(CircleShape)
                    .combinedClickable(
                        onClick = onClick,
                        onLongClick = onLongClick,
                        role = Role.Button,
                        onClickLabel = label,
                    ),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Default.Search,
                contentDescription = label,
                modifier = Modifier.size(TachiTokens.Icon),
            )
        }
    }
}

private const val SEARCH_ICON_SCALE = 0.85f

// Fade through with a light scale: the old icon leaves in 90 ms, the new one settles in as it fades in.
private fun searchIconSwap(isReduced: Boolean): ContentTransform {
    if (isReduced) return EnterTransition.None togetherWith ExitTransition.None

    val settle = tween<Float>(durationMillis = SEARCH_TEXT_MILLIS, delayMillis = 60)
    val enter = fadeIn(settle) + scaleIn(animationSpec = settle, initialScale = SEARCH_ICON_SCALE)

    return enter togetherWith fadeOut(tween(durationMillis = 90))
}
