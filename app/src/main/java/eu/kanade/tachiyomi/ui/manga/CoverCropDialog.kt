package eu.kanade.tachiyomi.ui.manga

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Rect
import android.net.Uri
import android.view.ViewGroup
import androidx.activity.ComponentActivity
import androidx.activity.ComponentDialog
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.lifecycle.lifecycleScope
import eu.kanade.tachiyomi.R
import eu.kanade.tachiyomi.util.system.toast
import eu.kanade.tachiyomi.util.system.withIOContext
import eu.kanade.tachiyomi.util.system.withUIContext
import kotlinx.coroutines.launch
import timber.log.Timber
import java.io.File
import kotlin.math.max
import kotlin.math.roundToInt

// 8SIX -->

/** A part of an image in its pixels, right and bottom excluded. */
data class CropRect(
    val left: Int,
    val top: Int,
    val right: Int,
    val bottom: Int,
)

/**
 * Lets a picked cover image be framed before it's used: drag to nudge it and pinch to zoom inside a 2:3 frame, like
 * library covers. "Use as is" keeps the whole image (covers are cropped to fit anyway).
 */
class CoverCropDialog(
    private val activity: ComponentActivity,
    private val uri: Uri,
    private val onResult: (Uri) -> Unit,
) {
    fun show() {
        val dialog = ComponentDialog(activity, android.R.style.Theme_Black_NoTitleBar_Fullscreen)
        val view = ComposeView(activity)
        dialog.setContentView(view, ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
        val bitmapState = mutableStateOf<Bitmap?>(null)
        view.setContent {
            eu.kanade.tachiyomi.util.compose.AppComposeTheme {
                Surface(color = Color.Black, contentColor = Color.White) {
                    CoverCropContent(
                        bitmap = bitmapState.value,
                        onCancel = { dialog.dismiss() },
                        onUseAsIs = {
                            dialog.dismiss()
                            onResult(uri)
                        },
                        onCrop = { rect ->
                            val bitmap = bitmapState.value ?: return@CoverCropContent
                            activity.lifecycleScope.launch {
                                val file = withIOContext { save(bitmap, rect) }
                                dialog.dismiss()
                                if (file != null) onResult(Uri.fromFile(file)) else activity.toast(R.string.failed_to_update_cover)
                            }
                        },
                    )
                }
            }
        }
        dialog.show()
        activity.lifecycleScope.launch {
            val bitmap = withIOContext { decode() }
            withUIContext {
                if (bitmap == null) {
                    // Not an image this can frame: use it as it was picked
                    dialog.dismiss()
                    onResult(uri)
                } else {
                    bitmapState.value = bitmap
                }
            }
        }
    }

    /** The image at most [MAX_SIDE] pixels on its longest side, which is more than any cover shows. */
    private fun decode(): Bitmap? =
        try {
            val resolver = activity.contentResolver
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
            var sample = 1
            while (max(bounds.outWidth, bounds.outHeight) / (sample * 2) >= MAX_SIDE) sample *= 2
            resolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = sample })
            }
        } catch (e: Exception) {
            Timber.w(e, "Could not open the cover to crop")
            null
        }

    private fun save(
        bitmap: Bitmap,
        rect: Rect,
    ): File? =
        try {
            val safe =
                Rect(
                    rect.left.coerceIn(0, bitmap.width - 1),
                    rect.top.coerceIn(0, bitmap.height - 1),
                    rect.right.coerceIn(1, bitmap.width),
                    rect.bottom.coerceIn(1, bitmap.height),
                )
            val cropped = Bitmap.createBitmap(bitmap, safe.left, safe.top, safe.width(), safe.height())
            File(activity.cacheDir, "cover_crop_${System.currentTimeMillis()}.jpg").also { file ->
                file.outputStream().use { cropped.compress(Bitmap.CompressFormat.JPEG, 95, it) }
            }
        } catch (e: Exception) {
            Timber.e(e, "Could not crop the cover")
            null
        }

    companion object {
        private const val MAX_SIDE = 2048

        /** The cover's aspect ratio, width over height, like library covers. */
        const val RATIO = 2f / 3f

        /**
         * The part of a [imageWidth]×[imageHeight] image inside a [frameWidth] wide frame (height from [RATIO]), when
         * the image is drawn at [scale] frame pixels per image pixel with its top left [offset] frame pixels from the
         * frame's.
         */
        fun visibleRect(
            imageWidth: Int,
            imageHeight: Int,
            frameWidth: Float,
            scale: Float,
            offsetX: Float,
            offsetY: Float,
        ): CropRect {
            val frameHeight = frameWidth / RATIO
            val left = (-offsetX / scale).roundToInt().coerceIn(0, imageWidth)
            val top = (-offsetY / scale).roundToInt().coerceIn(0, imageHeight)
            val right = ((frameWidth - offsetX) / scale).roundToInt().coerceIn(left, imageWidth)
            val bottom = ((frameHeight - offsetY) / scale).roundToInt().coerceIn(top, imageHeight)
            return CropRect(left, top, right, bottom)
        }
    }
}

