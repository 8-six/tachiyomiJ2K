package eu.kanade.tachiyomi.benchmark

import androidx.benchmark.macro.MacrobenchmarkScope

private const val SWIPE_STEPS = 12

/** Scrolls down the middle of the screen and back up. */
internal fun MacrobenchmarkScope.scrollDownAndUp(
    times: Int = 2,
    andBack: Boolean = true,
) {
    val x = device.displayWidth / 2
    val low = device.displayHeight * 3 / 4
    val high = device.displayHeight / 3

    repeat(times) {
        device.swipe(x, low, x, high, SWIPE_STEPS)
        device.waitForIdle()
    }

    repeat(if (andBack) times else 0) {
        device.swipe(x, high, x, low, SWIPE_STEPS)
        device.waitForIdle()
    }
}

/** Turns pages both ways, then opens the reader's menu. */
internal fun MacrobenchmarkScope.turnPages(times: Int = 3) {
    val y = device.displayHeight / 2
    val left = device.displayWidth / 5
    val right = device.displayWidth * 4 / 5

    repeat(times) {
        device.swipe(left, y, right, y, SWIPE_STEPS)
        device.waitForIdle()
    }

    repeat(times) {
        device.swipe(right, y, left, y, SWIPE_STEPS)
        device.waitForIdle()
    }

    device.click(device.displayWidth / 2, y)
    device.waitForIdle()
}
