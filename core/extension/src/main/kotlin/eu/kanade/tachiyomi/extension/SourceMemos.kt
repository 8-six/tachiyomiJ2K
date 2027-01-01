package eu.kanade.tachiyomi.extension

import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject

/** A work's or a chapter's `memo` as the database stores it, or null when the extension left it empty. */
fun JsonObject.textOrNull(): String? = if (isEmpty()) null else toString()

/** The `memo` an extension gets back from its stored [text]; a missing or damaged one is empty, as in J2K. */
@Suppress("SwallowedException") // An extension reads an empty memo as one it never filled.
fun memoOf(text: String?): JsonObject =
    try {
        text?.let { stored -> Json.decodeFromString(JsonObject.serializer(), stored) }
    } catch (error: SerializationException) {
        null
    } ?: JsonObject(emptyMap())
