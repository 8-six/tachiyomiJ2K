package eu.kanade.tachiyomi.feature.manga.state

import eu.kanade.tachiyomi.core.testing.MainDispatcherExtension
import eu.kanade.tachiyomi.core.ui.cover.CustomCover
import eu.kanade.tachiyomi.domain.library.PublicationStatus
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.RegisterExtension

@OptIn(ExperimentalCoroutinesApi::class)
class EntryViewModelHeaderTest {
    @RegisterExtension
    @JvmField
    val main = MainDispatcherExtension()

    @Test
    fun `the header shows the stored work, its source and the settings`() =
        runTest(main.testDispatcher) {
            withFixture(this) {
                seeded(artist = "Someone Else", description = "<p>Art <b>school</b></p>")
                insertGenre("Drama")
                preferences.themeMangaDetails().set(false)
                val header = viewModel().state.value.header

                assertEquals("Tsubasa Yamaguchi, Someone Else", header.author)
                assertEquals(PublicationStatus.ONGOING, header.status)
                assertEquals("Fake", header.sourceName)
                assertEquals(listOf("Drama"), header.genres)
                assertEquals("Art school", header.description.text)
                assertEquals("cover://blue", header.cover?.model)
                assertFalse(header.isCoverThemed)
                assertFalse(header.hasCategories)
            }
        }

    @Test
    fun `a missing source and description pictures follow the source and the setting`() =
        runTest(main.testDispatcher) {
            withFixture(this) {
                seeded(description = "![a](https://example.org/a.png)Text")
                source.name = null
                preferences.renderDescriptionImages().set(false)
                val viewModel = viewModel()

                val before = viewModel.state.value.header

                preferences.renderDescriptionImages().set(true)
                viewModel.onEvent(EntryEvent.Resumed)
                advanceUntilIdle()
                val after = viewModel.state.value.header

                assertNull(before.sourceName)
                assertEquals(emptyList<String>(), before.description.images)
                assertEquals(listOf("https://example.org/a.png"), after.description.images)
            }
        }

    @Test
    fun `the description folds and the cover color applies only with the setting on`() =
        runTest(main.testDispatcher) {
            withFixture(this) {
                seeded()
                preferences.themeMangaDetails().set(true)
                val viewModel = viewModel()

                viewModel.onWorkEvent(EntryWorkEvent.DescriptionToggled)
                viewModel.onWorkEvent(EntryWorkEvent.CoverAccentRead(RED))

                assertTrue(viewModel.state.value.isDescriptionExpanded)
                assertEquals(RED, viewModel.state.value.themeAccent)

                preferences.themeMangaDetails().set(false)
                viewModel.onEvent(EntryEvent.Resumed)
                advanceUntilIdle()

                assertNull(viewModel.state.value.themeAccent)

                viewModel.onWorkEvent(EntryWorkEvent.DescriptionToggled)

                assertFalse(viewModel.state.value.isDescriptionExpanded)
            }
        }

    @Test
    fun `a new cover shows at once and its color is read again`() =
        runTest(main.testDispatcher) {
            withFixture(this) {
                seeded()
                files["content://cover"] = CoverFile.Read(byteArrayOf(1, 2, 3))
                val viewModel = viewModel()

                viewModel.onWorkEvent(EntryWorkEvent.CoverAccentRead(RED))
                viewModel.onEditEvent(EntryEditEvent.Opened)
                advanceUntilIdle()
                viewModel.onEditEvent(EntryEditEvent.CoverPicked("content://cover"))
                advanceUntilIdle()
                viewModel.onEditEvent(EntryEditEvent.CoverUsedWhole)
                viewModel.onEditEvent(EntryEditEvent.Saved(checkNotNull(viewModel.state.value.edit).current))
                advanceUntilIdle()

                assertEquals(
                    CustomCover(key = key, revision = 3L),
                    viewModel.state.value.header.cover
                        ?.model,
                )
                assertNull(viewModel.state.value.coverAccent)

                viewModel.onEditEvent(EntryEditEvent.Opened)
                advanceUntilIdle()
                viewModel.onEditEvent(EntryEditEvent.CoverReset)
                viewModel.onEditEvent(EntryEditEvent.Saved(checkNotNull(viewModel.state.value.edit).current))
                advanceUntilIdle()

                assertEquals(
                    "cover://blue",
                    viewModel.state.value.header.cover
                        ?.model,
                )
                assertTrue(viewModel.state.value.edit == null)
            }
        }

    @Test
    fun `editing the categories of a work in the library replaces them`() =
        runTest(main.testDispatcher) {
            withFixture(this) {
                seeded()
                insertCategory(name = "Reading", order = 0L)
                insertCategory(name = "Later", order = 1L)
                val viewModel = viewModel()

                viewModel.onWorkEvent(EntryWorkEvent.CategoriesEditOpened)
                advanceUntilIdle()

                assertTrue(viewModel.state.value.header.hasCategories)
                assertEquals(
                    EntryCategoryPick(names = listOf("Reading", "Later"), isEdit = true),
                    viewModel.state.value.categoryPick,
                )

                viewModel.onWorkEvent(EntryWorkEvent.CategoriesPicked(setOf("Reading", "Later")))
                advanceUntilIdle()
                viewModel.onWorkEvent(EntryWorkEvent.CategoriesEditOpened)
                advanceUntilIdle()

                assertEquals(
                    setOf("Reading", "Later"),
                    viewModel.state.value.categoryPick
                        ?.selected,
                )

                viewModel.onWorkEvent(EntryWorkEvent.CategoriesPicked(setOf("Later")))
                advanceUntilIdle()

                assertEquals(listOf("Later"), categoryNames())
                assertTrue(viewModel.state.value.isFavorite)
            }
        }

    @Test
    fun `a long press on a work outside the library asks for categories, or adds it when there are none`() =
        runTest(main.testDispatcher) {
            withFixture(this) {
                seeded()
                val viewModel = viewModel()

                viewModel.onWorkEvent(EntryWorkEvent.FavoriteToggled)
                viewModel.onWorkEvent(EntryWorkEvent.MessageShown)
                advanceUntilIdle()
                viewModel.onWorkEvent(EntryWorkEvent.CategoriesEditOpened)
                advanceUntilIdle()

                assertNull(viewModel.state.value.categoryPick)
                assertTrue(viewModel.state.value.isFavorite)

                viewModel.onWorkEvent(EntryWorkEvent.FavoriteToggled)
                viewModel.onWorkEvent(EntryWorkEvent.MessageShown)
                insertCategory(name = "Reading", order = 0L)
                advanceUntilIdle()
                viewModel.onWorkEvent(EntryWorkEvent.CategoriesEditOpened)
                advanceUntilIdle()

                assertEquals(EntryCategoryPick(names = listOf("Reading")), viewModel.state.value.categoryPick)

                viewModel.onWorkEvent(EntryWorkEvent.CategoriesPicked(setOf("Reading")))
                advanceUntilIdle()

                assertEquals(listOf("Reading"), categoryNames())
            }
        }

    // A stored chapter keeps the screen from fetching the work, which would replace its details with the fake's.
    private fun EntryFixture.seeded(
        artist: String? = null,
        description: String? = null,
    ) {
        insertChapter(StoredChapter(path = "/1", sourceOrder = 0L, number = 1.0))
        markInitialized(artist = artist, description = description)
    }

    private companion object {
        const val RED = 0xFFE53935.toInt()
    }
}
