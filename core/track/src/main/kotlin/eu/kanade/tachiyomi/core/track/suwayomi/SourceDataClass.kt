package eu.kanade.tachiyomi.core.track.suwayomi

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** A source of the Suwayomi server, as J2K's `SourceDataClass`. */
@Serializable
internal data class SourceDataClass(
    val id: String,
    val name: String,
    val lang: String,
    val iconUrl: String,
    @SerialName("supportsLatest") val hasLatest: Boolean,
    /** Whether the source implements `ConfigurableSource`. */
    val isConfigurable: Boolean,
    /** Whether the source class has a `@Nsfw` annotation. */
    val isNsfw: Boolean,
    /** A nicer version of [name]. */
    val displayName: String,
)
