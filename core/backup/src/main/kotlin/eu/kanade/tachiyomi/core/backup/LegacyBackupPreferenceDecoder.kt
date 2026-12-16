package eu.kanade.tachiyomi.core.backup

internal class LegacyBackupPreferenceDecoder {
    fun decode(
        source: List<LegacyPreference>,
        ignored: MutableList<BackupIgnoredItem>,
    ): List<DecodedBackup.Preference> = decodePreferences(source = source, location = "preference", ignored = ignored)

    fun decodeSources(
        source: List<LegacySourcePreferences>,
        ignored: MutableList<BackupIgnoredItem>,
    ): List<DecodedBackup.SourcePreferences> = decodeSourcePreferences(source, ignored)

    private fun decodePreferences(
        source: List<LegacyPreference>,
        location: String,
        ignored: MutableList<BackupIgnoredItem>,
    ): List<DecodedBackup.Preference> {
        val preferences = mutableListOf<DecodedBackup.Preference>()
        val seen = mutableSetOf<String>()

        for (preference in source) {
            val placement =
                when {
                    preference.key.isBlank() -> {
                        ignored +=
                            BackupIgnoredItem(
                                location = location,
                                reason = "empty preference key",
                            )
                        null
                    }

                    !seen.add(preference.key) -> {
                        ignored +=
                            BackupIgnoredItem(
                                location = "$location ${preference.key}",
                                reason = "duplicate preference key",
                            )
                        null
                    }

                    else -> {
                        DecodedBackup.Preference(
                            key = preference.key,
                            value = BackupPreferenceConversions.fromWireValue(preference.value),
                        )
                    }
                }

            if (placement != null) preferences += placement
        }

        return preferences
    }

    private fun decodeSourcePreferences(
        source: List<LegacySourcePreferences>,
        ignored: MutableList<BackupIgnoredItem>,
    ): List<DecodedBackup.SourcePreferences> {
        val preferences = mutableListOf<DecodedBackup.SourcePreferences>()
        val seen = mutableSetOf<String>()

        for (entry in source) {
            val reason =
                when {
                    entry.sourceKey.isBlank() -> "empty source preference key"
                    !seen.add(entry.sourceKey) -> "duplicate source preference key"
                    else -> null
                }

            if (reason != null) {
                ignored +=
                    BackupIgnoredItem(
                        location =
                            if (entry.sourceKey.isBlank()) {
                                "source preferences"
                            } else {
                                "source preferences ${entry.sourceKey}"
                            },
                        reason = reason,
                    )
            } else {
                preferences +=
                    DecodedBackup.SourcePreferences(
                        sourceKey = entry.sourceKey,
                        preferences =
                            decodePreferences(
                                source = entry.prefs,
                                location = "source preferences ${entry.sourceKey}",
                                ignored = ignored,
                            ),
                    )
            }
        }

        return preferences
    }
}
