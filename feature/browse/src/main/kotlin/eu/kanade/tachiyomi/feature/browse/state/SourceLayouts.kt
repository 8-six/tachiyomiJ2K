package eu.kanade.tachiyomi.feature.browse.state

private const val ENTRY_SEPARATOR = '\n'
private const val FIELD_SEPARATOR = '\t'

/** The layouts picked for a source alone, by its id, as `BrowsePreferences.sourceLayouts` keeps them. */
internal fun decodeSourceLayouts(stored: String): Map<Long, SourceLayout> =
    stored.split(ENTRY_SEPARATOR).mapNotNull(::decodeEntry).toMap()

// A broken line is skipped.
private fun decodeEntry(line: String): Pair<Long, SourceLayout>? {
    val parts = line.split(FIELD_SEPARATOR)
    val id = parts.first().toLongOrNull()
    val value = parts.getOrNull(1)?.toIntOrNull()

    return if (id == null || value == null) null else id to SourceLayout.fromStored(value)
}

internal fun encodeSourceLayouts(layouts: Map<Long, SourceLayout>): String =
    layouts.entries.joinToString(ENTRY_SEPARATOR.toString()) { (id, layout) ->
        "$id$FIELD_SEPARATOR${layout.storedValue}"
    }
