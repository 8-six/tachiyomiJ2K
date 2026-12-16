@file:OptIn(ExperimentalSerializationApi::class)

// Polymorphic values are encoded as field 1 (J2K class name) and field 2 (nested value message), exactly as
// kotlinx.serialization protobuf writes J2K's sealed PreferenceValue. Property names mirror that wire model.
@file:Suppress("MagicNumber", "BooleanPropertyNaming")

package eu.kanade.tachiyomi.core.backup

import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.protobuf.ProtoNumber

private const val J2K_MODELS = "eu.kanade.tachiyomi.data.backup.models"

@Serializable
internal sealed interface LegacyPreferenceValue {
    @Serializable
    @SerialName("$J2K_MODELS.IntPreferenceValue")
    data class IntValue(
        @ProtoNumber(1) val value: Int,
    ) : LegacyPreferenceValue

    @Serializable
    @SerialName("$J2K_MODELS.LongPreferenceValue")
    data class LongValue(
        @ProtoNumber(1) val value: Long,
    ) : LegacyPreferenceValue

    @Serializable
    @SerialName("$J2K_MODELS.FloatPreferenceValue")
    data class FloatValue(
        @ProtoNumber(1) val value: Float,
    ) : LegacyPreferenceValue

    @Serializable
    @SerialName("$J2K_MODELS.StringPreferenceValue")
    data class StringValue(
        @ProtoNumber(1) val value: String,
    ) : LegacyPreferenceValue

    @Serializable
    @SerialName("$J2K_MODELS.BooleanPreferenceValue")
    data class BooleanValue(
        @ProtoNumber(1) val value: Boolean,
    ) : LegacyPreferenceValue

    @Serializable
    @SerialName("$J2K_MODELS.StringSetPreferenceValue")
    data class StringSetValue(
        @ProtoNumber(1) val value: List<String> = emptyList(),
    ) : LegacyPreferenceValue
}
