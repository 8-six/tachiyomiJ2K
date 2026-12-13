package eu.kanade.tachiyomi.benchmark

import androidx.benchmark.macro.MacrobenchmarkScope
import androidx.test.uiautomator.By
import androidx.test.uiautomator.Direction
import androidx.test.uiautomator.Until

/** The benchmarked app: the `benchmarkRelease` and `nonMinifiedRelease` variants use the release id. */
internal const val TARGET_PACKAGE = "eu.kanade.tachiyomi"

private const val START_LIST = "start_list"
private const val WAIT_MS = 5_000L

/** Flings the start list down and up. Shared by the frame benchmark and the profile generator. */
internal fun MacrobenchmarkScope.scrollStartList() {
    device.wait(Until.hasObject(By.res(START_LIST)), WAIT_MS)

    val list = device.findObject(By.res(START_LIST)) ?: error("No view with resource id $START_LIST")
    list.setGestureMargin(device.displayWidth / GESTURE_MARGIN_DIVISOR)
    list.fling(Direction.DOWN)
    device.waitForIdle()
    list.fling(Direction.UP)
    device.waitForIdle()
}

private const val GESTURE_MARGIN_DIVISOR = 5
