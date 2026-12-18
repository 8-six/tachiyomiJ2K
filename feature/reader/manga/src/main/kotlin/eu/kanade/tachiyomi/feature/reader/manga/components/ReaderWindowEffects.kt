package eu.kanade.tachiyomi.feature.reader.manga.components

import android.content.pm.ActivityInfo
import android.os.Build
import android.view.WindowManager
import androidx.activity.compose.LocalActivity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.platform.LocalView
import eu.kanade.tachiyomi.feature.reader.manga.state.CutoutBehavior
import eu.kanade.tachiyomi.feature.reader.shared.ReaderOrientation
import eu.kanade.tachiyomi.feature.reader.shared.ReaderSystemWindowEffects

/** The shared reader window changes, plus drawing under the cutout as the paged viewer's setting asks. */
@Composable
internal fun ReaderWindowEffects(
    isKeepScreenOn: Boolean,
    isSystemBarsHidden: Boolean,
    cutoutBehavior: CutoutBehavior,
    orientation: ReaderOrientation,
) {
    val activity = LocalActivity.current

    ReaderSystemWindowEffects(
        isKeepScreenOn = isKeepScreenOn,
        isSystemBarsHidden = isSystemBarsHidden,
        orientation = orientation,
    )

    DisposableEffect(activity, cutoutBehavior) {
        val window = activity?.window
        val previous = window?.attributes?.layoutInDisplayCutoutMode

        window?.attributes =
            window.attributes.apply {
                layoutInDisplayCutoutMode =
                    if (cutoutBehavior == CutoutBehavior.PAD) {
                        WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_DEFAULT
                    } else {
                        WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
                    }
            }

        onDispose {
            if (window != null && previous != null) {
                window.attributes = window.attributes.apply { layoutInDisplayCutoutMode = previous }
            }
        }
    }
}

/** J2K's custom brightness: the window's screen brightness, or null for the system's, undone when the reader leaves. */
@Composable
internal fun ReaderBrightnessEffect(windowBrightness: Float?) {
    val activity = LocalActivity.current

    DisposableEffect(activity, windowBrightness) {
        val window = activity?.window
        val previous = window?.attributes?.screenBrightness

        window?.attributes =
            window.attributes.apply {
                screenBrightness = windowBrightness ?: WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
            }

        onDispose {
            if (window != null && previous != null) {
                window.attributes = window.attributes.apply { screenBrightness = previous }
            }
        }
    }
}

/** J2K's HDR pages: the window's HDR colour mode lets Ultra HDR pages use the screen's full brightness. */
@Composable
internal fun ReaderHdrEffect(isHdr: Boolean) {
    val activity = LocalActivity.current

    DisposableEffect(activity, isHdr) {
        val window = activity?.window.takeIf { Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE }

        window?.colorMode = if (isHdr) ActivityInfo.COLOR_MODE_HDR else ActivityInfo.COLOR_MODE_DEFAULT

        onDispose { window?.colorMode = ActivityInfo.COLOR_MODE_DEFAULT }
    }
}

/** HDR pages need Android 14's HDR colour mode and a display that can show HDR. */
@Composable
@ReadOnlyComposable
internal fun isHdrSupported(): Boolean {
    val display = LocalView.current.display

    return Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE && display?.isHdr == true
}
