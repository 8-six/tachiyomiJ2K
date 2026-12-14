package eu.kanade.tachiyomi.extension

import eu.kanade.tachiyomi.extension.ExtensionIndexDto.LegacyExtension
import eu.kanade.tachiyomi.extension.ExtensionIndexDto.RepoJson
import eu.kanade.tachiyomi.extension.ExtensionIndexDto.Store
import eu.kanade.tachiyomi.extension.ExtensionIndexDto.StoreExtension
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.decodeFromByteArray
import kotlinx.serialization.json.Json
import kotlinx.serialization.protobuf.ProtoBuf
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.InputStream
import java.util.zip.GZIPInputStream

/**
 * Reads the three index formats that repositories publish: the legacy JSON array, a `repo.json` pointer and the
 * protobuf store. The format is detected from the first byte, never from the file name. The input may be gzip
 * compressed at file level.
 */
@OptIn(ExperimentalSerializationApi::class)
class ExtensionIndexParser {
    /** [indexUrl] is where [bytes] came from. [fallbackMetadata] fills name and website that a store leaves blank. */
    fun parse(
        bytes: ByteArray,
        indexUrl: String,
        fallbackMetadata: RepoMetadata? = null,
    ): ExtensionIndex {
        val content = gunzipIfNeeded(bytes)

        requireContent(content, indexUrl)

        // SerializationException extends IllegalArgumentException.
        return try {
            when (content.first().toInt()) {
                '['.code -> parseLegacy(content, indexUrl)
                '{'.code -> parsePointer(content, indexUrl)
                else -> parseProtobuf(content, indexUrl, fallbackMetadata)
            }
        } catch (e: IllegalArgumentException) {
            throw ExtensionIndexException("$indexUrl is not a recognized extension index", e)
        }
    }

    /** Reads a `repo.json`, which may carry metadata only. */
    fun parseRepoJson(
        bytes: ByteArray,
        sourceUrl: String,
    ): RepoJsonContent {
        requireContent(bytes, sourceUrl)

        return try {
            val repoJson = LENIENT_JSON.decodeFromString<RepoJson>(bytes.decodeToString())
            val metadata = metadataOf(name = repoJson.meta?.name, website = repoJson.meta?.website, discordUrl = null)

            RepoJsonContent(repoJson.indexV2, metadata)
        } catch (e: IllegalArgumentException) {
            throw ExtensionIndexException("$sourceUrl is not a recognized repo.json", e)
        }
    }

    private fun requireContent(
        content: ByteArray,
        indexUrl: String,
    ) {
        if (content.isEmpty()) {
            throw ExtensionIndexException("$indexUrl returned an empty body")
        }
    }

    private fun parseLegacy(
        content: ByteArray,
        indexUrl: String,
    ): ExtensionIndex.Entries {
        require(indexUrl.endsWith(LEGACY_INDEX_FILENAME)) {
            "A legacy extension index must be served at a path ending in $LEGACY_INDEX_FILENAME"
        }

        val repoBaseUrl = indexUrl.removeSuffix(LEGACY_INDEX_FILENAME)
        val entries = LENIENT_JSON.decodeFromString<List<LegacyExtension>>(content.decodeToString())

        return ExtensionIndex
            .Entries(entries.mapNotNull { it.toAvailable(repoBaseUrl) }, metadata = null, isLegacy = true)
    }

    private fun parsePointer(
        content: ByteArray,
        indexUrl: String,
    ): ExtensionIndex.Pointer {
        val repoJson = LENIENT_JSON.decodeFromString<RepoJson>(content.decodeToString())
        val target = requireNotNull(repoJson.indexV2) { "$indexUrl has no index_v2 pointer" }
        val metadata = metadataOf(name = repoJson.meta?.name, website = repoJson.meta?.website, discordUrl = null)

        return ExtensionIndex.Pointer(indexUrl = target, metadata = metadata)
    }

    private fun parseProtobuf(
        content: ByteArray,
        indexUrl: String,
        fallbackMetadata: RepoMetadata?,
    ): ExtensionIndex.Entries {
        val store = ProtoBuf.decodeFromByteArray<Store>(content)
        val website =
            store.contact
                ?.website
                .orEmpty()
                .ifBlank { fallbackMetadata?.website }

        val metadata =
            metadataOf(
                name = store.name.ifBlank { fallbackMetadata?.name },
                website = website,
                discordUrl = store.contact?.discord,
            )
        val extensions =
            store.extensionList
                ?.extensions
                .orEmpty()
                .mapNotNull { it.toAvailable(indexUrl) }

        return ExtensionIndex.Entries(extensions, metadata)
    }

