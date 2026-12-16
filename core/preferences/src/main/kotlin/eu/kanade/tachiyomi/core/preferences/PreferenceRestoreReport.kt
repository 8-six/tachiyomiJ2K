package eu.kanade.tachiyomi.core.preferences

data class PreferenceRestoreReport(
    val restoredKeys: Set<String>,
    val ignored: List<IgnoredPreference>,
) {
    data class IgnoredPreference(
        val key: String,
        val value: PreferenceValue,
        val reason: Reason,
    )

    enum class Reason {
        PRIVATE_KEY,
        TYPE_MISMATCH,
    }
}
