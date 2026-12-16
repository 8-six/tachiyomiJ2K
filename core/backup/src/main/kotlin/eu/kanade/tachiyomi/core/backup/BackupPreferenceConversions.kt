package eu.kanade.tachiyomi.core.backup

internal object BackupPreferenceConversions {
    private const val SORT_ALPHABETICAL = 0
    private const val SORT_LAST_READ = 1
    private const val SORT_LATEST_CHAPTER = 2
    private const val SORT_UNREAD_COUNT = 3
    private const val SORT_TOTAL_CHAPTERS = 4
    private const val SORT_DATE_ADDED = 5
    private const val SORT_CHAPTER_FETCH_DATE = 6
    private const val INSTALLER_SHIZUKU = 1
    private const val INSTALLER_PRIVATE = 2

    private val MIHON_LONG_TO_J2K_INT_KEYS =
        setOf(
            "default_chapter_filter_by_read",
            "default_chapter_filter_by_downloaded",
            "default_chapter_filter_by_bookmarked",
            "default_chapter_sort_by_source_or_number",
            "default_chapter_sort_by_ascending_or_descending",
        )

    fun serializeLibrarySort(value: Int): String {
        val type =
            when (value) {
                SORT_LAST_READ -> "LAST_READ"
                SORT_LATEST_CHAPTER -> "LATEST_CHAPTER"
                SORT_UNREAD_COUNT -> "UNREAD_COUNT"
                SORT_TOTAL_CHAPTERS -> "TOTAL_CHAPTERS"
                SORT_DATE_ADDED -> "DATE_ADDED"
                SORT_CHAPTER_FETCH_DATE -> "CHAPTER_FETCH_DATE"
                else -> "ALPHABETICAL"
            }

        return "$type,ASCENDING"
    }

    fun deserializeLibrarySort(value: String): Int =
        if (value.isEmpty()) {
            SORT_ALPHABETICAL
        } else {
            when (value.split(",")[0]) {
                "ALPHABETICAL" -> SORT_ALPHABETICAL
                "LAST_READ" -> SORT_LAST_READ
                "LAST_MANGA_UPDATE" -> SORT_LATEST_CHAPTER
                "UNREAD_COUNT" -> SORT_UNREAD_COUNT
                "TOTAL_CHAPTERS" -> SORT_TOTAL_CHAPTERS
                "LATEST_CHAPTER" -> SORT_LATEST_CHAPTER
                "CHAPTER_FETCH_DATE" -> SORT_CHAPTER_FETCH_DATE
                "DATE_ADDED" -> SORT_DATE_ADDED
                else -> SORT_ALPHABETICAL
            }
        }

    fun extensionInstallerValue(value: String): Int =
        when (value) {
            "SHIZUKU" -> INSTALLER_SHIZUKU
            "PRIVATE" -> INSTALLER_PRIVATE
            else -> 0
        }

    fun toWirePreference(
        key: String,
        value: BackupPreferenceValue,
    ): LegacyPreferenceValue? =
        when (value) {
            BackupPreferenceValue.Unsupported -> {
                null
            }

            is BackupPreferenceValue.BooleanValue -> {
                LegacyPreferenceValue.BooleanValue(value.value)
            }

            is BackupPreferenceValue.IntValue -> {
                if (key == "library_sorting_mode") {
                    LegacyPreferenceValue.StringValue(serializeLibrarySort(value.value))
                } else {
                    LegacyPreferenceValue.IntValue(value.value)
                }
            }

            is BackupPreferenceValue.LongValue -> {
                LegacyPreferenceValue.LongValue(value.value)
            }

            is BackupPreferenceValue.FloatValue -> {
                LegacyPreferenceValue.FloatValue(value.value)
            }

            is BackupPreferenceValue.StringValue -> {
                LegacyPreferenceValue.StringValue(value.value)
            }

            is BackupPreferenceValue.StringSetValue -> {
                LegacyPreferenceValue.StringSetValue(value.value.toList())
            }
        }

    fun fromWireValue(value: LegacyPreferenceValue): BackupPreferenceValue =
        when (value) {
            is LegacyPreferenceValue.BooleanValue -> BackupPreferenceValue.BooleanValue(value.value)
            is LegacyPreferenceValue.IntValue -> BackupPreferenceValue.IntValue(value.value)
            is LegacyPreferenceValue.LongValue -> BackupPreferenceValue.LongValue(value.value)
            is LegacyPreferenceValue.FloatValue -> BackupPreferenceValue.FloatValue(value.value)
            is LegacyPreferenceValue.StringValue -> BackupPreferenceValue.StringValue(value.value)
            is LegacyPreferenceValue.StringSetValue -> BackupPreferenceValue.StringSetValue(value.value.toSet())
        }

    fun convertIncomingPreference(
        key: String,
        incoming: BackupPreferenceValue,
        existing: BackupPreferenceValue?,
    ): BackupPreferenceValue? {
        if (incoming is BackupPreferenceValue.Unsupported) return null

        val converted = convertKnownPreference(key = key, incoming = incoming, existing = existing)

        return converted ?: incoming.takeIf { isTypeCompatible(existing = existing, incoming = it) }
    }

    private fun convertKnownPreference(
        key: String,
        incoming: BackupPreferenceValue,
        existing: BackupPreferenceValue?,
    ): BackupPreferenceValue? =
        when {
            key == "library_sorting_mode" &&
                incoming is BackupPreferenceValue.StringValue &&
                allowsInt(existing) -> {
                BackupPreferenceValue.IntValue(deserializeLibrarySort(incoming.value))
            }

            key in MIHON_LONG_TO_J2K_INT_KEYS &&
                incoming is BackupPreferenceValue.LongValue &&
                allowsMihonLong(existing) -> {
                BackupPreferenceValue.IntValue(incoming.value.toInt())
            }

            key == "extension_installer" &&
                incoming is BackupPreferenceValue.StringValue &&
                allowsInstallerString(existing) -> {
                BackupPreferenceValue.IntValue(extensionInstallerValue(incoming.value))
            }

            else -> {
                null
            }
        }

    private fun allowsInt(existing: BackupPreferenceValue?): Boolean =
        existing == null || existing is BackupPreferenceValue.IntValue

    private fun allowsMihonLong(existing: BackupPreferenceValue?): Boolean =
        existing == null ||
            existing is BackupPreferenceValue.IntValue ||
            existing is BackupPreferenceValue.LongValue

    private fun allowsInstallerString(existing: BackupPreferenceValue?): Boolean =
        existing == null ||
            existing is BackupPreferenceValue.IntValue ||
            existing is BackupPreferenceValue.StringValue

    private fun isTypeCompatible(
        existing: BackupPreferenceValue?,
        incoming: BackupPreferenceValue,
    ): Boolean =
        when (existing) {
            null -> true
            is BackupPreferenceValue.BooleanValue -> incoming is BackupPreferenceValue.BooleanValue
            is BackupPreferenceValue.IntValue -> incoming is BackupPreferenceValue.IntValue
            is BackupPreferenceValue.LongValue -> incoming is BackupPreferenceValue.LongValue
            is BackupPreferenceValue.FloatValue -> incoming is BackupPreferenceValue.FloatValue
            is BackupPreferenceValue.StringValue -> incoming is BackupPreferenceValue.StringValue
            is BackupPreferenceValue.StringSetValue -> incoming is BackupPreferenceValue.StringSetValue
            BackupPreferenceValue.Unsupported -> false
        }
}
