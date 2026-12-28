package eu.kanade.tachiyomi.feature.recents.screens

import android.graphics.Bitmap
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.performSemanticsAction
import coil3.annotation.ExperimentalCoilApi
import coil3.asImage
import coil3.compose.AsyncImagePreviewHandler
import coil3.compose.LocalAsyncImagePreviewHandler
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme

private const val COVER_COLOR = 0xFF5B7DB1.toInt()

/** Shows a screen of Recents where every cover is a plain color. */
@OptIn(ExperimentalCoilApi::class)
internal fun ComposeContentTestRule.setRecentsContent(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit,
) {
    val cover = Bitmap.createBitmap(15, 22, Bitmap.Config.ARGB_8888).apply { eraseColor(COVER_COLOR) }.asImage()

    setContent {
        CompositionLocalProvider(
            LocalInspectionMode provides true,
            LocalAsyncImagePreviewHandler provides AsyncImagePreviewHandler { cover },
        ) {
            TachiTheme(darkTheme = darkTheme, dynamicColor = false, content = content)
        }
    }
}

/** Presses what has [tag] without a touch, which would leave its ripple in the image, never the same twice. */
internal fun ComposeContentTestRule.press(tag: String) {
    // An icon button's tag is on the tooltip around it.
    val tagged = hasTestTag(tag) or hasAnyAncestor(hasTestTag(tag))

    onNode(hasClickAction() and tagged).performSemanticsAction(SemanticsActions.OnClick)
}
