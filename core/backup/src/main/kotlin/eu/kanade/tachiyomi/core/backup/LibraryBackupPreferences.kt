package eu.kanade.tachiyomi.core.backup

import eu.kanade.tachiyomi.core.data.CategoryKey

@Suppress("TooManyFunctions") // Encoding, validation, applying and rollback share these preference batches.
internal class LibraryBackupPreferences(
    private val preferenceStore: BackupPreferenceStore?,
    private val sourcePreferenceProvider: BackupSourcePreferenceProvider?,
) {
    fun restore(
        decoded: DecodedBackup,
        flags: Int,
    ): LibraryBackupPreferenceRestore {
        val ignored = mutableListOf<BackupIgnoredItem>()
        val appChanges = prepareAppPreferences(decoded = decoded, flags = flags, ignored = ignored)
        val sourceChanges = prepareSourcePreferences(decoded = decoded, flags = flags, ignored = ignored)
        val changes = appChanges + sourceChanges

        applyChanges(changes)

        return LibraryBackupPreferenceRestore(
            restoredPreferences = appChanges.sumOf { change -> change.values.size },
            restoredSourcePreferences = sourceChanges.sumOf { change -> change.values.size },
            ignored = ignored,
            rollbackChanges = { rollbackChanges(changes) },
        )
    }

    /** Points the restored settings at the categories they named where the backup was made; [ids] are those of here. */
    fun renumberCategories(
        decoded: DecodedBackup,
        flags: Int,
        ids: Map<CategoryKey, Long>,
    ) {
        val store = preferenceStore

        if (store == null || !(flags has BackupConst.RESTORE_APP_PREFS) || decoded.categoryKeys.isEmpty()) return

        val newIds =
            decoded.categoryKeys.entries
                .mapNotNull { (oldId, key) -> ids[key]?.let { id -> oldId to id } }
                .toMap()

        // The other settings are this phone's own, and already right.
        CategoryPreferences(store).renumber(
            ids = newIds,
            keys = decoded.preferences.mapTo(mutableSetOf()) { preference -> preference.key },
        )
    }

    fun encode(flags: Int): List<LegacyPreference> {
        val store = preferenceStore
        val hasAppPrefs = flags has BackupConst.BACKUP_APP_PREFS
        val hasExtensionRepos = flags has BackupConst.BACKUP_EXTENSION_REPOS
        val hasPreferencesToInclude = hasAppPrefs || hasExtensionRepos

        return if (store == null || !hasPreferencesToInclude) {
            emptyList()
        } else {
            val all = store.getAll()
            val hasPrivatePrefs = flags has BackupConst.BACKUP_PRIVATE_PREFS

            buildList {
                if (hasAppPrefs) {
                    addEncodedPreferences(
                        values = all,
                        hasPrivatePrefs = hasPrivatePrefs,
                        filter = { key -> key !in BackupConst.EXTENSION_REPO_PREFERENCE_KEYS },
                        destination = this,
                    )
                }

                if (hasExtensionRepos) {
                    addEncodedPreferences(
                        values = all,
                        hasPrivatePrefs = true,
                        filter = { key -> key in BackupConst.EXTENSION_REPO_PREFERENCE_KEYS },
                        destination = this,
                    )
                }
            }
        }
    }

    fun encodeSource(flags: Int): List<LegacySourcePreferences> {
        val provider = sourcePreferenceProvider
        val hasSourcePrefs = flags has BackupConst.BACKUP_SOURCE_PREFS

        return if (provider == null || !hasSourcePrefs) {
            emptyList()
        } else {
            val hasPrivatePrefs = flags has BackupConst.BACKUP_PRIVATE_PREFS

            provider.stores().map { (sourceKey, store) ->
                val preferences =
                    buildList {
                        addEncodedPreferences(
                            values = store.getAll(),
                            hasPrivatePrefs = hasPrivatePrefs,
                            filter = { true },
                            destination = this,
                        )
                    }

                LegacySourcePreferences(sourceKey = sourceKey, prefs = preferences)
            }
        }
    }

    private fun prepareAppPreferences(
        decoded: DecodedBackup,
        flags: Int,
        ignored: MutableList<BackupIgnoredItem>,
    ): List<PreferenceChange> {
        val store = preferenceStore ?: return emptyList()
        val accepted = linkedMapOf<String, BackupPreferenceValue>()
        val existing = store.getAll()

        if (flags has BackupConst.RESTORE_APP_PREFS) {
            acceptPreferences(
                entries = decoded.preferences.filter { it.key !in BackupConst.EXTENSION_REPO_PREFERENCE_KEYS },
                existing = existing,
                location = "preference",
                accepted = accepted,
                ignored = ignored,
            )
        }

        if (flags has BackupConst.RESTORE_EXTENSION_REPOS) {
            acceptPreferences(
                entries = decoded.preferences.filter { it.key in BackupConst.EXTENSION_REPO_PREFERENCE_KEYS },
                existing = existing,
                location = "preference",
                accepted = accepted,
                ignored = ignored,
            )
        }

        return listOfNotNull(preferenceChange(store = store, existing = existing, accepted = accepted))
    }

    private fun prepareSourcePreferences(
        decoded: DecodedBackup,
        flags: Int,
        ignored: MutableList<BackupIgnoredItem>,
    ): List<PreferenceChange> {
        val provider = sourcePreferenceProvider

        if (provider == null || !(flags has BackupConst.RESTORE_SOURCE_PREFS)) {
            return emptyList()
        }

        val changes = mutableListOf<PreferenceChange>()

        for (source in decoded.sourcePreferences) {
            val store = provider.store(source.sourceKey)

            if (store == null) {
                ignored +=
                    BackupIgnoredItem(
                        location = "source preferences ${source.sourceKey}",
                        reason = "unknown source preference store",
                    )
                continue
            }

            val existing = store.getAll()
            val accepted = linkedMapOf<String, BackupPreferenceValue>()

            acceptPreferences(
                entries = source.preferences,
                existing = existing,
                location = "source preferences ${source.sourceKey} preference",
                accepted = accepted,
                ignored = ignored,
            )

            preferenceChange(store = store, existing = existing, accepted = accepted)?.let(changes::add)
        }

        return changes
    }

    private fun preferenceChange(
        store: BackupPreferenceStore,
        existing: Map<String, BackupPreferenceValue>,
        accepted: Map<String, BackupPreferenceValue>,
    ): PreferenceChange? {
        if (accepted.isEmpty()) return null

        val previous = linkedMapOf<String, BackupPreferenceValue>()
        val addedKeys = linkedSetOf<String>()

        for (key in accepted.keys) {
            val oldValue = existing[key]

            if (oldValue == null) {
                addedKeys += key
            } else {
                previous[key] = oldValue
            }
        }

        return PreferenceChange(
            store = store,
            values = accepted.toMap(),
            previous = previous,
            addedKeys = addedKeys,
        )
    }

    @Suppress("TooGenericExceptionCaught") // Store implementations may throw checked or runtime failures.
    private fun applyChanges(changes: List<PreferenceChange>) {
        val applied = mutableListOf<PreferenceChange>()

        try {
            for (change in changes) {
                applied += change
                change.store.writeAll(change.values)
            }
        } catch (error: Exception) {
            val rollbackError = rollbackChanges(applied)

            if (rollbackError != null && rollbackError !== error) {
                error.addSuppressed(rollbackError)
            }

            throw error
        }
    }

    private fun rollbackChanges(changes: List<PreferenceChange>): Exception? {
        var failure: Exception? = null

        for (change in changes.asReversed()) {
            val error = rollbackChange(change)

            if (error != null) {
                if (failure == null) {
                    failure = error
                } else {
                    failure.addSuppressed(error)
                }
            }
        }

        return failure
    }

    @Suppress("TooGenericExceptionCaught") // Compensation must keep restoring other keys and stores.
    private fun rollbackChange(change: PreferenceChange): Exception? {
        var failure: Exception? = null

        if (change.addedKeys.isNotEmpty()) {
            try {
                change.store.removeAll(change.addedKeys)
            } catch (error: Exception) {
                failure = error
            }
        }

        if (change.previous.isNotEmpty()) {
            try {
                change.store.writeAll(change.previous)
            } catch (error: Exception) {
                if (failure == null) {
                    failure = error
                } else {
                    failure.addSuppressed(error)
                }
            }
        }

        return failure
    }

    private fun acceptPreferences(
        entries: List<DecodedBackup.Preference>,
        existing: Map<String, BackupPreferenceValue>,
        location: String,
        accepted: MutableMap<String, BackupPreferenceValue>,
        ignored: MutableList<BackupIgnoredItem>,
    ) {
        for (entry in entries) {
            val converted =
                BackupPreferenceConversions.convertIncomingPreference(
                    key = entry.key,
                    incoming = entry.value,
                    existing = existing[entry.key],
                )

            if (converted == null) {
                ignored +=
                    BackupIgnoredItem(
                        location = "$location ${entry.key}",
                        reason = "preference type mismatch",
                    )
            } else {
                accepted[entry.key] = converted
            }
        }
    }

    private fun addEncodedPreferences(
        values: Map<String, BackupPreferenceValue>,
        hasPrivatePrefs: Boolean,
        filter: (String) -> Boolean,
        destination: MutableList<LegacyPreference>,
    ) {
        for ((key, value) in values) {
            val isExcludedByFilter = !filter(key)
            val isPrivateBlocked = !hasPrivatePrefs && BackupConversions.isPrivatePreferenceKey(key)
            val isSkipped = isExcludedByFilter || isPrivateBlocked
            val wire =
                if (isSkipped) {
                    null
                } else {
                    BackupPreferenceConversions.toWirePreference(key = key, value = value)
                }

            if (wire != null) {
                destination += LegacyPreference(key = key, value = wire)
            }
        }
    }

    private infix fun Int.has(flag: Int): Boolean = and(flag) == flag

    private data class PreferenceChange(
        val store: BackupPreferenceStore,
        val values: Map<String, BackupPreferenceValue>,
        val previous: Map<String, BackupPreferenceValue>,
        val addedKeys: Set<String>,
    )
}
