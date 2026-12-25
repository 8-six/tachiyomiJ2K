package eu.kanade.tachiyomi.core.backup

/** The settings that name categories by their number, as J2K stores them. */
class CategoryPreferences(
    private val store: BackupPreferenceStore,
) {
    /**
     * Turns each old number into its new one from [ids], in the settings among [keys]. A number with no new one named a
     * category that is gone, and would name another by now: it is dropped. J2K's own choices, such as the default
     * category or "always ask", are not above zero and stay.
     */
    fun renumber(
        ids: Map<Long, Long>,
        keys: Set<String> = SET_KEYS + DEFAULT_CATEGORY_KEY + LAYOUTS_KEY,
    ) {
        val stored = store.getAll().filterKeys { key -> key in keys }
        val sets =
            buildMap {
                for (key in SET_KEYS) {
                    val value = stored[key] as? BackupPreferenceValue.StringSetValue ?: continue

                    put(key, BackupPreferenceValue.StringSetValue(renumbered(value.value, ids)))
                }
            }

        val written =
            (sets + defaultCategory(stored, ids) + layouts(stored, ids)).filter { (key, value) -> stored[key] != value }

        if (written.isNotEmpty()) store.writeAll(written)
    }

    private fun defaultCategory(
        stored: Map<String, BackupPreferenceValue>,
        ids: Map<Long, Long>,
    ): Map<String, BackupPreferenceValue> {
        val chosen = stored[DEFAULT_CATEGORY_KEY] as? BackupPreferenceValue.IntValue

        if (chosen == null || chosen.value <= 0) return emptyMap()

        val id = ids[chosen.value.toLong()]

        if (id == null) store.removeAll(setOf(DEFAULT_CATEGORY_KEY))

        return if (id == null) emptyMap() else mapOf(DEFAULT_CATEGORY_KEY to BackupPreferenceValue.IntValue(id.toInt()))
    }

    // One line per category; those of other groups name no category and stay.
    private fun layouts(
        stored: Map<String, BackupPreferenceValue>,
        ids: Map<Long, Long>,
    ): Map<String, BackupPreferenceValue> {
        val value = stored[LAYOUTS_KEY] as? BackupPreferenceValue.StringValue ?: return emptyMap()
        val lines =
            value.value.lines().mapNotNull { line ->
                val prefix = CategoryLayout.find(line)?.value.orEmpty()
                val number = prefix.takeLastWhile { character -> character.isDigit() }
                val id = number.toLongOrNull() ?: 0L
                val rest = line.removePrefix(prefix)

                if (id <= 0L) line else ids[id]?.let { newId -> "${prefix.removeSuffix(number)}$newId$rest" }
            }

        return mapOf(LAYOUTS_KEY to BackupPreferenceValue.StringValue(lines.joinToString("\n")))
    }

    private fun renumbered(
        values: Set<String>,
        ids: Map<Long, Long>,
    ): Set<String> =
        values.mapNotNullTo(linkedSetOf()) { value ->
            val id = value.toLongOrNull()

            if (id == null || id <= 0L) value else ids[id]?.toString()
        }

    private companion object {
        const val DEFAULT_CATEGORY_KEY = "default_category"
        const val LAYOUTS_KEY = "library_category_layouts"

        // The category's number, also alone or in the longer form, as Tachi stored it at first.
        val CategoryLayout = Regex("""^(?:category:|Category\(category=LibraryCategory\(id=|(?=\d+\t))\d+""")

        val SET_KEYS =
            setOf(
                "library_update_categories",
                "library_update_categories_exclude",
                "download_new_categories",
                "download_new_categories_exclude",
                "remove_exclude_categories",
                "collapsed_categories",
            )
    }
}
