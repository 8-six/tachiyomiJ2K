@file:OptIn(ExperimentalSerializationApi::class)
// The proto field numbers are fixed by the repository store format.
@file:Suppress("MagicNumber")

package eu.kanade.tachiyomi.extension

import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.protobuf.ProtoNumber

/** The wire shapes of the three index formats. Only [ExtensionIndexParser] reads them. */
internal object ExtensionIndexDto {
    @Serializable
    data class RepoJson(
        @SerialName("index_v2") val indexV2: String? = null,
        val meta: RepoJsonMeta? = null,
    )

    @Serializable
    data class RepoJsonMeta(
        val name: String,
        val website: String,
    )

    @Serializable
    data class LegacyExtension(
        val name: String,
        val pkg: String,
        val apk: String,
        val lang: String,
        val code: Long,
        val version: String,
        val nsfw: Int = 0,
        val sources: List<LegacySource>? = null,
    )

    @Serializable
    data class LegacySource(
        val name: String,
        val id: Long,
        val lang: String,
        val baseUrl: String = "",
    )

    @Serializable
    data class Store(
        @ProtoNumber(1) val name: String = "",
        @ProtoNumber(4) val contact: StoreContact? = null,
        @ProtoNumber(101) val extensionList: StoreExtensionList? = null,
    )

    @Serializable
    data class StoreContact(
        @ProtoNumber(1) val website: String = "",
        @ProtoNumber(2) val discord: String? = null,
    )

    @Serializable
    data class StoreExtensionList(
        @ProtoNumber(1) val extensions: List<StoreExtension> = emptyList(),
    )

    @Serializable
    data class StoreExtension(
        @ProtoNumber(1) val name: String,
        @ProtoNumber(2) val packageName: String,
        @ProtoNumber(3) val resources: StoreResources,
        @ProtoNumber(4) val extensionLib: String,
        @ProtoNumber(5) val versionCode: Long,
        @ProtoNumber(6) val versionName: String,
        @ProtoNumber(7) val contentWarning: ContentWarning = ContentWarning.UNSPECIFIED,
        @ProtoNumber(8) val sources: List<StoreSource> = emptyList(),
    ) {
        @Serializable
        enum class ContentWarning {
            @ProtoNumber(0)
            UNSPECIFIED,

            @ProtoNumber(1)
            SAFE,

            @ProtoNumber(2)
            MIXED,

            @ProtoNumber(3)
            NSFW,
        }
    }

    @Serializable
    data class StoreResources(
        @ProtoNumber(1) val apkUrl: String,
        @ProtoNumber(2) val iconUrl: String,
    )

    @Serializable
    data class StoreSource(
        @ProtoNumber(1) val id: Long,
        @ProtoNumber(2) val name: String,
        @ProtoNumber(3) val language: String,
        @ProtoNumber(4) val homeUrl: String = "",
    )
}
