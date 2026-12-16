package eu.kanade.tachiyomi.core.data.legacy

sealed interface LegacyValue {
    data object Null : LegacyValue

    data class IntegerValue(
        val value: Long,
    ) : LegacyValue

    data class RealValue(
        val value: Double,
    ) : LegacyValue

    data class TextValue(
        val value: String,
    ) : LegacyValue

    data object Blob : LegacyValue
}