@Composable
private fun CoverCropContent(
    bitmap: Bitmap?,
    onCancel: () -> Unit,
    onUseAsIs: () -> Unit,
    onCrop: (Rect) -> Unit,
) {
    Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
        Text(
            stringResource(R.string.crop_cover),
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.padding(16.dp),
        )
        Text(
            stringResource(R.string.crop_cover_hint),
            style = MaterialTheme.typography.bodyMedium,
            color = Color.White.copy(alpha = 0.7f),
            modifier = Modifier.padding(horizontal = 16.dp),
        )
        Box(Modifier.weight(1f).fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
            if (bitmap == null) {
                CircularProgressIndicator()
            } else {
                CropFrame(bitmap, onCrop)
            }
        }
        Row(
            Modifier.fillMaxWidth().padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
        ) {
            TextButton(onClick = onCancel) { Text(stringResource(android.R.string.cancel)) }
            TextButton(onClick = onUseAsIs, enabled = bitmap != null) { Text(stringResource(R.string.use_as_is)) }
            Button(onClick = { cropRequest.value?.invoke() }, enabled = bitmap != null) { Text(stringResource(R.string.crop)) }
        }
    }
}

/** Set by the frame: reads where the image is now and hands its visible part to the crop. */
private val cropRequest = mutableStateOf<(() -> Unit)?>(null)

@Composable
private fun CropFrame(
    bitmap: Bitmap,
    onCrop: (Rect) -> Unit,
) {
    val image = remember(bitmap) { bitmap.asImageBitmap() }
    BoxWithConstraints(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        val density = LocalDensity.current
        // As wide as fits while the 2:3 frame also fits the height
        val frameWidthPx = with(density) { minOf(maxWidth.toPx(), maxHeight.toPx() * CoverCropDialog.RATIO) }
        val frameHeightPx = frameWidthPx / CoverCropDialog.RATIO
        // The smallest scale still fills the frame, so there's never an empty edge
        val minScale = max(frameWidthPx / bitmap.width, frameHeightPx / bitmap.height)
        var scale by remember(bitmap, frameWidthPx) { mutableFloatStateOf(minScale) }
        var offset by remember(bitmap, frameWidthPx) {
            mutableStateOf(Offset((frameWidthPx - bitmap.width * minScale) / 2f, (frameHeightPx - bitmap.height * minScale) / 2f))
        }

        fun clamp(
            o: Offset,
            s: Float,
        ) = Offset(
            o.x.coerceIn(frameWidthPx - bitmap.width * s, 0f),
            o.y.coerceIn(frameHeightPx - bitmap.height * s, 0f),
        )
        cropRequest.value = {
            val r = CoverCropDialog.visibleRect(bitmap.width, bitmap.height, frameWidthPx, scale, offset.x, offset.y)
            onCrop(Rect(r.left, r.top, r.right, r.bottom))
        }
        val frameWidthDp = with(density) { frameWidthPx.toDp() }
        val frameHeightDp = with(density) { frameHeightPx.toDp() }
        Box(
            Modifier
                .size(frameWidthDp, frameHeightDp)
                .clipToBounds()
                .background(Color.DarkGray)
                .border(2.dp, MaterialTheme.colorScheme.primary)
                .pointerInput(bitmap, frameWidthPx) {
                    detectTransformGestures { centroid, pan, zoom, _ ->
                        val newScale = (scale * zoom).coerceIn(minScale, minScale * 8f)
                        // Zoom around the fingers, then move with them
                        val factor = newScale / scale
                        val zoomed = Offset(centroid.x - (centroid.x - offset.x) * factor, centroid.y - (centroid.y - offset.y) * factor)
                        scale = newScale
                        offset = clamp(zoomed + pan, newScale)
                    }
                },
        ) {
            Canvas(Modifier.fillMaxSize()) {
                drawImage(
                    image,
                    dstOffset = IntOffset(offset.x.roundToInt(), offset.y.roundToInt()),
                    dstSize = IntSize((bitmap.width * scale).roundToInt(), (bitmap.height * scale).roundToInt()),
                )
            }
        }
    }
}
// 8SIX <--
