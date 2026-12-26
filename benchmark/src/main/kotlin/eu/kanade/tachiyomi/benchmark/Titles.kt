package eu.kanade.tachiyomi.benchmark

import android.os.SystemClock
import androidx.benchmark.macro.MacrobenchmarkScope
import androidx.test.uiautomator.By
import androidx.test.uiautomator.UiObject2
import java.util.regex.Pattern

private const val POLL_MS = 500L

private fun MacrobenchmarkScope.findTitled(
    title: String,
    timeoutMs: Long,
): UiObject2? {
    // A cover in a grid or list has only a description, which may go on with its state after a comma.
    val label = Pattern.compile(Pattern.quote(title) + "(,.*)?", Pattern.DOTALL)
    val end = SystemClock.uptimeMillis() + timeoutMs

    do {
        val found = device.findObject(By.desc(label)) ?: device.findObject(By.text(label))

        if (found != null) return found
        SystemClock.sleep(POLL_MS)
    } while (SystemClock.uptimeMillis() < end)

    return null
}

internal fun MacrobenchmarkScope.tapTitle(title: String) {
    val target = findTitled(title, APPEAR_MS) ?: error("No work named $title; on screen: ${visibleTexts()}")

    target.click()
    device.waitForIdle()
}

internal fun MacrobenchmarkScope.showsTitle(title: String): Boolean = findTitled(title, OPTIONAL_MS) != null
