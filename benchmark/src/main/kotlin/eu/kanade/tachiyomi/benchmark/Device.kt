package eu.kanade.tachiyomi.benchmark

import androidx.benchmark.macro.MacrobenchmarkScope
import androidx.test.uiautomator.By
import androidx.test.uiautomator.BySelector
import androidx.test.uiautomator.Until
import java.util.regex.Pattern

internal const val APPEAR_MS = 30_000L
internal const val OPTIONAL_MS = 2_000L
private const val SHOWN_TEXTS = 40

internal fun text(label: String): BySelector = By.text(label)

internal fun matching(regex: String): BySelector = By.text(Pattern.compile(regex))

internal fun desc(label: String): BySelector = By.desc(label)

/** Taps what must be there: a journey that silently skips a step would ship a poorer profile. */
internal fun MacrobenchmarkScope.tap(selector: BySelector) {
    val target =
        device.wait(Until.findObject(selector), APPEAR_MS)
            ?: error("Nothing matches $selector; on screen: ${visibleTexts()}")

    target.click()
    device.waitForIdle()
}

/** Taps what may be there, such as a button that a previous iteration already used. */
internal fun MacrobenchmarkScope.tapIfShown(selector: BySelector): Boolean {
    val target = device.wait(Until.findObject(selector), OPTIONAL_MS) ?: return false

    target.click()
    device.waitForIdle()

    return true
}

internal fun MacrobenchmarkScope.appears(selector: BySelector): Boolean =
    device.wait(Until.hasObject(selector), OPTIONAL_MS) == true

internal fun MacrobenchmarkScope.visibleTexts(): String =
    device
        .findObjects(By.pkg(Pattern.compile(".+")))
        .mapNotNull { it.text ?: it.contentDescription }
        .joinToString(limit = SHOWN_TEXTS)

internal fun MacrobenchmarkScope.restart() {
    killProcess()
    startActivityAndWait()
    device.waitForIdle()
}

internal fun MacrobenchmarkScope.back() {
    device.pressBack()
    device.waitForIdle()
}
