package eu.kanade.tachiyomi.feature.extensions.state

@Suppress("LongParameterList") // One default per field, so each test sets only what it checks.
internal fun extension(
    name: String,
    state: ExtensionState = ExtensionState.AVAILABLE,
    lang: String = "en",
    kind: ExtensionKind = ExtensionKind.MANGA,
    isNsfw: Boolean = false,
    installedAt: Long = 0L,
    updatedAt: Long = 0L,
): ExtensionInfo =
    ExtensionInfo(
        id = "eu.kanade.tachiyomi.extension.$lang.${name.lowercase().filter(Char::isLetterOrDigit)}",
        name = name,
        lang = lang,
        versionName = "1.4.12",
        state = state,
        kind = kind,
        isNsfw = isNsfw,
        installedAt = installedAt,
        updatedAt = updatedAt,
    )
