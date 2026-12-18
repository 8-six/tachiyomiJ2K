package eu.kanade.tachiyomi.feature.reader.manga.state

data class AutomationTick(
    val clock: AutomationClock,
    val step: AutomationStep,
)
