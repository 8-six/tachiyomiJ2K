package eu.kanade.tachiyomi.core.backup

sealed interface BackupPreferenceValue {
    @Suppress("BooleanPropertyNaming")
    data class BooleanValue(
        val value: Boolean,
    ) : BackupPreferenceValue

    data class IntValue(
        val value: Int,
    ) : BackupPreferenceValue

    data class LongValue(
        val value: Long,
    ) : BackupPreferenceValue

    data class FloatValue(
        val value: Float,
    ) : BackupPreferenceValue

    data class StringValue(
        val value: String,
    ) : BackupPreferenceValue

    data class StringSetValue(
        val value: Set<String>,
    ) : BackupPreferenceValue

    data object Unsupported : BackupPreferenceValue
}
