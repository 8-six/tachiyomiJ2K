package eu.kanade.tachiyomi.core.preferences

data class ParityEntry(
    val key: String,
    val type: ParityType,
    val defaultValue: Any,
    val getter: (Preferences) -> Preference<*>,
)
