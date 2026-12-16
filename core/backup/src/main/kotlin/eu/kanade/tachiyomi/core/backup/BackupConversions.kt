package eu.kanade.tachiyomi.core.backup

import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject

internal object BackupConversions {
    private const val SCANLATOR_SEPARATOR = " & "

    fun normalizeMemo(value: String?): String {
        if (value.isNullOrEmpty()) return "{}"

        return try {
            val element = Json.parseToJsonElement(value)

            if (element is JsonObject) element.toString() else "{}"
        } catch (_: SerializationException) {
            "{}"
        } catch (_: IllegalArgumentException) {
            "{}"
        }
    }

    fun scanlators(value: String?): List<String> =
        if (value.isNullOrBlank()) emptyList() else value.split(SCANLATOR_SEPARATOR).distinct()

    fun scanlatorString(values: Collection<String>): String = values.toSet().sorted().joinToString(SCANLATOR_SEPARATOR)

    fun decodeFilteredScanlators(incoming: List<String>): String? {
        if (incoming.isEmpty()) return null

        val values = incoming.flatMap(::scanlators).distinct()

        return scanlatorString(values)
    }

    fun decodeScanlatorPriority(incoming: List<String>): String? {
        if (incoming.isEmpty()) return null

        return incoming.distinct().joinToString(SCANLATOR_SEPARATOR).ifEmpty { null }
    }

    fun mergeFilteredScanlators(
        local: String?,
        incoming: List<String>,
    ): String? {
        if (incoming.isEmpty()) return local

        val merged = scanlators(local) + incoming.flatMap(::scanlators)

        return scanlatorString(merged)
    }

    fun isPrivatePreferenceKey(key: String): Boolean = key.startsWith(BackupConst.PRIVATE_PREFERENCE_PREFIX)
}
