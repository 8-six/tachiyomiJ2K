package eu.kanade.tachiyomi.motion

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Shader
import java.io.ByteArrayOutputStream
import java.io.File
import kotlin.random.Random

/** Covers and pages drawn by the tests, so no recording downloads or stores a real one. */
internal object ExamplePictures {
    private const val COVER_WIDTH = 240
    private const val COVER_HEIGHT = 346
    private const val ICON_SIZE = 96
    private const val PAGE_WIDTH = 720
    private const val PAGE_HEIGHT = 1080
    private const val RIDGE_STEPS = 4

    /** Draws the cover of each work into [folder]. */
    fun writeCovers(folder: File) {
        folder.mkdirs()

        for (work in ExampleWorks.all) coverFile(folder = folder, number = work.number).writeBytes(cover(work.number))
    }

    fun coverFile(
        folder: File,
        number: Int,
    ): File = File(folder, "$number.png")

    private fun cover(number: Int): ByteArray =
        picture(width = COVER_WIDTH, height = COVER_HEIGHT) {
            landscape(seed = number, left = 0f, top = 0f, right = width.toFloat(), bottom = height.toFloat())
        }

    fun icon(name: String): ByteArray =
        picture(width = ICON_SIZE, height = ICON_SIZE) {
            val letter =
                Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.WHITE
                    textSize = ICON_SIZE * 0.55f
                    textAlign = Paint.Align.CENTER
                }

            drawColor(Color.HSVToColor(floatArrayOf(name.hashCode().mod(360).toFloat(), 0.6f, 0.55f)))
            drawText(name.take(1), ICON_SIZE / 2f, ICON_SIZE * 0.7f, letter)
        }

    /** A comic page of four panels, its number at the foot. */
    fun page(
        chapter: Int,
        page: Int,
    ): ByteArray =
        picture(width = PAGE_WIDTH, height = PAGE_HEIGHT) {
            val margin = 28f
            val middle = PAGE_HEIGHT * 0.42f
            val split = PAGE_WIDTH * if (page % 2 == 0) 0.6f else 0.4f
            val seed = chapter * 31 + page

            drawColor(Color.WHITE)
            landscape(
                seed = seed,
                left = margin,
                top = margin,
                right = PAGE_WIDTH - margin,
                bottom = middle,
            )
            landscape(
                seed = seed + 1,
                left = margin,
                top = middle + margin / 2,
                right = split,
                bottom = PAGE_HEIGHT - margin * 2,
            )
            landscape(
                seed = seed + 2,
                left = split + margin / 2,
                top = middle + margin / 2,
                right = PAGE_WIDTH - margin,
                bottom = PAGE_HEIGHT * 0.7f,
            )
            landscape(
                seed = seed + 3,
                left = split + margin / 2,
                top = PAGE_HEIGHT * 0.7f + margin / 2,
                right = PAGE_WIDTH - margin,
                bottom = PAGE_HEIGHT - margin * 2,
            )

            val ink =
                Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.BLACK
                    textSize = 26f
                    textAlign = Paint.Align.CENTER
                }

            drawText("$page", PAGE_WIDTH / 2f, PAGE_HEIGHT - margin / 2, ink)
        }

    private fun picture(
        width: Int,
        height: Int,
        draw: Canvas.() -> Unit,
    ): ByteArray {
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)

        Canvas(bitmap).draw()

        return ByteArrayOutputStream()
            .also { output -> bitmap.compress(Bitmap.CompressFormat.PNG, 100, output) }
            .toByteArray()
    }

    // A sky, a moon and a ridge, in colors that the seed picks.
    private fun Canvas.landscape(
        seed: Int,
        left: Float,
        top: Float,
        right: Float,
        bottom: Float,
    ) {
        val random = Random(seed)
        val hue = random.nextInt(360).toFloat()
        val width = right - left
        val height = bottom - top
        val sky = Color.HSVToColor(floatArrayOf(hue, 0.55f, 0.32f))
        val glow = Color.HSVToColor(floatArrayOf((hue + 40) % 360, 0.5f, 0.75f))
        val ground = Color.HSVToColor(floatArrayOf(hue, 0.65f, 0.16f))
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)

        paint.shader = LinearGradient(left, top, left, bottom, sky, glow, Shader.TileMode.CLAMP)
        drawRect(left, top, right, bottom, paint)
        paint.shader = null
        paint.color = glow
        drawCircle(left + width * (0.3f + random.nextFloat() * 0.4f), top + height * 0.3f, width * 0.17f, paint)
        paint.color = ground

        val ridge = Path()

        ridge.moveTo(left, bottom)

        for (step in 0..RIDGE_STEPS) {
            ridge.lineTo(left + width * step / RIDGE_STEPS, top + height * (0.52f + random.nextFloat() * 0.25f))
        }

        ridge.lineTo(right, bottom)
        ridge.close()
        drawPath(ridge, paint)
    }
}