    private fun gunzipIfNeeded(bytes: ByteArray): ByteArray {
        val isGzip = bytes.size >= GZIP_MAGIC.size && bytes.take(GZIP_MAGIC.size) == GZIP_MAGIC

        if (!isGzip) {
            return bytes
        }

        return try {
            GZIPInputStream(ByteArrayInputStream(bytes)).use { readLimited(it) }
        } catch (e: IOException) {
            throw ExtensionIndexException("The extension index is not valid gzip data", e)
        }
    }

    // InputStream.readNBytes needs API 33.
    private fun readLimited(stream: InputStream): ByteArray {
        val out = ByteArrayOutputStream()
        val buffer = ByteArray(BUFFER_BYTES)

        while (true) {
            val read = stream.read(buffer)

            if (read < 0) {
                return out.toByteArray()
            }

            out.write(buffer, 0, read)

            if (out.size() > MAX_INDEX_BYTES) {
                throw ExtensionIndexException(
                    "The extension index is larger than $MAX_INDEX_BYTES bytes once decompressed",
                )
            }
        }
    }

    private fun metadataOf(
        name: String?,
        website: String?,
        discordUrl: String?,
    ): RepoMetadata? {
        if (name.isNullOrBlank() || website.isNullOrBlank()) {
            return null
        }

        return RepoMetadata(name = name, website = website, discordUrl = discordUrl?.takeIf { it.isNotBlank() })
    }

    private fun LegacyExtension.toAvailable(repoBaseUrl: String): AvailableExtension? {
        val lib = version.substringBeforeLast('.').toDoubleOrNull()

        if (lib == null || lib !in ExtensionLoader.LIB_VERSION_MIN..ExtensionLoader.LIB_VERSION_MAX) {
            return null
        }

        return AvailableExtension(
            name = name.substringAfter(NAME_PREFIX),
            pkgName = pkg,
            versionName = version,
            versionCode = code,
            libVersion = lib,
            lang = lang,
            isNsfw = nsfw == 1,
            apkName = apk,
            iconUrl = "$repoBaseUrl/icon/$pkg.png",
            sources =
                sources.orEmpty().map {
                    AvailableSource(name = it.name, id = it.id, lang = it.lang, baseUrl = it.baseUrl)
                },
            repoUrl = repoBaseUrl,
        )
    }

    private fun StoreExtension.toAvailable(indexUrl: String): AvailableExtension? {
        val lib = extensionLib.toDoubleOrNull()

        if (lib == null || lib !in ExtensionLoader.LIB_VERSION_MIN..ExtensionLoader.LIB_VERSION_MAX) {
            return null
        }

        val languages = sources.map { it.language }.toSet()

        return AvailableExtension(
            name = name.substringAfter(NAME_PREFIX),
            pkgName = packageName,
            versionName = versionName,
            versionCode = versionCode,
            libVersion = lib,
            lang = languages.singleOrNull() ?: "all",
            isNsfw = contentWarning >= StoreExtension.ContentWarning.MIXED,
            apkName = resources.apkUrl,
            iconUrl = resources.iconUrl,
            sources =
                sources.map {
                    AvailableSource(name = it.name, id = it.id, lang = it.language, baseUrl = it.homeUrl)
                },
            repoUrl = indexUrl,
        )
    }

    companion object {
        // Lenient because the legacy index writes source ids as strings.
        val LENIENT_JSON =
            Json {
                ignoreUnknownKeys = true
                isLenient = true
            }

        internal const val LEGACY_INDEX_FILENAME = "/index.min.json"

        // Real indexes are about 130 KiB. The limit stops a decompression bomb.
        const val MAX_INDEX_BYTES = 32 * 1024 * 1024

        const val BUFFER_BYTES = 8 * 1024

        const val NAME_PREFIX = "Tachiyomi: "

        val GZIP_MAGIC = listOf(0x1F.toByte(), 0x8B.toByte())
    }
}
