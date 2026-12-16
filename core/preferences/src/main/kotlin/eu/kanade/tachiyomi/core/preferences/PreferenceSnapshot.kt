package eu.kanade.tachiyomi.core.preferences

data class PreferenceSnapshot(
    val values: Map<String, PreferenceValue>,
) {
    companion object {
        /** Copies every supported stored value; private keys are omitted unless [includePrivate] is true. */
        fun capture(
            store: PreferenceStore,
            includePrivate: Boolean = false,
        ): PreferenceSnapshot {
            val values = mutableMapOf<String, PreferenceValue>()

            for ((key, raw) in store.getAll()) {
                if (includePrivate || !Preference.isPrivate(key)) {
                    PreferenceValue.from(raw)?.let { value -> values[key] = value }
                }
            }

            return PreferenceSnapshot(values)
        }
    }
}

/**
 * Merges the values whose type matches the stored one, or is absent, in one `store.writeAll`.
 * Private keys are rejected when [includePrivate] is false; every rejected key is reported with its reason.
 */
fun PreferenceSnapshot.restoreTo(
    store: PreferenceStore,
    includePrivate: Boolean = true,
): PreferenceRestoreReport {
    val existing = store.getAll()
    val accepted = mutableMapOf<String, PreferenceValue>()
    val ignored = mutableListOf<PreferenceRestoreReport.IgnoredPreference>()

    for ((key, value) in values) {
        val reason =
            when {
                !includePrivate && Preference.isPrivate(key) -> {
                    PreferenceRestoreReport.Reason.PRIVATE_KEY
                }

                !hasCompatibleType(existing = existing[key], incoming = value) -> {
                    PreferenceRestoreReport.Reason.TYPE_MISMATCH
                }

                else -> {
                    null
                }
            }

        if (reason == null) {
            accepted[key] = value
        } else {
            ignored +=
                PreferenceRestoreReport.IgnoredPreference(
                    key = key,
                    value = value,
                    reason = reason,
                )
        }
    }

    if (accepted.isNotEmpty()) {
        store.writeAll(accepted)
    }

    return PreferenceRestoreReport(
        restoredKeys = accepted.keys,
        ignored = ignored,
    )
}

private fun hasCompatibleType(
    existing: Any?,
    incoming: PreferenceValue,
): Boolean =
    when (existing) {
        null -> true
        is Boolean -> incoming is PreferenceValue.BooleanValue
        is Int -> incoming is PreferenceValue.IntValue
        is Long -> incoming is PreferenceValue.LongValue
        is Float -> incoming is PreferenceValue.FloatValue
        is String -> incoming is PreferenceValue.StringValue
        is Set<*> -> incoming is PreferenceValue.StringSetValue
        else -> false
    }
