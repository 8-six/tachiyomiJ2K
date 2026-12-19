package eu.kanade.tachiyomi.feature.library.state

/** Titles in the order the library shows them, each entry once even when it sits in two sections. */
internal fun LibraryUiState.titles(): List<String> =
    sections
        .asSequence()
        .flatMap { section -> section.entries }
        .distinctBy { entry -> entry.key }
        .map { entry -> entry.title }
        .toList()
