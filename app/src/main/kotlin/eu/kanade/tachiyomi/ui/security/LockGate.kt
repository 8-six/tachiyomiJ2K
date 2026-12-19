package eu.kanade.tachiyomi.ui.security

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics

const val LOCK_GATE_TAG = "lock_gate"

/**
 * Covers [content] with the lock screen while [isLocked]. The content stays composed underneath, so the back
 * stack and the screen the user was on come back as they were; it leaves the semantics tree while covered so a
 * screen reader cannot read it.
 */
@Composable
fun LockGate(
    isLocked: Boolean,
    onUnlock: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Box(modifier = modifier.fillMaxSize()) {
        Box(
            modifier =
                if (isLocked) {
                    Modifier.fillMaxSize().clearAndSetSemantics {}
                } else {
                    Modifier.fillMaxSize()
                },
        ) {
            content()
        }

        // Appearing is instant so the content never shows for a frame; the cover fades out after an unlock.
        AnimatedVisibility(
            visible = isLocked,
            enter = EnterTransition.None,
            exit = fadeOut(animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec()),
        ) {
            LockScreenContent(onUnlock = onUnlock, modifier = Modifier.fillMaxSize())
        }
    }
}
