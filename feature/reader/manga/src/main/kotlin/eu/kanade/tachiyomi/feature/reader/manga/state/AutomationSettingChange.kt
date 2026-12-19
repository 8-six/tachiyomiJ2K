package eu.kanade.tachiyomi.feature.reader.manga.state

import eu.kanade.tachiyomi.core.preferences.FlashColor
import eu.kanade.tachiyomi.core.preferences.Preferences

/** One setting of J2K's automation dialog or page change flash, saved to its J2K preference. */
sealed interface AutomationSettingChange {
    data class ScrollSpeed(
        val value: Int,
    ) : AutomationSettingChange

    /** Seconds between page turns. */
    data class FlipInterval(
        val value: Int,
    ) : AutomationSettingChange

    /** Minutes before automation stops by itself, 0 for no limit. */
    data class Duration(
        val value: Int,
    ) : AutomationSettingChange

    data class FlashEnabled(
        val isEnabled: Boolean,
    ) : AutomationSettingChange

    data class FlashDuration(
        val millis: Int,
    ) : AutomationSettingChange

    /** Flashes on every [pages]th page change. */
    data class FlashInterval(
        val pages: Int,
    ) : AutomationSettingChange

    data class Flash(
        val color: FlashColor,
    ) : AutomationSettingChange
}

/** J2K's automation dialog ranges. */
val AUTO_SCROLL_SPEED_RANGE = 1..20
val AUTO_FLIP_INTERVAL_RANGE = 1..30
val AUTOMATION_DURATION_RANGE = 0..120

/** J2K's flash sliders: 100 to 1500 ms, and every page to every tenth. */
val FLASH_DURATION_RANGE = 100..1500
val FLASH_INTERVAL_RANGE = 1..10

fun MangaReaderSettings.with(change: AutomationSettingChange): MangaReaderSettings =
    when (change) {
        is AutomationSettingChange.ScrollSpeed -> {
            copy(autoScrollSpeed = change.value.coerceIn(AUTO_SCROLL_SPEED_RANGE))
        }

        is AutomationSettingChange.FlipInterval -> {
            copy(
                autoFlipInterval = change.value.coerceIn(AUTO_FLIP_INTERVAL_RANGE),
            )
        }

        is AutomationSettingChange.Duration -> {
            copy(
                automationDuration = change.value.coerceIn(AUTOMATION_DURATION_RANGE),
            )
        }

        is AutomationSettingChange.FlashEnabled -> {
            copy(isFlashOnPageChange = change.isEnabled)
        }

        is AutomationSettingChange.FlashDuration -> {
            copy(
                flashDurationMillis = change.millis.coerceIn(FLASH_DURATION_RANGE),
            )
        }

        is AutomationSettingChange.FlashInterval -> {
            copy(
                flashPageInterval = change.pages.coerceIn(FLASH_INTERVAL_RANGE),
            )
        }

        is AutomationSettingChange.Flash -> {
            copy(flashColor = change.color)
        }
    }

/** Writes SharedPreferences, so call it off the main thread. */
fun Preferences.save(change: AutomationSettingChange) {
    when (change) {
        is AutomationSettingChange.ScrollSpeed -> {
            autoScrollSpeed().set(change.value.coerceIn(AUTO_SCROLL_SPEED_RANGE))
        }

        is AutomationSettingChange.FlipInterval -> {
            autoFlipInterval()
                .set(change.value.coerceIn(AUTO_FLIP_INTERVAL_RANGE))
        }

        is AutomationSettingChange.Duration -> {
            automationDuration()
                .set(change.value.coerceIn(AUTOMATION_DURATION_RANGE))
        }

        is AutomationSettingChange.FlashEnabled -> {
            flashOnPageChange().set(change.isEnabled)
        }

        is AutomationSettingChange.FlashDuration -> {
            flashDurationMillis()
                .set(change.millis.coerceIn(FLASH_DURATION_RANGE))
        }

        is AutomationSettingChange.FlashInterval -> {
            flashPageInterval().set(change.pages.coerceIn(FLASH_INTERVAL_RANGE))
        }

        is AutomationSettingChange.Flash -> {
            flashColor().set(change.color)
        }
    }
}
