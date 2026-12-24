package eu.kanade.tachiyomi.data.library.update

import androidx.work.Data
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.domain.library.update.LibraryUpdateRequest
import eu.kanade.tachiyomi.domain.library.update.LibraryUpdateTarget

private const val KEY_TARGET = "target"
private const val KEY_CATEGORY = "category"
private const val KEY_AUTOMATIC = "automatic"
private const val KEY_SOURCES = "sources"
private const val KEY_PATHS = "paths"
private const val KEY_TICKET = "keys_ticket"
private const val NO_CATEGORY = -1L

// WorkManager refuses input over 10 KB. Counting 3 bytes a character bounds the UTF-8 size of any path.
private const val INLINE_KEYS_MAX_BYTES = 8_000
private const val BYTES_PER_SOURCE_ID = 8
private const val MAX_UTF8_BYTES_PER_CHAR = 3

internal val LibraryUpdateRequest.isKeysInline: Boolean
    get() {
        val bytes = keys.sumOf { key -> BYTES_PER_SOURCE_ID + key.path.length * MAX_UTF8_BYTES_PER_CHAR }

        return bytes <= INLINE_KEYS_MAX_BYTES
    }

/**
 * [keysTicket] names keys held in memory because they do not fit in the input; null keeps them in the input.
 * Unnamed arguments: `Data.Builder` may be Java, where Kotlin cannot name them.
 */
@Suppress("UnnamedParameterUse")
internal fun LibraryUpdateRequest.toInputData(keysTicket: String? = null): Data {
    val builder =
        Data
            .Builder()
            .putString(KEY_TARGET, target.name)
            .putLong(KEY_CATEGORY, categoryId ?: NO_CATEGORY)
            .putBoolean(KEY_AUTOMATIC, isAutomatic)

    if (keysTicket != null) {
        builder.putString(KEY_TICKET, keysTicket)
    } else if (keys.isNotEmpty()) {
        val ordered = keys.toList()

        builder.putLongArray(KEY_SOURCES, ordered.map { key -> key.sourceId }.toLongArray())
        builder.putStringArray(KEY_PATHS, ordered.map { key -> key.path }.toTypedArray())
    }

    return builder.build()
}

/**
 * Null when the keys were held in memory by a process that has since died: the pick is lost, rather than widened to
 * the whole library.
 */
internal fun Data.keysTicket(): String? = getString(KEY_TICKET)

internal fun Data.toLibraryUpdateRequest(heldKeys: (String) -> Set<WorkKey>?): LibraryUpdateRequest? {
    val ticket = keysTicket()
    val keys = (if (ticket != null) heldKeys(ticket) else inlineKeys()) ?: return null

    return LibraryUpdateRequest(
        target =
            LibraryUpdateTarget.entries.firstOrNull { target -> target.name == getString(KEY_TARGET) }
                ?: LibraryUpdateTarget.CHAPTERS,
        categoryId = getLong(KEY_CATEGORY, NO_CATEGORY).takeIf { id -> id != NO_CATEGORY },
        keys = keys,
        isAutomatic = getBoolean(KEY_AUTOMATIC, false),
    )
}

private fun Data.inlineKeys(): Set<WorkKey> {
    val sources = getLongArray(KEY_SOURCES) ?: LongArray(0)
    val paths = getStringArray(KEY_PATHS).orEmpty()

    return sources.zip(paths).mapTo(linkedSetOf()) { (sourceId, path) -> WorkKey(sourceId = sourceId, path = path) }
}
