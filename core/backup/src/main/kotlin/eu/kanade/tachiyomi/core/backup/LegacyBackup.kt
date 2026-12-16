@file:OptIn(ExperimentalSerializationApi::class)

// J2K wire field numbers are fixed by the backup format.
@file:Suppress("MagicNumber")

package eu.kanade.tachiyomi.core.backup

import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.Serializable
import kotlinx.serialization.protobuf.ProtoNumber

@Serializable
internal data class LegacyBackup(
    @ProtoNumber(1) val entries: List<LegacyWork> = emptyList(),
    @ProtoNumber(2) val categories: List<LegacyCategory> = emptyList(),
    @ProtoNumber(100) val brokenSources: List<LegacyBrokenSource> = emptyList(),
    @ProtoNumber(101) val sources: List<LegacySource> = emptyList(),
    @ProtoNumber(104) val preferences: List<LegacyPreference> = emptyList(),
    @ProtoNumber(105) val sourcePreferences: List<LegacySourcePreferences> = emptyList(),
)
