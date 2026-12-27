package eu.kanade.tachiyomi.feature.browse.state

import eu.kanade.tachiyomi.core.preferences.PreferenceDefaults
import eu.kanade.tachiyomi.core.preferences.Preferences
import eu.kanade.tachiyomi.core.testing.MainDispatcherExtension
import eu.kanade.tachiyomi.domain.browse.SourcesSort
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.RegisterExtension

@OptIn(ExperimentalCoroutinesApi::class)
class SourcesFilterViewModelTest {
    @RegisterExtension
    @JvmField
    val main = MainDispatcherExtension()

    @Test
    fun `each language lists its sources and local is left out`() =
        withViewModel { _, viewModel ->
            val groups = viewModel.state.value.groups

            assertFalse(viewModel.state.value.isLoading)
            assertEquals(listOf("en", "es"), groups.map { it.language })
            assertTrue(groups.first().isEnabled)
            assertEquals(listOf(BATO.id, MANGADEX.id, ROYAL_ROAD.id), groups.first().rows.map { it.source.id })
            assertFalse(groups.last().isEnabled)
            assertEquals(listOf(LECTOR.id to false), groups.last().rows.map { it.source.id to it.isChecked })
        }

    @Test
    fun `a language switch writes source_languages`() =
        withViewModel { preferences, viewModel ->
            viewModel.onEvent(SourcesFilterEvent.LanguageToggled(language = "es", isEnabled = true))
            advanceUntilIdle()

            assertEquals(setOf("en", "es"), preferences.enabledLanguages().get())
            assertEquals(
                1,
                viewModel.state.value.groups
                    .last()
                    .checkedCount,
            )

            viewModel.onEvent(SourcesFilterEvent.LanguageToggled(language = "en", isEnabled = false))
            advanceUntilIdle()

            assertEquals(setOf("es"), preferences.enabledLanguages().get())
        }

    @Test
    fun `a source checkbox writes hidden_catalogues`() =
        withViewModel { preferences, viewModel ->
            viewModel.onEvent(SourcesFilterEvent.SourceToggled(sourceId = BATO.id, isChecked = false))
            advanceUntilIdle()

            assertEquals(setOf("2"), preferences.hiddenSources().get())
            assertFalse(
                viewModel.state.value.groups
                    .first()
                    .isAllChecked,
            )

            viewModel.onEvent(SourcesFilterEvent.SourceToggled(sourceId = BATO.id, isChecked = true))
            advanceUntilIdle()

            assertEquals(emptySet<String>(), preferences.hiddenSources().get())
        }

    @Test
    fun `a source checked in a language that is off turns it on with that source alone`() =
        withViewModel { preferences, viewModel ->
            preferences.enabledLanguages().set(setOf("es"))
            advanceUntilIdle()

            viewModel.onEvent(SourcesFilterEvent.SourceToggled(sourceId = BATO.id, isChecked = true))
            advanceUntilIdle()

            assertEquals(setOf("en", "es"), preferences.enabledLanguages().get())
            assertEquals(setOf("1", "3"), preferences.hiddenSources().get())
        }

    @Test
    fun `all sources checked in a language that is off turns it on`() =
        withViewModel { preferences, viewModel ->
            viewModel.onEvent(SourcesFilterEvent.LanguageSourcesToggled(language = "es", isChecked = true))
            advanceUntilIdle()

            assertEquals(setOf("en", "es"), preferences.enabledLanguages().get())
        }

    @Test
    fun `the all sources checkbox hides every source of the language`() =
        withViewModel { preferences, viewModel ->
            viewModel.onEvent(SourcesFilterEvent.LanguageSourcesToggled(language = "en", isChecked = false))
            advanceUntilIdle()

            assertEquals(setOf("1", "2", "3"), preferences.hiddenSources().get())

            viewModel.onEvent(SourcesFilterEvent.LanguageSourcesToggled(language = "en", isChecked = true))
            advanceUntilIdle()

            assertEquals(emptySet<String>(), preferences.hiddenSources().get())
        }

    @Test
    fun `disable all counts the sources and the notice clears once shown`() =
        withViewModel { preferences, viewModel ->
            viewModel.onEvent(SourcesFilterEvent.AllToggled(isEnabled = false))
            advanceUntilIdle()

            assertEquals(setOf("1", "2", "3"), preferences.hiddenSources().get())
            assertEquals(SourcesToggleNotice(isEnabled = false, count = 3), viewModel.state.value.notice)

            viewModel.onEvent(SourcesFilterEvent.NoticeShown)

            assertNull(viewModel.state.value.notice)
        }

    @Test
    fun `the query narrows the rows and enable all to the matches`() =
        withViewModel { preferences, viewModel ->
            preferences.hiddenSources().set(setOf("1", "2", "3"))
            viewModel.onEvent(SourcesFilterEvent.QueryChanged("dex"))
            advanceUntilIdle()

            assertEquals(
                listOf(MANGADEX.id),
                viewModel.state.value.groups
                    .first()
                    .rows
                    .map { it.source.id },
            )

            viewModel.onEvent(SourcesFilterEvent.AllToggled(isEnabled = true))
            advanceUntilIdle()

            assertEquals(setOf("2", "3"), preferences.hiddenSources().get())
        }

    @Test
    fun `sorting by enabled writes sources_sort and moves hidden sources last`() =
        withViewModel { preferences, viewModel ->
            preferences.hiddenSources().set(setOf("2"))
            viewModel.onEvent(SourcesFilterEvent.SortSelected(SourcesSort.ENABLED))
            advanceUntilIdle()

            assertEquals(SourcesSort.ENABLED.preferenceValue, preferences.sourceSorting().get())
            assertEquals(SourcesSort.ENABLED, viewModel.state.value.sort)
            assertEquals(
                listOf(MANGADEX.id, ROYAL_ROAD.id, BATO.id),
                viewModel.state.value.groups
                    .first()
                    .rows
                    .map { it.source.id },
            )
        }

    private fun withViewModel(block: suspend TestScope.(Preferences, SourcesFilterViewModel) -> Unit) =
        runTest(main.testDispatcher) {
            val preferences =
                Preferences(
                    store = FakePreferenceStore(),
                    defaults = PreferenceDefaults(isDynamicColorAvailable = false),
                )

            preferences.enabledLanguages().set(setOf("en"))

            val viewModel =
                SourcesFilterViewModel(
                    preferences = preferences,
                    sources = FakeBrowseSources(listOf(MANGADEX, BATO, ROYAL_ROAD, LECTOR, LOCAL)),
                    defaultDispatcher = StandardTestDispatcher(testScheduler),
                )

            advanceUntilIdle()
            block(preferences, viewModel)
        }
}
