package eu.kanade.tachiyomi.novel.plugins

import kotlinx.serialization.json.Json

/** Plugins return loosely typed JSON (numbers as strings, extra fields): read it leniently. */
internal val novelJson =
    Json {
        ignoreUnknownKeys = true
        isLenient = true
        coerceInputValues = true
        explicitNulls = false
    }
