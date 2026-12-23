package eu.kanade.tachiyomi.feature.settings.state

import android.content.res.Resources
import eu.kanade.tachiyomi.feature.settings.R
import java.text.Normalizer
import java.util.Locale

private val COMBINING_MARKS = Regex("\\p{Mn}+")
private val WHITESPACE = Regex("\\s+")

/**
 * The sections of the main page and every row of [SettingsItems], with the breadcrumb J2K shows under a hit
 * ("General > App shortcuts"). [live] holds what the rows show right now.
 */
fun settingsSearchIndex(
    resources: Resources,
    live: SettingsLiveTexts = SettingsLiveTexts(),
): List<SettingsSearchEntry> {
    val sections = SETTINGS_SECTION_GROUPS.flatten()
    val sectionTitles = sections.associate { entry -> entry.section to resources.getString(entry.titleRes) }
    val sectionEntries =
        sections.map { entry ->
            SettingsSearchEntry(
                section = entry.section,
                key = null,
                title = resources.getString(entry.titleRes),
                summary = resources.getString(entry.summaryRes),
                breadcrumb = resources.getString(R.string.settings),
            )
        }

    val itemEntries =
        SettingsItems.all.map { item ->
            val sectionTitle = sectionTitles.getValue(item.section)

            SettingsSearchEntry(
                section = item.section,
                key = item.key,
                title = live.titles[item.key] ?: resources.getString(item.titleRes),
                summary = item.summaryRes?.let(resources::getString).orEmpty(),
                breadcrumb = breadcrumb(resources = resources, sectionTitle = sectionTitle, item = item),
                value = live.values[item.key].orEmpty(),
            )
        }

    return sectionEntries + itemEntries
}

private fun breadcrumb(
    resources: Resources,
    sectionTitle: String,
    item: SettingsItem,
): String {
    val parent =
        item.tabRes?.let { tab ->
            resources.getString(R.string.search_breadcrumb, sectionTitle, resources.getString(tab))
        }
            ?: sectionTitle

    return item.categoryRes?.let { category ->
        resources.getString(R.string.search_breadcrumb, parent, resources.getString(category))
    } ?: parent
}

/**
 * Entries whose title, summary, value or breadcrumb hold every word of [query], ignoring case and accents, titles
 * first. A blank query finds nothing.
 */
fun List<SettingsSearchEntry>.search(query: String): List<SettingsSearchEntry> {
    val words = normalize(query).split(WHITESPACE).filter { it.isNotEmpty() }

    if (words.isEmpty()) {
        return emptyList()
    }

    return filter { entry ->
        val text = normalize("${entry.title} ${entry.summary} ${entry.value} ${entry.breadcrumb}")

        words.all { word -> word in text }
    }.sortedBy { entry ->
        val title = normalize(entry.title)

        !words.all { word -> word in title }
    }
}

private fun normalize(text: String): String =
    Normalizer
        .normalize(text, Normalizer.Form.NFD)
        .replace(COMBINING_MARKS, "")
        .lowercase(Locale.ROOT)
