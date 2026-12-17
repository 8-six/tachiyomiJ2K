package eu.kanade.tachiyomi.extension.novel

import eu.kanade.tachiyomi.source.model.Filter
import eu.kanade.tachiyomi.source.model.FilterList
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class NovelPluginFiltersTest {
    @Test
    fun `plugin filters become extension filters with the plugin's defaults`() {
        val filters = NovelPluginFilters.filterList(Json.parseToJsonElement(DEFINITIONS).jsonObject)
        val sort = filters[0] as Filter.Select<*>

        assertEquals(listOf("Sort by", "Genres", "Tags", "Completed only", "Author"), filters.map { it.name })
        assertEquals(1, sort.state)
        assertEquals(listOf("Popular", "Rating"), sort.values.toList())
        assertEquals(listOf(true, false), filters.children<Filter.CheckBox>(1).map { box -> box.state })
        assertEquals(
            listOf(Filter.TriState.STATE_INCLUDE, Filter.TriState.STATE_IGNORE),
            filters.children<Filter.TriState>(2).map { box -> box.state },
        )
        assertTrue(NovelPluginFilters.filterList(null).isEmpty())
    }

    @Test
    fun `changed filters are sent back as the values popularNovels reads`() {
        val filters = NovelPluginFilters.filterList(Json.parseToJsonElement(DEFINITIONS).jsonObject)

        (filters[0] as Filter.Select<*>).state = 0
        filters.children<Filter.CheckBox>(1)[1].state = true
        filters.children<Filter.TriState>(2)[1].state = Filter.TriState.STATE_EXCLUDE
        (filters[3] as Filter.CheckBox).state = true
        (filters[4] as Filter.Text).state = "Kim"

        assertEquals(Json.parseToJsonElement(CHANGED_VALUES), NovelPluginFilters.values(filters))
    }

    @Test
    fun `a list without plugin filters leaves the plugin's defaults`() {
        assertNull(NovelPluginFilters.values(FilterList()))
        assertNull(NovelPluginFilters.values(FilterList(Filter.Header("Note"))))
    }

    private inline fun <reified T : Filter<*>> FilterList.children(index: Int): List<T> =
        (this[index] as Filter.Group<*>).state.filterIsInstance<T>()

    private companion object {
        const val DEFINITIONS =
            """
                {
                  "sort": {"label": "Sort by", "type": "Picker", "value": "rating",
                    "options": [{"label": "Popular", "value": "popular"}, {"label": "Rating", "value": "rating"}]},
                  "genres": {"label": "Genres", "type": "Checkbox", "value": ["action"],
                    "options": [{"label": "Action", "value": "action"}, {"label": "Drama", "value": "drama"}]},
                  "tags": {"label": "Tags", "type": "XCheckbox", "value": {"include": ["harem"], "exclude": []},
                    "options": [{"label": "Harem", "value": "harem"}, {"label": "Gore", "value": "gore"}]},
                  "completed": {"label": "Completed only", "type": "Switch", "value": false},
                  "author": {"label": "Author", "type": "Text", "value": ""},
                  "future": {"label": "Unknown", "type": "Slider", "value": 3},
                  "empty": {"label": "No options", "type": "Picker", "value": "x", "options": []}
                }
            """
        const val CHANGED_VALUES =
            """
                {
                  "sort": {"type": "Picker", "value": "popular"},
                  "genres": {"type": "Checkbox", "value": ["action", "drama"]},
                  "tags": {"type": "XCheckbox", "value": {"include": ["harem"], "exclude": ["gore"]}},
                  "completed": {"type": "Switch", "value": true},
                  "author": {"type": "Text", "value": "Kim"}
                }
            """
    }
}
