package eu.kanade.tachiyomi.data.download

import android.content.res.Resources
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import eu.kanade.tachiyomi.core.download.DownloadPath
import eu.kanade.tachiyomi.core.download.DownloadStorage
import eu.kanade.tachiyomi.core.download.TallImageSplitPolicy
import eu.kanade.tachiyomi.core.download.TallImageSplitter
import eu.kanade.tachiyomi.core.download.child
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.util.Locale

/**
 * Splits tall manga pages into JPEG parts with BitmapFactory. Decoding and encoding are serialized across concurrent
 * chapter workers so only one full-page bitmap is held at a time. The original is replaced only when every part is
 * written; any decoding or storage failure keeps the original page.
 */
class AndroidTallImageSplitter(
    private val storage: DownloadStorage,
    private val enabled: () -> Boolean,
    private val maxPartHeightPx: Int = defaultMaxPartHeight(),
) : TallImageSplitter {
    private val lock = Any()

    override fun split(path: DownloadPath): Boolean {
        val fileName = path.name ?: return false

        return if (!enabled() || "__" in fileName) {
            true
        } else {
            synchronized(lock) { splitTall(path = path, fileName = fileName) }
        }
    }

    private fun splitTall(
        path: DownloadPath,
        fileName: String,
    ): Boolean {
        val bytes = storage.readBytes(path) ?: return false
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }

        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        val isTall =
            bounds.outWidth > 0 &&
                bounds.outHeight > 0 &&
                TallImageSplitPolicy.shouldSplit(
                    enabled = true,
                    fileName = fileName,
                    isAnimated = isAnimated(bytes),
                    width = bounds.outWidth,
                    height = bounds.outHeight,
                )

        return if (isTall) writeParts(path = path, fileName = fileName, bytes = bytes) else true
    }

    private fun writeParts(
        path: DownloadPath,
        fileName: String,
        bytes: ByteArray,
    ): Boolean {
        val bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: return false
        val partPaths = mutableListOf<DownloadPath>()

        return try {
            val partCount = (bitmap.height - 1) / maxPartHeightPx + 1
            val splitHeight = bitmap.height / partCount
            val baseName = fileName.substringBeforeLast('.')

            for (index in 0 until partCount) {
                val top = index * splitHeight
                val height = if (index == partCount - 1) bitmap.height - top else splitHeight
                val part = Bitmap.createBitmap(bitmap, 0, top, bitmap.width, height)
                val output = ByteArrayOutputStream()

                try {
                    if (!part.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, output)) {
                        throw IOException("Cannot encode split page")
                    }
                } finally {
                    part.recycle()
                }

                val partPath =
                    DownloadPath(path.segments.dropLast(1))
                        .child(String.format(Locale.ROOT, "%s__%03d.jpg", baseName, index + 1))

                storage.writeBytes(partPath, output.toByteArray())
                partPaths += partPath
            }

            storage.delete(path)
            true
        } catch (_: Exception) {
            partPaths.forEach(storage::delete)

            false
        } finally {
            bitmap.recycle()
        }
    }

    private fun isAnimated(bytes: ByteArray): Boolean {
        val headerLength = if (bytes.size < HEADER_BYTES) bytes.size else HEADER_BYTES
        val header = bytes.copyOfRange(fromIndex = 0, toIndex = headerLength)
        val isGif = startsWith(bytes = header, text = "GIF8", offset = 0)
        val isAnimatedWebp =
            header.size > WEBP_ANIMATION_FLAG_OFFSET &&
                startsWith(bytes = header, text = "VP8X", offset = 8) &&
                header[WEBP_ANIMATION_FLAG_OFFSET].toInt() and WEBP_ANIMATION_FLAG != 0

        return isGif || isAnimatedWebp
    }

    private fun startsWith(
        bytes: ByteArray,
        text: String,
        offset: Int,
    ): Boolean =
        bytes.size >= offset + text.length &&
            text.indices.all { index -> bytes[offset + index].toInt() == text[index].code }

    private companion object {
        const val JPEG_QUALITY = 100
        const val HEADER_BYTES = 64
        const val WEBP_ANIMATION_FLAG_OFFSET = 20
        const val WEBP_ANIMATION_FLAG = 0x02
        const val PART_HEIGHT_MULTIPLIER = 2
        const val DEFAULT_MAX_PART_HEIGHT = 2560

        fun defaultMaxPartHeight(): Int {
            val metrics = Resources.getSystem().displayMetrics
            val largestSide =
                if (metrics.heightPixels > metrics.widthPixels) metrics.heightPixels else metrics.widthPixels
            val minimum = DEFAULT_MAX_PART_HEIGHT / PART_HEIGHT_MULTIPLIER

            return (if (largestSide > minimum) largestSide else minimum) * PART_HEIGHT_MULTIPLIER
        }
    }
}
