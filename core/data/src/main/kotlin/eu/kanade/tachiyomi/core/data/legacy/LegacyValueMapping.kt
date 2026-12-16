package eu.kanade.tachiyomi.core.data.legacy

import eu.kanade.tachiyomi.core.domain.MediaKind
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject

internal fun mediaKindFor(ordinal: Int): MediaKind? =
    when (ordinal) {
        0 -> MediaKind.MANGA
        1 -> MediaKind.NOVEL
        else -> null
    }

internal fun parseLegacyGenres(raw: String?): List<String> =
    if (raw == null) {
        emptyList()
    } else {
        raw
            .splitToSequence(",")
            .map { genre -> genre.trim() }
            .filter { genre -> genre.isNotEmpty() }
            .toList()
    }

internal fun normalizeLegacyMemo(raw: String?): String {
    if (raw.isNullOrBlank()) return DEFAULT_MEMO

    return try {
        if (Json.parseToJsonElement(raw) is JsonObject) raw else DEFAULT_MEMO
    } catch (_: SerializationException) {
        DEFAULT_MEMO
    } catch (_: IllegalArgumentException) {
        DEFAULT_MEMO
    }
}

private const val DEFAULT_MEMO = "{}"
