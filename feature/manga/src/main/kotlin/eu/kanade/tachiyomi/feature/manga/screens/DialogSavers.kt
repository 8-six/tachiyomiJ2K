package eu.kanade.tachiyomi.feature.manga.screens

import androidx.compose.runtime.saveable.listSaver

// A saver that writes an empty list saves nothing, which would bring back the starting value: every list is marked.
private const val SAVED = "saved"

internal val NameSetSaver =
    listSaver<Set<String>, String>(
        save = { names -> listOf(SAVED) + names },
        restore = { saved -> saved.drop(1).toSet() },
    )

/** A list the user may not have touched yet: null saves nothing, so it stays null. */
internal val NameOrderSaver =
    listSaver<List<String>?, String>(
        save = { names -> if (names == null) emptyList() else listOf(SAVED) + names },
        restore = { saved -> saved.drop(1) },
    )
