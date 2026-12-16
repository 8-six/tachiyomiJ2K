package eu.kanade.tachiyomi.locale

import eu.kanade.tachiyomi.core.preferences.AppLanguage
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class LanguageSyncTest {
    @Test
    fun `complete reconciliation table covers every preference platform and last synced input`() {
        assertEquals(48, RECONCILIATION_TABLE.size)
        assertEquals(
            48,
            RECONCILIATION_TABLE.map { case -> Triple(case.preference, case.platform, case.lastSynced) }.toSet().size,
        )

        RECONCILIATION_TABLE.forEach { case ->
            val actual =
                resolveLanguageSync(
                    preference = case.preference,
                    platform = case.platform,
                    lastSynced = case.lastSynced,
                )

            assertEquals(
                case.expected,
                actual,
                "preference=${case.preference} platform=${case.platform} last=${case.lastSynced ?: "NONE"}",
            )
        }
    }

    @Test
    fun `synchronize writes only changed fields and a second call writes nothing`() {
        val state = MutableLanguageState(preference = "pt-BR", lastSynced = null, platform = P_SYSTEM)

        val first = synchronize(state = state)

        assertEquals(true, first.isCompleted)
        assertEquals(listOf("platform", "lastSynced"), first.writes)
        assertEquals("pt-BR", state.preference)
        assertEquals("pt-BR", state.lastSynced)
        assertEquals(P_PORTUGUESE, state.platform)

        val second = synchronize(state = state)

        assertEquals(false, second.isCompleted)
        assertEquals(emptyList<String>(), second.writes)
    }

    @Test
    fun `writes converge to the same result when interrupted after every write point`() {
        CRASH_SCENARIOS.forEach { scenario ->
            val completedState = mutableState(scenario.initial)
            val completed = synchronize(state = completedState)

            assertEquals(scenario.writeOrder.isNotEmpty(), completed.isCompleted, scenario.name)
            assertEquals(scenario.writeOrder, completed.writes, scenario.name)
            assertEquals(scenario.expected, completedState.snapshot(), scenario.name)

            for (interruptAfter in 1..scenario.writeOrder.size) {
                val interruptedState = mutableState(scenario.initial)
                val interrupted = synchronize(state = interruptedState, interruptAfter = interruptAfter)

                assertNull(interrupted.isCompleted, scenario.name)
                assertEquals(interruptAfter, interrupted.writes.size, scenario.name)

                val retried = synchronize(state = interruptedState)

                assertNotNull(retried.isCompleted, scenario.name)
                assertEquals(scenario.expected, interruptedState.snapshot(), scenario.name)

                val settled = synchronize(state = interruptedState)

                assertEquals(false, settled.isCompleted, scenario.name)
                assertEquals(emptyList<String>(), settled.writes, scenario.name)
            }
        }
    }

    @Test
    fun `unsupported platform is ignored without writes or cycles`() {
        val state = MutableLanguageState(preference = "pt-BR", lastSynced = "pt-BR", platform = P_UNSUPPORTED)

        repeat(2) {
            val result = synchronize(state = state)

            assertEquals(false, result.isCompleted)
            assertEquals(emptyList<String>(), result.writes)
            assertEquals("pt-BR", state.preference)
            assertEquals("pt-BR", state.lastSynced)
            assertEquals(P_UNSUPPORTED, state.platform)
        }
    }

    @Test
    fun `invalid last synced value is treated as absent and normalized`() {
        val state = MutableLanguageState(preference = "pt-BR", lastSynced = "fr", platform = P_SYSTEM)

        val first = synchronize(state = state)

        assertEquals(true, first.isCompleted)
        assertEquals(listOf("platform", "lastSynced"), first.writes)
        assertEquals("pt-BR", state.preference)
        assertEquals("pt-BR", state.lastSynced)
        assertEquals(P_PORTUGUESE, state.platform)
        assertTrue(synchronize(state = state).writes.isEmpty())
    }

    private data class SyncCase(
        val preference: AppLanguage,
        val platform: PlatformLanguage,
        val lastSynced: AppLanguage?,
        val expected: LanguageSync,
    )

    private data class LanguageSnapshot(
        val preference: String,
        val lastSynced: String?,
        val platform: PlatformLanguage,
    )

    private class MutableLanguageState(
        var preference: String,
        var lastSynced: String?,
        var platform: PlatformLanguage,
    ) {
        fun snapshot(): LanguageSnapshot =
            LanguageSnapshot(preference = preference, lastSynced = lastSynced, platform = platform)
    }

    private data class SyncOutcome(
        val isCompleted: Boolean?,
        val writes: List<String>,
    )

    private data class CrashScenario(
        val name: String,
        val initial: LanguageSnapshot,
        val expected: LanguageSnapshot,
        val writeOrder: List<String>,
    )

    class SimulatedCrash : RuntimeException("simulated interruption")

    private fun mutableState(snapshot: LanguageSnapshot): MutableLanguageState =
        MutableLanguageState(
            preference = snapshot.preference,
            lastSynced = snapshot.lastSynced,
            platform = snapshot.platform,
        )

    private fun synchronize(
        state: MutableLanguageState,
        interruptAfter: Int? = null,
    ): SyncOutcome {
        val writes = mutableListOf<String>()

        fun record(name: String) {
            writes += name

            if (writes.size == interruptAfter) {
                throw SimulatedCrash()
            }
        }

        val isCompleted =
            try {
                synchronizeLanguageState(
                    storedPreference = state.preference,
                    storedLastSynced = state.lastSynced,
                    platform = state.platform,
                    writer =
                        object : LanguageWriteTarget {
                            override fun writePreference(value: String) {
                                state.preference = value
                                record(name = "preference")
                            }

                            override fun writePlatform(platform: PlatformLanguage) {
                                state.platform = platform
                                record(name = "platform")
                            }

                            override fun writeLastSynced(value: String) {
                                state.lastSynced = value
                                record(name = "lastSynced")
                            }
                        },
                )
            } catch (_: SimulatedCrash) {
                null
            }

        return SyncOutcome(isCompleted = isCompleted, writes = writes)
    }

    private companion object {
        val P_SYSTEM = PlatformLanguage.System

        val P_ENGLISH = PlatformLanguage.Supported(AppLanguage.ENGLISH)

        val P_PORTUGUESE = PlatformLanguage.Supported(AppLanguage.PORTUGUESE_BRAZIL)

        val P_UNSUPPORTED = PlatformLanguage.Unsupported

        // preference, platform, last synced -> expected preference, platform, last synced.
        // S = system, E = English, P = Portuguese (Brazil), U = unsupported, - = never synced.
        val RECONCILIATION_TABLE =
            listOf(
                "S S - S S S",
                "S E - E E E",
                "S P - P P P",
                "S U - S U S",
                "E S - E E E",
                "E E - E E E",
                "E P - P P P",
                "E U - E U E",
                "P S - P P P",
                "P E - E E E",
                "P P - P P P",
                "P U - P U P",
                "S S S S S S",
                "S E S E E E",
                "S P S P P P",
                "S U S S U S",
                "E S S E E E",
                "E E S E E E",
                "E P S E E E",
                "E U S E E E",
                "P S S P P P",
                "P E S P P P",
                "P P S P P P",
                "P U S P P P",
                "S S E S S S",
                "S E E S S S",
                "S P E S S S",
                "S U E S S S",
                "E S E S S S",
                "E E E E E E",
                "E P E P P P",
                "E U E E U E",
                "P S E P P P",
                "P E E P P P",
                "P P E P P P",
                "P U E P P P",
                "S S P S S S",
                "S E P S S S",
                "S P P S S S",
                "S U P S S S",
                "E S P E E E",
                "E E P E E E",
                "E P P E E E",
                "E U P E E E",
                "P S P S S S",
                "P E P E E E",
                "P P P P P P",
                "P U P P U P",
            ).map(::parseCase)

        val CRASH_SCENARIOS =
            listOf(
                CrashScenario(
                    name = "first sync platform wins",
                    initial = LanguageSnapshot(preference = "pt-BR", lastSynced = null, platform = P_ENGLISH),
                    expected = LanguageSnapshot(preference = "en", lastSynced = "en", platform = P_ENGLISH),
                    writeOrder = listOf("preference", "lastSynced"),
                ),
                CrashScenario(
                    name = "first sync empty platform uses preference",
                    initial = LanguageSnapshot(preference = "pt-BR", lastSynced = null, platform = P_SYSTEM),
                    expected = LanguageSnapshot(preference = "pt-BR", lastSynced = "pt-BR", platform = P_PORTUGUESE),
                    writeOrder = listOf("platform", "lastSynced"),
                ),
                CrashScenario(
                    name = "first sync unsupported platform keeps preference",
                    initial = LanguageSnapshot(preference = "pt-BR", lastSynced = null, platform = P_UNSUPPORTED),
                    expected = LanguageSnapshot(preference = "pt-BR", lastSynced = "pt-BR", platform = P_UNSUPPORTED),
                    writeOrder = listOf("lastSynced"),
                ),
                CrashScenario(
                    name = "app changed preference wins",
                    initial = LanguageSnapshot(preference = "en", lastSynced = "pt-BR", platform = P_PORTUGUESE),
                    expected = LanguageSnapshot(preference = "en", lastSynced = "en", platform = P_ENGLISH),
                    writeOrder = listOf("platform", "lastSynced"),
                ),
                CrashScenario(
                    name = "platform changed to explicit locale",
                    initial = LanguageSnapshot(preference = "pt-BR", lastSynced = "pt-BR", platform = P_ENGLISH),
                    expected = LanguageSnapshot(preference = "en", lastSynced = "en", platform = P_ENGLISH),
                    writeOrder = listOf("preference", "lastSynced"),
                ),
                CrashScenario(
                    name = "platform changed back to system",
                    initial = LanguageSnapshot(preference = "pt-BR", lastSynced = "pt-BR", platform = P_SYSTEM),
                    expected = LanguageSnapshot(preference = "", lastSynced = "", platform = P_SYSTEM),
                    writeOrder = listOf("preference", "lastSynced"),
                ),
                CrashScenario(
                    name = "app change while platform unsupported",
                    initial = LanguageSnapshot(preference = "en", lastSynced = "pt-BR", platform = P_UNSUPPORTED),
                    expected = LanguageSnapshot(preference = "en", lastSynced = "en", platform = P_ENGLISH),
                    writeOrder = listOf("platform", "lastSynced"),
                ),
                CrashScenario(
                    name = "already in sync",
                    initial = LanguageSnapshot(preference = "en", lastSynced = "en", platform = P_ENGLISH),
                    expected = LanguageSnapshot(preference = "en", lastSynced = "en", platform = P_ENGLISH),
                    writeOrder = emptyList(),
                ),
                CrashScenario(
                    name = "platform unsupported after baseline",
                    initial = LanguageSnapshot(preference = "pt-BR", lastSynced = "pt-BR", platform = P_UNSUPPORTED),
                    expected = LanguageSnapshot(preference = "pt-BR", lastSynced = "pt-BR", platform = P_UNSUPPORTED),
                    writeOrder = emptyList(),
                ),
                CrashScenario(
                    name = "invalid stored preference normalizes",
                    initial = LanguageSnapshot(preference = "fr", lastSynced = null, platform = P_ENGLISH),
                    expected = LanguageSnapshot(preference = "en", lastSynced = "en", platform = P_ENGLISH),
                    writeOrder = listOf("preference", "lastSynced"),
                ),
                CrashScenario(
                    name = "invalid stored last synced normalizes",
                    initial = LanguageSnapshot(preference = "pt-BR", lastSynced = "fr", platform = P_SYSTEM),
                    expected = LanguageSnapshot(preference = "pt-BR", lastSynced = "pt-BR", platform = P_PORTUGUESE),
                    writeOrder = listOf("platform", "lastSynced"),
                ),
                CrashScenario(
                    name = "invalid stored preference writes all three fields in order",
                    initial = LanguageSnapshot(preference = "fr", lastSynced = "en", platform = P_ENGLISH),
                    expected = LanguageSnapshot(preference = "", lastSynced = "", platform = P_SYSTEM),
                    writeOrder = listOf("preference", "platform", "lastSynced"),
                ),
            )

        private fun parseCase(row: String): SyncCase {
            val parts = row.split(" ")

            check(parts.size == 6) { "Expected six fields: $row" }

            return SyncCase(
                preference = parseLanguage(parts[0]),
                platform = parsePlatform(parts[1]),
                lastSynced = if (parts[2] == "-") null else parseLanguage(parts[2]),
                expected =
                    LanguageSync(
                        preference = parseLanguage(parts[3]),
                        platform = parsePlatform(parts[4]),
                        lastSynced = parseLanguage(parts[5]),
                    ),
            )
        }

        private fun parseLanguage(token: String): AppLanguage =
            when (token) {
                "S" -> {
                    AppLanguage.SYSTEM
                }

                "E" -> {
                    AppLanguage.ENGLISH
                }

                "P" -> {
                    AppLanguage.PORTUGUESE_BRAZIL
                }

                else -> {
                    error("Unknown language token: $token")
                }
            }

        private fun parsePlatform(token: String): PlatformLanguage =
            when (token) {
                "S" -> {
                    PlatformLanguage.System
                }

                "U" -> {
                    PlatformLanguage.Unsupported
                }

                "E" -> {
                    PlatformLanguage.Supported(AppLanguage.ENGLISH)
                }

                "P" -> {
                    PlatformLanguage.Supported(AppLanguage.PORTUGUESE_BRAZIL)
                }

                else -> {
                    error("Unknown platform token: $token")
                }
            }
    }
}
